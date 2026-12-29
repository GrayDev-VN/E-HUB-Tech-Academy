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

import com.ehub.common.PageData;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Set;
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
    @Transactional(readOnly=true)
    public PageData<RefundResponse> page(boolean admin, String status, int page, int size) {
        UUID actor = learnerId(admin ? "ADMIN" : "LEARNER");
        if (size < 1 || size > 100 || page < 0 || page > Integer.MAX_VALUE/size)
            throw new BaseException(ErrorCode.INVALID_PAGINATION);
        if (status != null && !Set.of("REQUESTED","APPROVED","REJECTED","PROCESSING","SUCCESS","FAILED").contains(status))
            throw new BaseException(ErrorCode.VALIDATION_FAILED);
        UUID user = admin ? null : actor;
        return PageData.of(refunds.page(user,status,size,page*size),page,size,refunds.count(user,status));
    }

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
        try {
            var result = payos.createPayout(ref, payout.amount(), "Hoan tien E-HUB", payout.bankBin(), payout.accountNumber());
            refunds.payoutStarted(refundId, result.path("id").asText(null));
        } catch (org.springframework.web.client.HttpClientErrorException ex) {
            if (Set.of(400,401,403,422).contains(ex.getStatusCode().value())) {
                // Explicit refusal, not a lost response. Allow review after configuration is fixed.
                refunds.releaseRejectedAttempt(refundId,ref);
                throw new BaseException(ErrorCode.PAYMENT_CONFIGURATION_INVALID);
            }
            throw new BaseException(ErrorCode.PAYMENT_CHECK_REQUIRED);
        } catch (org.springframework.web.client.RestClientException | IllegalStateException ex) {
            // A lost response does not prove that no transfer was made. Look up the same reference.
            throw new BaseException(ErrorCode.PAYMENT_CHECK_REQUIRED);
        }
        return find(refundId);
    }

    @Transactional
    public RefundResponse check(UUID id) {
        learnerId("ADMIN");
        if ("PROCESSING".equals(find(id).status())) reconcile(id);
        return find(id);
    }

    @Transactional
    public void payoutCallback(String rawBody) {
        try {
            var root = mapper.readTree(rawBody);
            if (!payos.verifyPayoutWebhook(root)) throw new BaseException(ErrorCode.PAYMENT_CALLBACK_INVALID);
            String reference = root.path("data").path("referenceId").asText("");
            if (reference.isBlank()) throw new BaseException(ErrorCode.PAYMENT_CALLBACK_INVALID);
            reconcile(refunds.findByReference(reference));
        } catch (com.fasterxml.jackson.core.JsonProcessingException | org.springframework.dao.EmptyResultDataAccessException ex) {
            throw new BaseException(ErrorCode.PAYMENT_CALLBACK_INVALID);
        }
    }

    private void reconcile(UUID id) {
        var payout = refunds.payout(id);
        if (!"PROCESSING".equals(payout.status())) return;
        // Read the provider record even when createPayout timed out before returning its id.
        JsonNode result = payos.getPayout(payout.referenceId());
        JsonNode transfers = result.path("transactions");
        if (!payout.referenceId().equals(result.path("referenceId").asText())
                || !transfers.isArray() || transfers.size()!=1) {
            throw new BaseException(ErrorCode.PAYMENT_CHECK_REQUIRED);
        }
        var transfer = transfers.get(0);
        if (!transfer.path("amount").isIntegralNumber() || transfer.path("amount").asLong()!=payout.amount()
                || !payout.bankBin().equals(transfer.path("toBin").asText())
                || !payout.accountNumber().equals(transfer.path("toAccountNumber").asText())) {
            throw new BaseException(ErrorCode.PAYMENT_CHECK_REQUIRED);
        }
        String state = transfer.path("state").asText();
        if ("SUCCEEDED".equals(state) && refunds.payoutCompleted(id,true)) {
            events.publishEvent(new CommerceEmail(refunds.requesterEmail(id),
                    "E-HUB | Đã hoàn tiền", "Yêu cầu " + id + " đã hoàn tiền thành công."));
        } else if ("FAILED".equals(state) || "REJECTED".equals(state)) {
            refunds.payoutCompleted(id,false);
        }
    }

    private RefundResponse find(UUID id) {
        var refund = refunds.get(id);
        if (refund == null) throw new BaseException(ErrorCode.REFUND_NOT_FOUND);
        return refund;
    }
    private UUID learnerId(String expected){var current=learner.getCurrentLearner();if(!expected.equals(current.getRole())||!"ACTIVE".equals(current.getStatus()))throw new BaseException(ErrorCode.LEARNER_ACCESS_DENIED);return current.getUserId();}
}
