package com.fintech.ledgerservice.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "accounts")
@Getter
@Setter
public class Account {
    @Id
    private UUID userId;

    private BigDecimal balance;

    private LocalDateTime updatedAt;
    private LocalDateTime createdAt;
}
