package com.ehub.service.email;

import com.ehub.dto.support.SupportRequestInput;
import com.ehub.entity.support.SupportTopic;
import com.ehub.service.settings.AppSettingsService;
import com.ehub.exception.BaseException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountEmailServiceTest {
    @Test
    void sendsSupportRequestToConfiguredAddressAndSetsReplyTo() {
        ObjectProvider<JavaMailSender> senders = mock();
        JavaMailSender sender = mock();
        when(senders.getIfAvailable()).thenReturn(sender);
        var service = new AccountEmailService(senders, mock(AppSettingsService.class),
                "no-reply@example.com", "ndtoan.work@gmail.com", "http://localhost:5173");
        var request = new SupportRequestInput(
                "Learner", "learner@example.com", SupportTopic.ACCOUNT, "Please help");

        service.sendSupport(request);

        var message = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(message.capture());
        assertEquals("ndtoan.work@gmail.com", message.getValue().getTo()[0]);
        assertEquals("learner@example.com", message.getValue().getReplyTo());
    }

    @Test
    void missingSupportAddressReportsFailureToDeliveryService() {
        ObjectProvider<JavaMailSender> senders = mock();
        JavaMailSender sender = mock();
        when(senders.getIfAvailable()).thenReturn(sender);
        var service = new AccountEmailService(senders, mock(AppSettingsService.class),
                "no-reply@example.com", "", "http://localhost:5173");
        var request = new SupportRequestInput(
                "Learner", "learner@example.com", SupportTopic.ACCOUNT, "Please help");

        assertThrows(BaseException.class, () -> service.sendSupport(request));

        verify(sender, never()).send(any(SimpleMailMessage.class));
    }
}
