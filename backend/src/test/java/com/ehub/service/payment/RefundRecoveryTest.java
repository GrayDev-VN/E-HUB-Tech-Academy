package com.ehub.service.payment;

import com.ehub.client.PayosClient;
import com.ehub.dto.payment.RefundReviewRequest;
import com.ehub.dto.user.LearnerContext;
import com.ehub.exception.BaseException;
import com.ehub.repository.payment.RefundRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class RefundRecoveryTest {
    private final UUID id = UUID.randomUUID();
    private final UUID admin = UUID.randomUUID();
    private final RefundRepository store = mock(RefundRepository.class);
    private final PayosClient payos = mock(PayosClient.class);
    private final RefundService service = new RefundService(store,
            () -> new LearnerContext(admin,"ADMIN","ACTIVE"),payos,event -> {});

    private void submitWithFailure(RuntimeException failure) {
        when(store.status(id)).thenReturn("REQUESTED");
        when(store.payout(id)).thenReturn(new RefundRepository.RefundPayout(id,12000,"123","456",null,"REQUESTED"));
        when(store.approve(eq(id),eq(admin),anyString())).thenReturn(1);
        when(payos.createPayout(anyString(),eq(12000L),anyString(),eq("123"),eq("456"))).thenThrow(failure);
        assertThrows(BaseException.class, () -> service.review(id,new RefundReviewRequest("APPROVE","")));
        verify(store,never()).payoutCompleted(any(),anyBoolean());
    }

    @Test void timeoutKeepsReferenceForLookupWithoutAnotherTransfer() {
        submitWithFailure(new ResourceAccessException("timeout"));
        verify(store,never()).releaseRejectedAttempt(any(),anyString());
    }

    @Test void refusedCredentialsPermitAnotherReview() {
        submitWithFailure(new HttpClientErrorException(HttpStatus.UNAUTHORIZED));
        verify(store).releaseRejectedAttempt(eq(id),anyString());
    }
}
