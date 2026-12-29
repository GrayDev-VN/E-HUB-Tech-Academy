package com.ehub.service.payment;

import com.ehub.repository.payment.CommerceRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.ehub.client.PayosClient;
import com.ehub.dto.user.LearnerContext;
import com.ehub.dto.payment.CreateOrderRequest;
import com.ehub.exception.BaseException;
import com.ehub.repository.payment.RefundRepository;
import com.ehub.repository.course.CourseRepository;
import com.ehub.repository.enrollment.EnrollmentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;

@SpringBootTest
@Transactional
class CommerceDatabaseTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired CommerceRepository commerce;
    @Autowired RefundRepository refunds;
    @Autowired CourseRepository courses;
    @Autowired EnrollmentRepository enrollments;

    @Test
    void unknownTransferIsRecordedOnce() {
        long code=commerce.nextPayosOrderCode();
        for(int i=0;i<2;i++) assertNull(commerce.applyPayment(code,1000,"VND","unknown","link",true));
        assertEquals(1,jdbc.queryForObject("select count(*) from payment_exceptions where order_code=?", Integer.class,code));
    }

    @Test
    void overlappingCartIsBlockedAndRefundOnlyRevokesItsOwnItem() throws Exception {
        UUID seed=UUID.randomUUID();
        UUID buyer=jdbc.queryForObject("insert into users(email,password_hash,display_name,role,status) values (?, 'test','Test','LEARNER','ACTIVE') returning id",UUID.class,seed+"@example.test");
        UUID category=jdbc.queryForObject("insert into categories(name,slug) values (?,?) returning id",UUID.class,"Test "+seed, "checkout-"+seed);
        var first=paidCourse(category,"a-"+seed);
        var second=paidCourse(category,"b-"+seed);
        var client=mock(PayosClient.class);
        var actor=new LearnerContext(buyer,"LEARNER","ACTIVE");
        var orders=new OrderService(commerce,courses,()->actor,client,null,enrollments);
        var order=orders.create(new CreateOrderRequest(List.of(first,second)));
        assertThrows(BaseException.class,()->orders.create(new CreateOrderRequest(List.of(first))));
        assertEquals(1,orders.mine(0,1,"PENDING").totalElements());
        assertTrue(orders.mine(1,1,null).items().isEmpty());
        long code=commerce.orderCode(order.id());
        commerce.createPayment(order.id(),order.total(),"match","https://example.test","qr",Instant.now().plusSeconds(60));
        assertNull(commerce.applyPayment(code,1,"VND","wrong","match",true));
        assertEquals(0,activeEnrollments(buyer));
        assertEquals(order.id(),commerce.applyPayment(code,20000,"VND",seed.toString(),"match",true));
        assertNull(commerce.applyPayment(code,20000,"VND","extra","match",true));
        assertEquals(2,jdbc.queryForObject("select count(*) from payment_exceptions where order_code=?",Integer.class,code));
        UUID item=order.items().get(0).id();
        var refund=refunds.create(buyer,item,"test","123","456","Name");
        assertEquals(1,refunds.approve(refund,buyer,seed.toString()));
        var service=new RefundService(refunds,()->new LearnerContext(buyer,"ADMIN","ACTIVE"),client,event->{});
        var result=new ObjectMapper().createObjectNode().put("referenceId",seed.toString());
        var transfer=result.putArray("transactions").addObject().put("state","SUCCEEDED")
                .put("toBin","123").put("toAccountNumber","456").put("amount",1);
        when(client.getPayout(seed.toString())).thenReturn(result);
        assertThrows(BaseException.class,()->service.check(refund));
        assertEquals(2,activeEnrollments(buyer));
        transfer.put("amount",10000);
        assertEquals("SUCCESS",service.check(refund).status());
        assertEquals("SUCCESS",service.check(refund).status());
        assertEquals(1,activeEnrollments(buyer));
        assertEquals("REVOKED",jdbc.queryForObject("select status from enrollments where order_item_id=?",String.class,item));
        assertEquals(1,service.page(true,"SUCCESS",0,10).items().stream().filter(r->r.id().equals(refund)).count());
        verify(client,times(2)).getPayout(seed.toString());
    }

    @Test
    void repeatedCallbackPaysOnceAndGrantsBothCourses() {
        UUID suffix = UUID.randomUUID();
        UUID buyer = jdbc.queryForObject("""
                insert into users(email,password_hash,display_name,role,status)
                values (?,?,?,'LEARNER','ACTIVE') returning id
                """, UUID.class, suffix + "@example.test", "synthetic", "Test learner");
        UUID category = jdbc.queryForObject("""
                insert into categories(name,slug) values ('Commerce test',?) returning id
                """, UUID.class, "commerce-" + suffix);
        UUID first = paidCourse(category, "first-" + suffix);
        UUID second = paidCourse(category, "second-" + suffix);
        commerce.addToCart(buyer, first);
        commerce.addToCart(buyer, first);
        assertEquals(1, commerce.cart(buyer).size());

        long code = commerce.nextPayosOrderCode();
        UUID order = commerce.insertOrder(buyer, code, new BigDecimal("20000"));
        commerce.insertOrderItem(order, first, "First", new BigDecimal("10000"));
        commerce.insertOrderItem(order, second, "Second", new BigDecimal("10000"));
        commerce.createPayment(order, new BigDecimal("20000"), suffix.toString(),
                "https://example.test/checkout", "test-qr", Instant.now().plusSeconds(900));

        assertEquals("PENDING", commerce.orders(buyer, null, 20, 0).get(0).status());
        assertEquals(0L, activeEnrollments(buyer));
        commerce.applyPayment(code, 20000, "VND", suffix.toString(), suffix.toString(), true);
        commerce.applyPayment(code, 20000, "VND", suffix.toString(), suffix.toString(), true);
        assertEquals("PAID", commerce.getOrder(order).status());
        assertEquals(2L, activeEnrollments(buyer));
        assertEquals(1L, jdbc.queryForObject(
                "select count(*) from payments where order_id=? and status='SUCCESS'", Long.class, order));
    }

    private UUID paidCourse(UUID category, String slug) {
        return jdbc.queryForObject("""
                insert into courses(category_id,title,slug,description,syllabus_text,type,price)
                values (?,'Test course',?,'Test description','Test syllabus','PAID',10000) returning id
                """, UUID.class, category, slug);
    }

    private long activeEnrollments(UUID buyer) {
        return jdbc.queryForObject("select count(*) from enrollments where user_id=? and status='ACTIVE'",
                Long.class, buyer);
    }
}
