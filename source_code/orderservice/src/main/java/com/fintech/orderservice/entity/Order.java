package com.fintech.orderservice.entity;


import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
@Setter
public class Order {
    @Id
    private UUID orderId;

    private UUID userId;

    private BigDecimal amount;

    private String currency;

    private String status;

    @Column(unique = true, nullable = false)
    private String idempotencyKey;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @PrePersist
    public void prePersist() {
        this.orderId = UUID.randomUUID();
        this.status = "CREATED";
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }
}
