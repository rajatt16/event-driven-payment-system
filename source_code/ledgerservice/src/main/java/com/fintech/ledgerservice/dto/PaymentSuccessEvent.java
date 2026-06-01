package com.fintech.ledgerservice.dto;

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
}
