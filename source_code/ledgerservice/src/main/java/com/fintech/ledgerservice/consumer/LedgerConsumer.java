package com.fintech.ledgerservice.consumer;

import com.fintech.ledgerservice.dto.PaymentSuccessEvent;
import com.fintech.ledgerservice.service.LedgerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class LedgerConsumer {
    @Autowired
    private LedgerService service;

    @KafkaListener(topics = "payment.success", groupId = "ledger-group")
    public void consume(PaymentSuccessEvent event) {
        service.processLedger(event);
    }
}
