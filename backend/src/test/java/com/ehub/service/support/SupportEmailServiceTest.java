package com.ehub.service.support;

import com.ehub.entity.support.SupportRequest;
import com.ehub.entity.support.SupportTopic;
import jakarta.mail.SendFailedException;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SupportEmailServiceTest {
    @Test
    void retriesTransientRepliesButStopsOnPermanentSmtpRejection() {
        assertTrue(SupportEmailService.isRetryable(new MailSendException(
                Map.of("message", new SendFailedException("451 Temporary error")))));
        assertFalse(SupportEmailService.isRetryable(new MailSendException(
                Map.of("message", new SendFailedException("550 Recipient rejected")))));
    }

    @Test
    void observesDelayAndRejectsStaleOrDuplicateResends() {
        var request = new SupportRequest("Test", "test@example.invalid", SupportTopic.OTHER, "Help");
        Instant now = request.getEmailNextAttemptAt();
        assertTrue(request.isEmailDue(now));
        request.startEmail(now);
        assertFalse(request.canResend(1));
        request.emailFailed(now, true);
        assertEquals(now.plusSeconds(60), request.getEmailNextAttemptAt());
        assertFalse(request.isEmailDue(now.plusSeconds(59)));
        now = now.plusSeconds(60);
        request.startEmail(now);
        request.emailFailed(now, true);
        assertEquals(now.plusSeconds(300), request.getEmailNextAttemptAt());
        now = now.plusSeconds(300);
        request.startEmail(now);
        request.emailFailed(now, true);
        assertFalse(request.isEmailDue(now.plusSeconds(3600)));
        assertFalse(request.canResend(2));
        assertTrue(request.canResend(3));
    }
}
