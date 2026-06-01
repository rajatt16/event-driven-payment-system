package com.fintech.orderservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.orderservice.dto.CreateOrderRequest;
import com.fintech.orderservice.dto.OrderResponse;
import com.fintech.orderservice.entity.Order;
import com.fintech.orderservice.kafka.OrderCreatedEvent;
import com.fintech.orderservice.outbox.OutboxEvent;
import com.fintech.orderservice.outbox.OutboxRepository;
import com.fintech.orderservice.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class OrderService {
    private final OrderRepository repository;

    private final ObjectMapper objectMapper;

    private final OutboxRepository outboxRepo;

    public OrderService(OrderRepository repository, ObjectMapper objectMapper, OutboxRepository outboxRepo) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.outboxRepo = outboxRepo;
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request, String idempotencyKey)  {

        // 1. Check idempotency
        Optional<Order> existing = repository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            Order order = existing.get();
            return new OrderResponse(order.getOrderId(), order.getStatus());
        }

        // 2. Create order
        Order order = new Order();
        order.setUserId(request.getUserId());
        order.setAmount(request.getAmount());
        order.setCurrency(request.getCurrency());
        order.setIdempotencyKey(idempotencyKey);
        order.setStatus("CREATED");

        repository.save(order);

        // Create event
        OrderCreatedEvent event = new OrderCreatedEvent(
                order.getOrderId(),
                order.getUserId(),
                order.getAmount()
        );

        // Save to outbox
        OutboxEvent outbox = new OutboxEvent();
        outbox.setAggregateType("ORDER");
        outbox.setAggregateId(order.getOrderId().toString());
        outbox.setEventType("ORDER_CREATED");
        try {
            outbox.setPayload(objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize event", e);
        }

        outboxRepo.save(outbox);
        return new OrderResponse(order.getOrderId(), order.getStatus());
    }

    public OrderResponse getOrder(UUID orderId) {
        Order order = repository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        return new OrderResponse(order.getOrderId(), order.getStatus());
    }
}
