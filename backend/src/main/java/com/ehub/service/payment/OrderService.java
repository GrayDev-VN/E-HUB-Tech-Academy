package com.ehub.service.payment;

import com.ehub.client.PayosClient;
import com.ehub.common.PageData;
import com.ehub.config.PayosProperties;
import com.ehub.dto.payment.*;
import com.ehub.entity.course.Course;
import com.ehub.entity.course.CourseType;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.repository.course.CourseRepository;
import com.ehub.repository.payment.CommerceRepository;
import com.ehub.repository.enrollment.EnrollmentRepository;
import com.ehub.service.user.CurrentLearnerProvider;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Service @RequiredArgsConstructor
public class OrderService {
    private final CommerceRepository commerce;
    private final CourseRepository courses;
    private final CurrentLearnerProvider learner;
    private final PayosClient payos;
    private final PayosProperties payosProperties;
    private final EnrollmentRepository enrollments;

    @org.springframework.beans.factory.annotation.Value("${PAYOS_CHECKOUT_ENABLED:true}")
    private boolean checkoutEnabled = true;

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        UUID userId=learnerId();
        List<UUID> ids=request.courseIds().stream().distinct().toList();
        if(ids.size()!=request.courseIds().size() || ids.isEmpty()) throw new BaseException(ErrorCode.VALIDATION_FAILED);
        commerce.lockBuyer(userId);
        for (UUID course : ids) {
            if (commerce.overlapsPending(userId, course, null)) throw new BaseException(ErrorCode.PENDING_COURSE_ORDER);
        }
        List<Course> selected=courses.findAllById(ids);
        if(selected.size()!=ids.size()) throw new BaseException(ErrorCode.COURSE_NOT_FOUND);
        if(selected.stream().anyMatch(c->c.getType()!=CourseType.PAID || c.getPrice()==null || c.getPrice().signum()<=0))
            throw new BaseException(ErrorCode.PAID_COURSE_PRICE_INVALID);
        if(selected.stream().anyMatch(c->enrollments.findByUserIdAndCourseId(userId,c.getId()).filter(e->e.getStatus().name().equals("ACTIVE")).isPresent()))
            throw new BaseException(ErrorCode.COURSE_ALREADY_OWNED);
        BigDecimal total=selected.stream().map(Course::getPrice).reduce(BigDecimal.ZERO,BigDecimal::add);
        long code=commerce.nextPayosOrderCode();
        UUID orderId=commerce.insertOrder(userId,code,total);
        selected.forEach(c->commerce.insertOrderItem(orderId,c.getId(),c.getTitle(),c.getPrice()));
        commerce.removeCartCourses(userId,ids);
        return commerce.getOrder(orderId);
    }
    @Transactional(readOnly = true)
    public PageData<OrderResponse> mine(int page,int size,String status) {
        checkPage(page,size);
        if(status!=null&&!Set.of("PENDING","PAID","CANCELLED").contains(status))throw new BaseException(ErrorCode.VALIDATION_FAILED);
        UUID buyer=learnerId();
        return PageData.of(commerce.orders(buyer,status,size,page*size),page,size,commerce.countOrders(buyer,status,null));
    }
    @Transactional(readOnly = true)
    public OrderResponse get(UUID id) {
        UUID owner;
        try { owner=commerce.orderOwner(id); } catch (Exception ex) { throw new BaseException(ErrorCode.ORDER_NOT_FOUND); }
        if(!owner.equals(learner.getCurrentLearner().getUserId()) && !"ADMIN".equals(learner.getCurrentLearner().getRole()))
            throw new BaseException(ErrorCode.ORDER_ACCESS_DENIED);
        return commerce.getOrder(id);
    }
    @Transactional
    public PaymentSessionResponse createPayment(UUID orderId) {
        UUID currentUser=learnerId();
        UUID owner;
        try { owner=commerce.orderOwner(orderId); } catch(Exception ex) { throw new BaseException(ErrorCode.ORDER_NOT_FOUND); }
        if(!currentUser.equals(owner))throw new BaseException(ErrorCode.ORDER_ACCESS_DENIED);
        commerce.lockBuyer(currentUser);
        OrderResponse order=get(orderId);
        String status;
        try { status=commerce.lockOrder(orderId); } catch(Exception ex) { throw new BaseException(ErrorCode.ORDER_NOT_FOUND); }
        if(!"PENDING".equals(status)) throw new BaseException(ErrorCode.ORDER_STATE_INVALID);
        if(!checkoutEnabled || !payosProperties.enabled()) throw new BaseException(ErrorCode.PAYMENT_CONFIGURATION_INVALID);
        if ("REVIEW".equals(order.paymentStatus())) throw new BaseException(ErrorCode.PAYMENT_CHECK_REQUIRED);
        if (commerce.ownsAnyItem(orderId)) throw new BaseException(ErrorCode.COURSE_ALREADY_OWNED);
        for (var item : order.items()) {
            if (commerce.overlapsPending(currentUser, item.courseId(), orderId)) {
                throw new BaseException(ErrorCode.PENDING_COURSE_ORDER);
            }
        }
        var oldPayment=commerce.pendingPayment(orderId);
        if(oldPayment!=null&&oldPayment.expiresAt().isAfter(Instant.now()))
            return new PaymentSessionResponse(oldPayment.id(),"PAYOS",oldPayment.checkoutUrl(),oldPayment.qrCode(),oldPayment.expiresAt());
        if (oldPayment != null) {
            JsonNode remote = checkedPayment(order, oldPayment);
            if (!closedWithoutPayment(remote)) throw new BaseException(ErrorCode.PAYMENT_CHECK_REQUIRED);
            commerce.markPaymentFailed(oldPayment.id());
        }
        if (commerce.hasPayment(orderId)) commerce.renewCode(orderId);
        int amount;
        try { amount=order.total().intValueExact(); } catch (ArithmeticException ex) { throw new BaseException(ErrorCode.PAID_COURSE_PRICE_INVALID); }
        long code=commerce.orderCode(orderId);
        JsonNode data=payos.createPayment(code, amount, orderId);
        String checkout=data.path("checkoutUrl").asText();
        String qr=data.path("qrCode").asText();
        String link=data.path("paymentLinkId").asText();
        if(checkout.isBlank() || qr.isBlank() || link.isBlank()) throw new BaseException(ErrorCode.PAYMENT_CONFIGURATION_INVALID);
        Instant expiresAt=Instant.now().plusSeconds(15*60);
        UUID id=commerce.createPayment(orderId,order.total(),link,checkout,qr,expiresAt);
        return new PaymentSessionResponse(id,"PAYOS",checkout,qr,expiresAt);
    }
    private JsonNode checkedPayment(OrderResponse order, CommerceRepository.PendingPayment pending) {
        JsonNode remote = payos.getPayment(pending.paymentLinkId());
        if (!pending.paymentLinkId().equals(remote.path("id").asText())
                || commerce.orderCode(order.id()) != remote.path("orderCode").asLong(-1)
                || order.total().longValueExact() != remote.path("amount").asLong(-1)) {
            throw new BaseException(ErrorCode.PAYMENT_CHECK_REQUIRED);
        }
        return remote;
    }

    private boolean closedWithoutPayment(JsonNode remote) {
        return Set.of("CANCELLED","EXPIRED").contains(remote.path("status").asText())
                && remote.path("amountPaid").asLong(-1)==0;
    }

    @Transactional
    public OrderResponse checkPayment(UUID orderId) {
        var order = get(orderId);
        commerce.lockBuyer(commerce.orderOwner(orderId));
        if (!"PENDING".equals(commerce.lockOrder(orderId))) return commerce.getOrder(orderId);
        var pending = commerce.pendingPayment(orderId);
        if (pending == null) return commerce.getOrder(orderId);
        var remote = checkedPayment(order,pending);
        if (closedWithoutPayment(remote)) {
            commerce.markPaymentFailed(pending.id());
        } else if ("PAID".equals(remote.path("status").asText())) {
            // Never grant access from a redirect or an unsigned browser response.
            // Await a verified webhook. Keep the transaction visible for reconciliation.
            commerce.missingCallback(commerce.orderCode(orderId), pending.paymentLinkId(),
                    remote.path("amountPaid").asLong(-1));
        }
        return commerce.getOrder(orderId);
    }

    @Transactional(readOnly=true)
    public PageData<PaymentExceptionResponse> exceptions(int page, int size) {
        checkPage(page,size);
        if(!"ADMIN".equals(learner.getCurrentLearner().getRole()))throw new BaseException(ErrorCode.ORDER_ACCESS_DENIED);
        return PageData.of(commerce.exceptions(size,page*size),page,size,commerce.countExceptions());
    }

    @Transactional(readOnly=true)
    public PageData<OrderResponse> adminOrders(String status, String query, int page, int size) {
        if(page<0||size<1||size>100||page>Integer.MAX_VALUE/size)throw new BaseException(ErrorCode.INVALID_PAGINATION);
        if(status!=null&&!Set.of("PENDING","PAID","CANCELLED").contains(status))throw new BaseException(ErrorCode.VALIDATION_FAILED);
        if(!"ADMIN".equals(learner.getCurrentLearner().getRole()))throw new BaseException(ErrorCode.ORDER_ACCESS_DENIED);
        return PageData.of(commerce.adminOrders(status,query,size,page*size),page,size,commerce.countOrders(null,status,query));
    }
    @Transactional(readOnly=true)
    public PageData<TransactionResponse> transactions(String status, Instant from, Instant to, int page, int size) {
        if(page<0||size<1||size>100||page>Integer.MAX_VALUE/size)throw new BaseException(ErrorCode.INVALID_PAGINATION);
        if(status!=null&&!Set.of("PENDING","SUCCESS","FAILED").contains(status))throw new BaseException(ErrorCode.VALIDATION_FAILED);
        if(!"ADMIN".equals(learner.getCurrentLearner().getRole()))throw new BaseException(ErrorCode.ORDER_ACCESS_DENIED);
        if (from != null && to != null && !from.isBefore(to)) {
            throw new BaseException(ErrorCode.DASHBOARD_PERIOD_INVALID);
        }
        return PageData.of(commerce.transactions(status,from,to,size,page*size),page,size,commerce.countTransactions(status,from,to));
    }
    private UUID learnerId() {
        var current=learner.getCurrentLearner();
        if(!"LEARNER".equals(current.getRole()) || !"ACTIVE".equals(current.getStatus())) throw new BaseException(ErrorCode.LEARNER_ACCESS_DENIED);
        return current.getUserId();
    }
    private void checkPage(int page,int size){if(page<0||size<1||size>100||page>Integer.MAX_VALUE/size)throw new BaseException(ErrorCode.INVALID_PAGINATION);}
}
