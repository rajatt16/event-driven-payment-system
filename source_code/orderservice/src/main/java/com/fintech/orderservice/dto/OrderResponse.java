package com.fintech.orderservice.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class OrderResponse {
    private UUID orderId;
    private String status;

    public OrderResponse(UUID orderId, String status) {
        this.orderId = orderId;
        this.status = status;
    }
}
