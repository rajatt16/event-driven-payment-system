package com.fintech.paymentservice.outbox;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payment_outbox_events")
@Getter
@Setter
@NoArgsConstructor
public class OutboxEvent {
    @Id
    private UUID id;

    private String aggregateType;   // PAYMENT

    private String aggregateId;     // paymentId

    private String eventType;       // PAYMENT_SUCCESS / PAYMENT_FAILED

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
