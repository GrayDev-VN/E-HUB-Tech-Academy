package com.ehub.service.support;

import com.ehub.dto.support.SupportRequestInput;
import com.ehub.dto.support.SupportRequestResponse;
import com.ehub.entity.support.SupportRequest;
import com.ehub.exception.BaseException;
import com.ehub.repository.support.SupportRequestRepository;
import com.ehub.service.email.AccountEmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class SupportEmailService {
    private final SupportRequestRepository requests;
    private final SupportEmailState state;
    private final AccountEmailService email;

    @TransactionalEventListener
    public void onSubmitted(SupportRequestSubmitted event) {
        sendIfDue(event.requestId());
    }

    @Scheduled(cron = "${app.mail.support-retry-cron:*/15 * * * * *}")
    public void processDueEmails() {
        Instant now = Instant.now();
        requests.recoverInterruptedEmails(now.minus(Duration.ofMinutes(5)));
        requests.dueEmailIds(now, PageRequest.of(0, 20)).forEach(this::sendIfDue);
    }

    private void sendIfDue(UUID id) {
        state.claimDue(id).ifPresent(this::deliver);
    }

    public SupportRequestResponse resend(UUID id, int expectedAttempts) {
        return deliver(state.claimManual(id, expectedAttempts));
    }

    private SupportRequestResponse deliver(SupportRequest attempt) {
        try {
            email.sendSupport(new SupportRequestInput(attempt.getName(), attempt.getEmail(),
                    attempt.getTopic(), attempt.getMessage()));
        } catch (MailException | BaseException failure) {
            log.warn("Support email failed: request={}, attempt={}, reason={}",
                    attempt.getId(), attempt.getEmailAttempts(), failure.getClass().getSimpleName());
            return state.finish(attempt, false, isRetryable(failure));
        }
        return state.finish(attempt, true, false);
    }

    static boolean isRetryable(Exception failure) {
        if (!(failure instanceof MailSendException sendFailure)) return false;
        // Spring can wrap SMTP replies per message. A 5xx reply is a permanent rejection.
        if (permanentlyRejected(sendFailure.getCause())) return false;
        for (Exception cause : sendFailure.getMessageExceptions()) {
            if (permanentlyRejected(cause)) return false;
        }
        return true;
    }

    private static boolean permanentlyRejected(Throwable cause) {
        while (cause != null) {
            if (cause instanceof jakarta.mail.AuthenticationFailedException) return true;
            if (cause instanceof jakarta.mail.MessagingException && cause.getMessage() != null
                    && cause.getMessage().matches("(?s)^5[0-9]{2}[- ].*")) return true;
            cause = cause.getCause();
        }
        return false;
    }
}
