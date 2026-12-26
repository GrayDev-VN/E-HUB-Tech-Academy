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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@SpringBootTest
@Transactional
class CommerceDatabaseTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired CommerceRepository commerce;

    @Test
    void repeatedCallbackPaysOnceAndGrantsBothCourses() {
        assumeTrue("ehub_refactor_test".equals(jdbc.queryForObject("select current_database()", String.class)));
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
