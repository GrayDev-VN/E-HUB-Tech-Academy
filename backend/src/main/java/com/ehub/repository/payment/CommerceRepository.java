package com.ehub.repository.payment;

import com.ehub.dto.payment.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class CommerceRepository {
    private final JdbcTemplate jdbc;

    public List<CartItemResponse> cart(UUID userId) {
        return jdbc.query("""
                select ci.id, c.id course_id, c.title, c.type, c.price, ci.added_at
                from carts ca join cart_items ci on ci.cart_id=ca.id join courses c on c.id=ci.course_id
                where ca.user_id=? order by ci.added_at desc
                """, (rs, n) -> new CartItemResponse(rs.getObject("id", UUID.class), rs.getObject("course_id", UUID.class),
                rs.getString("title"), "/api/v1/courses/" + rs.getObject("course_id", UUID.class) + "/cover",
                rs.getString("type"), rs.getBigDecimal("price"), rs.getTimestamp("added_at").toInstant()), userId);
    }

    public void addToCart(UUID userId, UUID courseId) {
        UUID cartId = jdbc.queryForObject("insert into carts(user_id) values (?) on conflict(user_id) do update set updated_at=current_timestamp returning id", UUID.class, userId);
        jdbc.update("insert into cart_items(cart_id,course_id) values (?,?) on conflict(cart_id,course_id) do nothing", cartId, courseId);
    }
    public boolean removeCartItem(UUID userId, UUID itemId) {
        return jdbc.update("delete from cart_items ci using carts c where ci.cart_id=c.id and c.user_id=? and ci.id=?", userId, itemId) > 0;
    }
    public void clearCart(UUID userId) { jdbc.update("delete from cart_items ci using carts c where ci.cart_id=c.id and c.user_id=?", userId); }
    public void removeCartCourses(UUID userId,List<UUID> courseIds) {
        if(courseIds.isEmpty()) return;
        String marks=String.join(",",Collections.nCopies(courseIds.size(),"?"));
        Object[] args=new Object[courseIds.size()+1]; args[0]=userId;
        for(int i=0;i<courseIds.size();i++) args[i+1]=courseIds.get(i);
        jdbc.update("delete from cart_items ci using carts c where ci.cart_id=c.id and c.user_id=? and ci.course_id in ("+marks+")",args);
    }

    public long nextPayosOrderCode() { return jdbc.queryForObject("select nextval('payos_order_code_seq')", Long.class); }
    public UUID insertOrder(UUID userId, long code, BigDecimal total) {
        return jdbc.queryForObject("insert into orders(user_id,status,total,currency,payos_order_code) values (?,'PENDING',?,'VND',?) returning id", UUID.class,userId,total,code);
    }
    public void insertOrderItem(UUID orderId, UUID courseId, String title, BigDecimal price) {
        jdbc.update("insert into order_items(order_id,course_id,course_title_snapshot,unit_price_snapshot) values (?,?,?,?)", orderId,courseId,title,price);
    }
    public List<OrderResponse> orders(UUID userId, int limit, int offset) {
        List<UUID> ids = jdbc.query("select id from orders where user_id=? order by created_at desc limit ? offset ?", (rs,n)->rs.getObject(1,UUID.class),userId,limit,offset);
        return ids.stream().map(id -> getOrder(id)).toList();
    }
    public List<OrderResponse> orders(UUID userId,String status,int limit,int offset) {
        List<UUID> ids=jdbc.query("select id from orders where user_id=? and (cast(? as text) is null or status=?) order by created_at desc limit ? offset ?",(rs,n)->rs.getObject(1,UUID.class),userId,status,status,limit,offset);
        return ids.stream().map(this::getOrder).toList();
    }
    public OrderResponse getOrder(UUID id) {
        var head = jdbc.queryForMap("select id,status,total,currency,created_at,paid_at from orders where id=?",id);
        List<OrderItemResponse> items = jdbc.query("select id,course_id,course_title_snapshot,unit_price_snapshot from order_items where order_id=? order by id",(rs,n)->new OrderItemResponse(rs.getObject("id",UUID.class),rs.getObject("course_id",UUID.class),rs.getString("course_title_snapshot"),rs.getBigDecimal("unit_price_snapshot")),id);
        return new OrderResponse((UUID)head.get("id"),(String)head.get("status"),(BigDecimal)head.get("total"),(String)head.get("currency"),((Timestamp)head.get("created_at")).toInstant(),head.get("paid_at")==null?null:((Timestamp)head.get("paid_at")).toInstant(),items);
    }
    public UUID orderOwner(UUID id) { return jdbc.queryForObject("select user_id from orders where id=?",UUID.class,id); }
    public String lockOrder(UUID id) { return jdbc.queryForObject("select status from orders where id=? for update",String.class,id); }
    public long orderCode(UUID id) { return jdbc.queryForObject("select payos_order_code from orders where id=?",Long.class,id); }
    public UUID createPayment(UUID orderId, BigDecimal amount, String paymentLinkId, String checkoutUrl, String qr, Instant expiresAt) {
        return jdbc.queryForObject("insert into payments(order_id,provider,amount,currency,status,payment_link_id,checkout_url,qr_code,expires_at) values (?,'PAYOS',?,'VND','PENDING',?,?,?,?) returning id",UUID.class,orderId,amount,paymentLinkId,checkoutUrl,qr,Timestamp.from(expiresAt));
    }
    public boolean hasPendingPayment(UUID orderId) { return Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from payments where order_id=? and status='PENDING')",Boolean.class,orderId)); }
    public PendingPayment pendingPayment(UUID orderId) {
        return jdbc.query("select id,payment_link_id,checkout_url,qr_code,expires_at from payments where order_id=? and status='PENDING' order by created_at desc limit 1",
                (rs,n)->new PendingPayment(rs.getObject("id",UUID.class),rs.getString("payment_link_id"),rs.getString("checkout_url"),rs.getString("qr_code"),rs.getTimestamp("expires_at").toInstant()),orderId)
                .stream().findFirst().orElse(null);
    }
    public void markPaymentFailed(UUID paymentId) { jdbc.update("update payments set status='FAILED' where id=? and status='PENDING'",paymentId); }
    public UUID applyPayment(long orderCode, long amount, String currency, String reference, String linkId, boolean successful) {
        Map<String,Object> order = jdbc.queryForMap("select id,total,status from orders where payos_order_code=? for update",orderCode);
        UUID id=(UUID)order.get("id");
        if (!"VND".equals(currency) || ((BigDecimal)order.get("total")).compareTo(BigDecimal.valueOf(amount))!=0) throw new IllegalArgumentException("PayOS amount/currency mismatch");
        UUID paymentId=jdbc.queryForObject("select id from payments where order_id=? and payment_link_id=? for update",UUID.class,id,linkId);
        String paymentStatus=jdbc.queryForObject("select status from payments where id=?",String.class,paymentId);
        if ("SUCCESS".equals(paymentStatus)) return null;
        if (!successful) {
            jdbc.update("update payments set status='FAILED' where id=? and status='PENDING'", paymentId);
            return null;
        }
        jdbc.update("update payments set status='SUCCESS',provider_transaction_id=?,raw_reference=?,paid_at=current_timestamp where id=?",reference,reference,paymentId);
        if (!"PENDING".equals(order.get("status"))) return null;
        jdbc.update("update orders set status='PAID',paid_at=current_timestamp where id=?",id);
        jdbc.update("insert into enrollments(user_id,course_id,order_item_id,source,status) select o.user_id,oi.course_id,oi.id,'PURCHASE','ACTIVE' from orders o join order_items oi on oi.order_id=o.id where o.id=? on conflict(user_id,course_id) do update set status='ACTIVE', revoked_at=null, enrolled_at=current_timestamp, order_item_id=excluded.order_item_id, source='PURCHASE' where enrollments.status='REVOKED'",id);
        return id;
    }
    public String buyerEmail(UUID orderId) {
        return jdbc.queryForObject("select u.email from orders o join users u on u.id=o.user_id where o.id=?",
                String.class, orderId);
    }
    public boolean existsCourseInOrder(UUID userId, UUID courseId) { return Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from orders o join order_items oi on oi.order_id=o.id where o.user_id=? and oi.course_id=? and o.status='PAID')",Boolean.class,userId,courseId)); }
    public record PendingPayment(UUID id,String paymentLinkId,String checkoutUrl,String qrCode,java.time.Instant expiresAt){}
    public List<OrderResponse> adminOrders(String status,String q,int limit,int offset) {
        String filter=" where (cast(? as text) is null or o.status=?) and (cast(? as text) is null or u.email ilike '%'||?||'%' or cast(o.id as text) ilike '%'||?||'%')";
        List<UUID> ids=jdbc.query("select o.id from orders o join users u on u.id=o.user_id"+filter+" order by o.created_at desc limit ? offset ?",(rs,n)->rs.getObject(1,UUID.class),status,status,q,q,q,limit,offset);
        return ids.stream().map(this::getOrder).toList();
    }
    public List<TransactionResponse> transactions(String status, Instant from, Instant to, int limit, int offset) {
        Timestamp start = from == null ? null : Timestamp.from(from);
        Timestamp end = to == null ? null : Timestamp.from(to);
        return jdbc.query("""
                select p.id payment_id,o.id order_id,u.email,p.amount,p.currency,p.status,p.provider,
                       p.provider_transaction_id,p.created_at,p.paid_at
                from payments p join orders o on o.id=p.order_id join users u on u.id=o.user_id
                where (cast(? as text) is null or p.status=?)
                  and (cast(? as timestamptz) is null or coalesce(p.paid_at, p.created_at) >= ?)
                  and (cast(? as timestamptz) is null or coalesce(p.paid_at, p.created_at) < ?)
                order by coalesce(p.paid_at, p.created_at) desc, p.id desc limit ? offset ?
                """,(rs,n)->new TransactionResponse(rs.getObject("payment_id",UUID.class),rs.getObject("order_id",UUID.class),rs.getString("email"),rs.getBigDecimal("amount"),rs.getString("currency"),rs.getString("status"),rs.getString("provider"),rs.getString("provider_transaction_id"),rs.getTimestamp("created_at").toInstant(),rs.getTimestamp("paid_at")==null?null:rs.getTimestamp("paid_at").toInstant()),status,status,start,start,end,end,limit,offset);
    }
}
