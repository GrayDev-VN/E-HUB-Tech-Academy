package com.ehub.service.payment;

import com.ehub.client.PayosClient;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.repository.payment.CommerceRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class PaymentWebhookService {
    private final PayosClient payos;
    private final CommerceRepository commerce;
    private final ApplicationEventPublisher events;
    private final ObjectMapper mapper = new ObjectMapper();

    @Transactional
    public void handlePayment(String rawBody) {
        try {
            JsonNode root=mapper.readTree(rawBody);
            if(!payos.verifyWebhook(root)) throw new BaseException(ErrorCode.PAYMENT_CALLBACK_INVALID);
            JsonNode data=root.path("data");
            long orderCode=data.path("orderCode").asLong(-1);
            long amount=data.path("amount").asLong(-1);
            String currency=data.path("currency").asText("");
            String reference=data.path("reference").asText("");
            String linkId=data.path("paymentLinkId").asText("");
            if (!data.path("orderCode").isIntegralNumber() || !data.path("amount").isIntegralNumber()
                    || orderCode <= 0 || amount <= 0 || !"VND".equals(currency)
                    || reference.isBlank() || linkId.isBlank() || !data.path("code").isTextual()) {
                throw new BaseException(ErrorCode.PAYMENT_CALLBACK_INVALID);
            }
            UUID orderId = commerce.applyPayment(orderCode, amount, currency, reference, linkId,
                    "00".equals(data.path("code").asText()));
            if (orderId != null) {
                events.publishEvent(new CommerceEmail(commerce.buyerEmail(orderId),
                        "E-HUB | Đã thanh toán đơn hàng",
                        "Đơn " + orderId + " đã được thanh toán. Mở E-HUB để vào học."));
            }
        } catch (BaseException ex) { throw ex; }
        catch (Exception ex) { throw new BaseException(ErrorCode.PAYMENT_CALLBACK_INVALID); }
    }
}
