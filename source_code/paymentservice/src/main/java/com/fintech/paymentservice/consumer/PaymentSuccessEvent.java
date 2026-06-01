package com.fintech.paymentservice.consumer;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
public class PaymentSuccessEvent {
    private UUID orderId;
    private UUID paymentId;
    private UUID userId;
    private BigDecimal amount;

    public PaymentSuccessEvent(UUID orderId, UUID paymentId, UUID userId, BigDecimal amount) {
        this.orderId = orderId;
        this.paymentId = paymentId;
        this.userId = userId;
        this.amount = amount;
    }
}
