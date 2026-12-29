package com.ehub.service.payment;

import com.ehub.client.PayosClient;
import com.ehub.config.PayosProperties;
import com.ehub.exception.BaseException;
import com.ehub.repository.payment.CommerceRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentWebhookServiceTest {
    private static final String CHECKSUM="test-checksum-key";
    private final ObjectMapper mapper=new ObjectMapper();
    private final CommerceRepository commerce=mock(CommerceRepository.class);
    private final PayOSFixture fixture=new PayOSFixture();
    private final PaymentWebhookService service=new PaymentWebhookService(fixture.client, commerce,
            mock(org.springframework.context.ApplicationEventPublisher.class));

    @Test void validSuccessWebhookAppliesVerifiedAmountAndReference() throws Exception {
        String body=fixture.webhook(true);
        service.handlePayment(body);
        verify(commerce).applyPayment(123456789L,125000L,"VND","bank-ref-1","link-1",true);
    }

    @Test void confirmationSampleNeedsSignatureButNoLocalOrder() throws Exception {
        ObjectNode root=(ObjectNode)mapper.readTree(fixture.webhook(true));
        ObjectNode data=(ObjectNode)root.path("data");
        data.put("orderCode",123).put("amount",3000).put("reference","TF230204212323")
                .put("paymentLinkId","124c33293c43417ab7879e14c8d9eb18");
        assertThrows(BaseException.class, () -> service.handlePayment(root.toString()));
        root.put("signature",fixture.sign("amount=3000&code=00&currency=VND&orderCode=123&paymentLinkId=124c33293c43417ab7879e14c8d9eb18&reference=TF230204212323"));
        service.handlePayment(root.toString());
        verifyNoInteractions(commerce);
    }

    @Test void forgedWebhookIsRejectedAndDoesNotChangeOrder() throws Exception {
        ObjectNode root=(ObjectNode)mapper.readTree(fixture.webhook(true));
        root.with("data").put("amount",1L);
        assertThrows(BaseException.class,()->service.handlePayment(root.toString()));
        verifyNoInteractions(commerce);
    }

    private final class PayOSFixture {
        private final PayosClient client=new PayosClient(new PayosProperties(true,"client","api",CHECKSUM,"payout-key","https://front.test/return","https://front.test/cancel"));
        private String webhook(boolean successful) throws Exception {
            ObjectNode root=mapper.createObjectNode(); root.put("code","00"); root.put("desc","success"); root.put("success",successful);
            ObjectNode data=root.putObject("data"); data.put("orderCode",123456789L); data.put("amount",125000L); data.put("currency","VND"); data.put("reference","bank-ref-1"); data.put("paymentLinkId","link-1");
            data.put("code", "00");
            root.put("signature",sign("amount=125000&code=00&currency=VND&orderCode=123456789&paymentLinkId=link-1&reference=bank-ref-1"));
            return root.toString();
        }
        private String sign(String payload) throws Exception {Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(CHECKSUM.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));}
    }
}
