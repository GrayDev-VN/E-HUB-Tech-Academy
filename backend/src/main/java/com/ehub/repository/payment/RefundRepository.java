package com.ehub.repository.payment;

import com.ehub.dto.payment.RefundResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository @RequiredArgsConstructor
public class RefundRepository {
    private final JdbcTemplate jdbc;

    public List<RefundResponse> forUser(UUID userId) { return query("where r.requested_by=? order by r.id desc",userId); }
    public RefundResponse get(UUID id) {
        return query("where r.id=?",id).stream().findFirst().orElse(null);
    }

    private static final String FILTER = """
            where (cast(? as uuid) is null or r.requested_by=?)
              and (cast(? as text) is null or r.status=?)
            """;

    public List<RefundResponse> page(UUID user, String status, int limit, int offset) {
        return query(FILTER+" order by r.id desc limit ? offset ?",user,user,status,status,limit,offset);
    }

    public long count(UUID user, String status) {
        return jdbc.queryForObject("select count(*) from refunds r "+FILTER,Long.class,user,user,status,status);
    }
    private List<RefundResponse> query(String where,Object... args) {
        return jdbc.query("select r.id,r.order_item_id,r.amount,r.status,r.reason,r.provider_completed_at from refunds r "+where,
                (rs,n)->new RefundResponse(rs.getObject("id",UUID.class),rs.getObject("order_item_id",UUID.class),rs.getBigDecimal("amount"),rs.getString("status"),rs.getString("reason"),rs.getTimestamp("provider_completed_at")==null?null:rs.getTimestamp("provider_completed_at").toInstant()),args);
    }
    public boolean ownsPaidItem(UUID userId, UUID orderId, UUID itemId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                select exists(select 1 from order_items oi join orders o on o.id=oi.order_id
                    where oi.id=? and oi.order_id=? and o.user_id=? and o.status='PAID'
                    and exists (select 1 from payments p where p.order_id=o.id and p.status='SUCCESS'
                                and p.amount=o.total and p.currency=o.currency))
                """, Boolean.class, itemId, orderId, userId));
    }
    public UUID create(UUID userId,UUID itemId,String reason,String bin,String account,String accountName){return jdbc.queryForObject("insert into refunds(order_item_id,requested_by,amount,status,reason,bank_bin,bank_account_number,bank_account_name) select oi.id,?,oi.unit_price_snapshot,'REQUESTED',?,?,?,? from order_items oi where oi.id=? returning id",UUID.class,userId,reason,bin,account,accountName,itemId);}
    public boolean exists(UUID itemId){return Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from refunds where order_item_id=?)",Boolean.class,itemId));}
    public String status(UUID refundId){return jdbc.queryForObject("select status from refunds where id=?",String.class,refundId);}
    public RefundPayout payout(UUID refundId){return jdbc.queryForObject("select id,amount,bank_bin,bank_account_number,payout_reference_id,status from refunds where id=?",(rs,n)->new RefundPayout(rs.getObject("id",UUID.class),rs.getBigDecimal("amount").longValueExact(),rs.getString("bank_bin"),rs.getString("bank_account_number"),rs.getString("payout_reference_id"),rs.getString("status")),refundId);}
    public int approve(UUID id,UUID adminId,String reference){return jdbc.update("update refunds set reviewed_by=?,status='PROCESSING',payout_reference_id=? where id=? and status='REQUESTED'",adminId,reference,id);}
    public void releaseRejectedAttempt(UUID id, String ref) {
        jdbc.update("""
                update refunds set status='REQUESTED', reviewed_by=null, payout_reference_id=null
                where id=? and payout_reference_id=? and status='PROCESSING' and payout_id is null
                """, id, ref);
    }
    public int reject(UUID id, UUID adminId, String reason) {
        return jdbc.update("""
                update refunds set reviewed_by=?, status='REJECTED', reason=reason || ?
                where id=? and status='REQUESTED'
                """, adminId, reason == null || reason.isBlank() ? "" : "\nAdmin: " + reason.strip(), id);
    }
    public void payoutStarted(UUID id,String payoutId){jdbc.update("update refunds set payout_id=? where id=? and status='PROCESSING'",payoutId,id);}
    public UUID findByReference(String reference){return jdbc.queryForObject("select id from refunds where payout_reference_id=?",UUID.class,reference);}
    public boolean payoutCompleted(UUID id,boolean success){
        int changed=jdbc.update("update refunds set status=?,provider_completed_at=current_timestamp where id=? and status='PROCESSING'",success?"SUCCESS":"FAILED",id);
        if(changed>0&&success) jdbc.update("update enrollments e set status='REVOKED',revoked_at=current_timestamp from refunds r join order_items oi on oi.id=r.order_item_id where e.order_item_id=oi.id and r.id=? and e.status='ACTIVE'",id);
        return changed > 0;
    }
    public String requesterEmail(UUID id) {
        return jdbc.queryForObject("select u.email from refunds r join users u on u.id=r.requested_by where r.id=?",
                String.class, id);
    }
    public record RefundPayout(UUID id,long amount,String bankBin,String accountNumber,String referenceId,String status){}
}
