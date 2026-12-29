package com.ehub.service.support;

import com.ehub.dto.support.SupportRequestInput;
import com.ehub.dto.support.SupportRequestResponse;
import com.ehub.entity.support.SupportRequest;
import com.ehub.entity.support.SupportTopic;
import com.ehub.entity.support.SupportEmailStatus;
import com.ehub.mapper.support.SupportRequestMapper;
import com.ehub.repository.support.SupportRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SupportRequestServiceTest {
    @Mock private SupportRequestRepository requests;
    @Mock private SupportRequestMapper mapper;
    @Mock private ApplicationEventPublisher events;
    @InjectMocks private SupportRequestService service;

    @Test
    void storesSupportRequestBeforePublishingEmailEvent() {
        UUID id = UUID.randomUUID();
        SupportRequestInput input = new SupportRequestInput(
                "Learner", "learner@example.com", SupportTopic.ACCOUNT, "Please help");
        SupportRequest saved = mock(SupportRequest.class);
        when(saved.getId()).thenReturn(id);
        SupportRequestResponse expected = new SupportRequestResponse(
                id, input.name(), input.email(), input.topic(), input.message(), Instant.now(), null,
                SupportEmailStatus.PENDING, 0, null, Instant.now());
        when(requests.saveAndFlush(any(SupportRequest.class))).thenReturn(saved);
        when(mapper.toResponse(saved)).thenReturn(expected);

        SupportRequestResponse response = service.submit(input);

        assertEquals(expected, response);
        ArgumentCaptor<SupportRequestSubmitted> event = ArgumentCaptor.forClass(SupportRequestSubmitted.class);
        var order = inOrder(requests, events);
        order.verify(requests).saveAndFlush(any(SupportRequest.class));
        order.verify(events).publishEvent(event.capture());
        assertEquals(id, event.getValue().requestId());
    }
}
