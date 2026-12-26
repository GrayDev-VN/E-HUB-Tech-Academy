package com.ehub.service.payment;

import com.ehub.dto.payment.*;
import com.ehub.entity.course.Course;
import com.ehub.entity.course.CourseType;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.repository.course.CourseRepository;
import com.ehub.repository.enrollment.EnrollmentRepository;
import com.ehub.repository.payment.CommerceRepository;
import com.ehub.service.user.CurrentLearnerProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service @RequiredArgsConstructor
public class CartService {
    private final CommerceRepository commerce;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final CurrentLearnerProvider learner;

    @Transactional(readOnly = true)
    public CartResponse get() {
        List<CartItemResponse> items=commerce.cart(learnerId());
        BigDecimal total=items.stream().map(CartItemResponse::price).reduce(BigDecimal.ZERO,BigDecimal::add);
        return new CartResponse(items,total,"VND");
    }
    @Transactional
    public void add(UUID courseId) {
        UUID userId=learnerId();
        Course course=courses.findById(courseId).orElseThrow(()->new BaseException(ErrorCode.COURSE_NOT_FOUND));
        if (course.getType()!=CourseType.PAID || course.getPrice()==null || course.getPrice().signum()<=0)
            throw new BaseException(ErrorCode.CART_COURSE_NOT_PURCHASABLE);
        if (enrollments.findByUserIdAndCourseId(userId,courseId).filter(e->e.getStatus().name().equals("ACTIVE")).isPresent())
            throw new BaseException(ErrorCode.COURSE_ALREADY_OWNED);
        commerce.addToCart(userId,courseId);
    }
    @Transactional public void remove(UUID itemId) { if (!commerce.removeCartItem(learnerId(),itemId)) throw new BaseException(ErrorCode.ORDER_NOT_FOUND); }
    @Transactional public void clear() { commerce.clearCart(learnerId()); }

    private UUID learnerId() {
        var context=learner.getCurrentLearner();
        if (!"LEARNER".equals(context.getRole()) || !"ACTIVE".equals(context.getStatus())) throw new BaseException(ErrorCode.LEARNER_ACCESS_DENIED);
        return context.getUserId();
    }
}
