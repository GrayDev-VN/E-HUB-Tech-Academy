package com.ehub.controller.payment;

import com.ehub.service.payment.PaymentWebhookService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController @RequiredArgsConstructor
public class PayosWebhookController {
    private final PaymentWebhookService webhook;
    @PostMapping(value="/api/v1/payments/callback",consumes=MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> payment(@RequestBody String body){webhook.handlePayment(body);return ResponseEntity.ok("OK");}
}
