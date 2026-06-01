package com.fintech.paymentservice.consumer;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class PaymentFailedEvent {
    private UUID orderId;
    private String reason;

    public PaymentFailedEvent(UUID orderId, String reason) {
        this.orderId = orderId;
        this.reason = reason;
    }
}
