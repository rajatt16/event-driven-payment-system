package com.fintech.orderservice.outbox;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "order_outbox_events")
@Getter
@Setter
public class OutboxEvent {
    @Id
    private UUID id;

    private String aggregateType;   // ORDER, PAYMENT

    private String aggregateId;     // orderId

    private String eventType;       // ORDER_CREATED

    @Column(columnDefinition = "TEXT")
    private String payload;

    private String status; // NEW, SENT

    private LocalDateTime createdAt;
    @PrePersist
    public void prePersist() {
        this.id = UUID.randomUUID();
        this.status = "NEW";
        this.createdAt = LocalDateTime.now();
    }
}
