package com.fintech.orderservice.dto;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
public class CreateOrderRequest {
    private UUID userId;
    private BigDecimal amount;
    private String currency;
}
