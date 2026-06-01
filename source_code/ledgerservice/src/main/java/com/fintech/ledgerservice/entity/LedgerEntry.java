package com.fintech.ledgerservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "ledger_entries",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"reference_id", "type"}
        )
)
@Getter
@Setter
public class LedgerEntry {
    @Id
    private UUID entryId;

    private UUID userId;

    private UUID orderId;

    private BigDecimal amount;

    private String type; // DEBIT / CREDIT

    private String referenceType; // PAYMENT

    private String referenceId;

    private LocalDateTime createdAt;
    @PrePersist
    public void prePersist() {
        this.entryId = UUID.randomUUID();
        this.createdAt = LocalDateTime.now();
    }
}
