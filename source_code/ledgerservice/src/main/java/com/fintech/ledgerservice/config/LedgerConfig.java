package com.fintech.ledgerservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.UUID;

@Configuration
@ConfigurationProperties(prefix = "ledger")
public class LedgerConfig {
    private UUID systemAccountId;

    public UUID getSystemAccountId() {
        return systemAccountId;
    }

    public void setSystemAccountId(UUID systemAccountId) {
        this.systemAccountId = systemAccountId;
    }
}
