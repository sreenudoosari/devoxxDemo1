package com.devoxx.devoxxdemo1.web.dto;

import com.devoxx.devoxxdemo1.entity.Payment;
import com.devoxx.devoxxdemo1.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentStatusResponse(
        String reference,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        Instant createdAt
) {
    public static PaymentStatusResponse from(Payment payment) {
        return new PaymentStatusResponse(
                payment.getReference(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus(),
                payment.getCreatedAt()
        );
    }
}
