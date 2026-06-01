package com.fintech.orderservice.controller;

import com.fintech.orderservice.dto.CreateOrderRequest;
import com.fintech.orderservice.dto.OrderResponse;
import com.fintech.orderservice.entity.Order;
import com.fintech.orderservice.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/orders")
public class OrderController {
    @Autowired
    private OrderService service;

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @RequestBody CreateOrderRequest request,
            @RequestHeader("Idempotency-Key") String key) {

        OrderResponse response = service.createOrder(request, key);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{orderId}")
    public OrderResponse getOrder(@PathVariable UUID orderId) {
        return service.getOrder(orderId);
    }
}
