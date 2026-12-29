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
        List<UUID> ids = jdbc.query("select id from orders where user_id=? order by created_at desc,id desc limit ? offset ?", (rs,n)->rs.getObject(1,UUID.class),userId,limit,offset);
        return ids.stream().map(id -> getOrder(id)).toList();
    }
    public List<OrderResponse> orders(UUID userId,String status,int limit,int offset) {
        List<UUID> ids=jdbc.query("select id from orders where user_id=? and (cast(? as text) is null or status=?) order by created_at desc,id desc limit ? offset ?",(rs,n)->rs.getObject(1,UUID.class),userId,status,status,limit,offset);
        return ids.stream().map(this::getOrder).toList();
    }
    public OrderResponse getOrder(UUID id) {
        var head = jdbc.queryForMap("""
                select id,status,total,currency,created_at,paid_at,
                  (select case
                     when p.status='PENDING' and exists (
                        select 1 from payment_exceptions x where x.order_code=p.provider_order_code
                          and x.link_id=p.payment_link_id and x.reason in ('MISSING_CALLBACK','AMOUNT_MISMATCH','REUSED_REFERENCE')
                     ) then 'REVIEW'
                     when p.status='PENDING' and p.expires_at<=current_timestamp then 'EXPIRED'
                     else p.status end from payments p where p.order_id=orders.id
                   order by p.created_at desc,p.id desc limit 1) payment_status
                from orders where id=?
                """,id);
        List<OrderItemResponse> items = jdbc.query("select id,course_id,course_title_snapshot,unit_price_snapshot from order_items where order_id=? order by id",(rs,n)->new OrderItemResponse(rs.getObject("id",UUID.class),rs.getObject("course_id",UUID.class),rs.getString("course_title_snapshot"),rs.getBigDecimal("unit_price_snapshot")),id);
        return new OrderResponse((UUID)head.get("id"),(String)head.get("status"),(BigDecimal)head.get("total"),(String)head.get("currency"),((Timestamp)head.get("created_at")).toInstant(),head.get("paid_at")==null?null:((Timestamp)head.get("paid_at")).toInstant(),items,(String)head.get("payment_status"));
    }
    public UUID orderOwner(UUID id) { return jdbc.queryForObject("select user_id from orders where id=?",UUID.class,id); }
    public String lockOrder(UUID id) { return jdbc.queryForObject("select status from orders where id=? for update",String.class,id); }
    public long orderCode(UUID id) { return jdbc.queryForObject("select payos_order_code from orders where id=?",Long.class,id); }
    public UUID createPayment(UUID orderId, BigDecimal amount, String paymentLinkId, String checkoutUrl, String qr, Instant expiresAt) {
        return jdbc.queryForObject("insert into payments(order_id,provider,amount,currency,status,payment_link_id,checkout_url,qr_code,expires_at,provider_order_code) values (?,'PAYOS',?,'VND','PENDING',?,?,?,?,?) returning id",UUID.class,orderId,amount,paymentLinkId,checkoutUrl,qr,Timestamp.from(expiresAt),orderCode(orderId));
    }
    public boolean hasPendingPayment(UUID orderId) { return Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from payments where order_id=? and status='PENDING')",Boolean.class,orderId)); }
    public PendingPayment pendingPayment(UUID orderId) {
        return jdbc.query("select id,payment_link_id,checkout_url,qr_code,expires_at from payments where order_id=? and status='PENDING' order by created_at desc,id desc limit 1",
                (rs,n)->new PendingPayment(rs.getObject("id",UUID.class),rs.getString("payment_link_id"),rs.getString("checkout_url"),rs.getString("qr_code"),rs.getTimestamp("expires_at").toInstant()),orderId)
                .stream().findFirst().orElse(null);
    }
    public void markPaymentFailed(UUID paymentId) { jdbc.update("update payments set status='FAILED' where id=? and status='PENDING'",paymentId); }
    public void lockBuyer(UUID buyer) {
        jdbc.queryForObject("select id from users where id=? for update", UUID.class, buyer);
    }

    public boolean overlapsPending(UUID buyer, UUID course, UUID exceptOrder) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                select exists(select 1 from orders o join order_items i on i.order_id=o.id
                where o.user_id=? and i.course_id=? and o.status='PENDING'
                and o.id is distinct from cast(? as uuid))
                """, Boolean.class, buyer, course, exceptOrder));
    }

    public boolean ownsAnyItem(UUID order) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                select exists(select 1 from orders o join order_items i on i.order_id=o.id
                    join enrollments e on e.course_id=i.course_id and e.user_id=o.user_id
                    where o.id=? and e.status='ACTIVE')
                """, Boolean.class, order));
    }

    public void renewCode(UUID order) {
        jdbc.update("update orders set payos_order_code=nextval('payos_order_code_seq') where id=?",order);
    }

    public boolean hasPayment(UUID order) {
        return Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from payments where order_id=?)",Boolean.class,order));
    }

    public UUID applyPayment(long code, long amount, String currency, String ref, String link, boolean successful) {
        // Same lock order as checkout. Unknown signed events must be durable before returning 2xx.
        var rows = jdbc.queryForList("""
                select p.id,p.order_id,o.user_id from payments p join orders o on o.id=p.order_id
                where p.provider='PAYOS' and p.provider_order_code=? and p.payment_link_id=?
                """, code, link);
        if (rows.size() != 1) {
            return flag(code, amount, currency, ref, link, "UNKNOWN_LINK");
        }
        var match = rows.get(0);
        UUID order = (UUID) match.get("order_id");
        UUID payment = (UUID) match.get("id");
        lockBuyer((UUID) match.get("user_id"));
        String orderStatus = lockOrder(order);
        var p = jdbc.queryForMap("select status,amount,currency,provider_transaction_id from payments where id=? for update", payment);
        if (!"VND".equals(currency) || !currency.equals(p.get("currency"))
                || ((BigDecimal) p.get("amount")).compareTo(BigDecimal.valueOf(amount)) != 0
                || getOrder(order).total().compareTo(BigDecimal.valueOf(amount)) != 0) {
            return flag(code, amount, currency, ref, link, "AMOUNT_MISMATCH");
        }
        if ("SUCCESS".equals(p.get("status"))) {
            if (ref.equals(p.get("provider_transaction_id"))) return null;
            return flag(code, amount, currency, ref, link, "EXTRA_TRANSFER");
        }
        if (!successful) {
            markPaymentFailed(payment);
            return null;
        }
        if (!"PENDING".equals(orderStatus) || !"PENDING".equals(p.get("status")) || orderCode(order)!=code) {
            return flag(code, amount, currency, ref, link, "LATE_TRANSFER");
        }
        if (ownsAnyItem(order)) return flag(code, amount, currency, ref, link, "ALREADY_OWNED");
        if (Boolean.TRUE.equals(jdbc.queryForObject(
                "select exists(select 1 from payments where provider='PAYOS' and provider_transaction_id=?)",
                Boolean.class, ref))) {
            return flag(code, amount, currency, ref, link, "REUSED_REFERENCE");
        }
        jdbc.update("update payments set status='SUCCESS',provider_transaction_id=?,raw_reference=?,paid_at=current_timestamp where id=?",ref,ref,payment);
        jdbc.update("update orders set status='PAID',paid_at=current_timestamp where id=?",order);
        int granted = jdbc.update("""
                insert into enrollments(user_id,course_id,order_item_id,source,status)
                select o.user_id,i.course_id,i.id,'PURCHASE','ACTIVE' from orders o
                join order_items i on i.order_id=o.id where o.id=?
                on conflict(user_id,course_id) do update set status='ACTIVE', revoked_at=null,
                enrolled_at=current_timestamp, order_item_id=excluded.order_item_id, source='PURCHASE'
                where enrollments.status='REVOKED'
                """, order);
        if (granted == 0 || granted != getOrder(order).items().size()) {
            throw new IllegalStateException("Could not grant every order item");
        }
        return order;
    }

    public void missingCallback(long code, String link, long amount) {
        flag(code, amount, "VND", link, link, "MISSING_CALLBACK");
    }

    private UUID flag(long code, long amount, String currency, String ref, String link, String reason) {
        jdbc.update("""
                insert into payment_exceptions(order_code,amount,currency,reference,link_id,reason)
                values (?,?,?,?,?,?) on conflict do nothing
                """, code, amount, currency, ref, link, reason);
        return null;
    }

    public List<PaymentExceptionResponse> exceptions(int limit, int offset) {
        return jdbc.query("select * from payment_exceptions order by received_at desc, id desc limit ? offset ?",
                (rs,n) -> new PaymentExceptionResponse(rs.getObject("id",UUID.class),rs.getLong("order_code"),
                        rs.getString("reference"),rs.getLong("amount"),rs.getString("currency"),
                        rs.getString("reason"),rs.getTimestamp("received_at").toInstant()),limit,offset);
    }

    public long countExceptions() {
        return jdbc.queryForObject("select count(*) from payment_exceptions",Long.class);
    }

    public long countOrders(UUID buyer, String status, String q) {
        return jdbc.queryForObject("""
                select count(*) from orders o join users u on u.id=o.user_id
                where (cast(? as uuid) is null or o.user_id=?) and (cast(? as text) is null or o.status=?)
                and (cast(? as text) is null or u.email ilike '%'||?||'%' or cast(o.id as text) ilike '%'||?||'%')
                """, Long.class,buyer,buyer,status,status,q,q,q);
    }

    public long countTransactions(String status, Instant from, Instant to) {
        Timestamp start=from==null? null : Timestamp.from(from);
        Timestamp end=to==null? null : Timestamp.from(to);
        return jdbc.queryForObject("""
                select count(*) from payments where (cast(? as text) is null or status=?)
                and (cast(? as timestamptz) is null or coalesce(paid_at,created_at)>=?)
                and (cast(? as timestamptz) is null or coalesce(paid_at,created_at)<?)
                """, Long.class,status,status,start,start,end,end);
    }

    public String buyerEmail(UUID orderId) {
        return jdbc.queryForObject("select u.email from orders o join users u on u.id=o.user_id where o.id=?",
                String.class, orderId);
    }
    public boolean existsCourseInOrder(UUID userId, UUID courseId) { return Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from orders o join order_items oi on oi.order_id=o.id where o.user_id=? and oi.course_id=? and o.status='PAID')",Boolean.class,userId,courseId)); }
    public record PendingPayment(UUID id,String paymentLinkId,String checkoutUrl,String qrCode,java.time.Instant expiresAt){}
    public List<OrderResponse> adminOrders(String status,String q,int limit,int offset) {
        String filter=" where (cast(? as text) is null or o.status=?) and (cast(? as text) is null or u.email ilike '%'||?||'%' or cast(o.id as text) ilike '%'||?||'%')";
        List<UUID> ids=jdbc.query("select o.id from orders o join users u on u.id=o.user_id"+filter+" order by o.created_at desc,o.id desc limit ? offset ?",(rs,n)->rs.getObject(1,UUID.class),status,status,q,q,q,limit,offset);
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
