package com.ehub.service.payment;

import com.ehub.client.PayosClient;
import com.ehub.dto.payment.*;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.repository.payment.RefundRepository;
import com.ehub.service.user.CurrentLearnerProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service @RequiredArgsConstructor
public class RefundService {
    private final RefundRepository refunds;
    private final CurrentLearnerProvider learner;
    private final PayosClient payos;
    private final ApplicationEventPublisher events;
    private final com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();

    @Transactional
    public List<RefundResponse> request(UUID orderId,RefundRequest body) {
        UUID userId=learnerId("LEARNER");
        if(body.orderItemIds().stream().distinct().count()!=body.orderItemIds().size()) throw new BaseException(ErrorCode.VALIDATION_FAILED);
        for(UUID itemId:body.orderItemIds()) {
            if(!refunds.ownsPaidItem(userId,orderId,itemId)||refunds.exists(itemId)) throw new BaseException(ErrorCode.REFUND_NOT_ALLOWED);
            refunds.create(userId,itemId,body.reason().strip(),body.bankBin().strip(),body.bankAccountNumber().strip(),body.bankAccountName().strip());
        }
        return refunds.forUser(userId);
    }
    @Transactional(readOnly=true) public List<RefundResponse> mine(){return refunds.forUser(learnerId("LEARNER"));}
    @Transactional(readOnly=true) public List<RefundResponse> all(){learnerId("ADMIN");return refunds.all();}

    public RefundResponse review(UUID refundId,RefundReviewRequest body) {
        UUID adminId=learnerId("ADMIN");
        if(!"REQUESTED".equals(refunds.status(refundId))) throw new BaseException(ErrorCode.ORDER_STATE_INVALID);
        if("REJECT".equals(body.decision())) {
            if (refunds.reject(refundId, adminId, body.reason()) != 1) {
                throw new BaseException(ErrorCode.ORDER_STATE_INVALID);
            }
            return find(refundId);
        }
        payos.requirePayoutConfigured();
        var payout=refunds.payout(refundId);
        String ref="EHR"+payout.id().toString().replace("-","").substring(0,24);
        if(refunds.approve(refundId,adminId,ref)!=1) throw new BaseException(ErrorCode.ORDER_STATE_INVALID);
        // Keep PROCESSING after a timeout so a late provider confirmation can still be applied.
        var result = payos.createPayout(ref, payout.amount(), "Hoan tien E-HUB", payout.bankBin(), payout.accountNumber());
        refunds.payoutStarted(refundId, result.path("id").asText(null));
        return find(refundId);
    }
    @Transactional
    public void payoutCallback(String rawBody) {
        try {
            var root=mapper.readTree(rawBody);
            if(!payos.verifyPayoutWebhook(root)) throw new BaseException(ErrorCode.PAYMENT_CALLBACK_INVALID);
            var data=root.path("data");
            String reference=data.path("referenceId").asText("");
            String state=data.path("state").asText(data.path("approvalState").asText(""));
            if(reference.isBlank()) throw new BaseException(ErrorCode.PAYMENT_CALLBACK_INVALID);
            UUID id=refunds.findByReference(reference);
            var payout = refunds.payout(id);
            if (!data.path("amount").isIntegralNumber() || data.path("amount").asLong() != payout.amount()) {
                throw new BaseException(ErrorCode.PAYMENT_CALLBACK_INVALID);
            }
            if ("SUCCEEDED".equals(state) && refunds.payoutCompleted(id,true)) {
                events.publishEvent(new CommerceEmail(refunds.requesterEmail(id),
                        "E-HUB | Đã hoàn tiền",
                        "Yêu cầu " + id + " đã hoàn tiền thành công. Bạn có thể xem lại trong đơn hàng."));
            }
            else if("FAILED".equals(state)||"REJECTED".equals(state)) refunds.payoutCompleted(id,false);
        } catch(BaseException ex){throw ex;} catch(Exception ex){throw new BaseException(ErrorCode.PAYMENT_CALLBACK_INVALID);}
    }
    private RefundResponse find(UUID id){return refunds.all().stream().filter(r->r.id().equals(id)).findFirst().orElseThrow(()->new BaseException(ErrorCode.REFUND_NOT_FOUND));}
    private UUID learnerId(String expected){var current=learner.getCurrentLearner();if(!expected.equals(current.getRole())||!"ACTIVE".equals(current.getStatus()))throw new BaseException(ErrorCode.LEARNER_ACCESS_DENIED);return current.getUserId();}
}
