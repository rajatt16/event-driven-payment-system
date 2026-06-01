package com.fintech.paymentservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.paymentservice.consumer.OrderCreatedEvent;
import com.fintech.paymentservice.consumer.PaymentFailedEvent;
import com.fintech.paymentservice.consumer.PaymentSuccessEvent;
import com.fintech.paymentservice.entity.Payment;
import com.fintech.paymentservice.outbox.OutboxEvent;
import com.fintech.paymentservice.outbox.OutboxRepository;
import com.fintech.paymentservice.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class PaymentService {
    private final PaymentRepository repository;
    private final OutboxRepository outboxRepo;

    private final ObjectMapper objectMapper;
    private static final int MAX_RETRIES = 3; //need to fetch it from redis in near future

    public PaymentService(PaymentRepository repository, OutboxRepository outboxRepo, ObjectMapper objectMapper) {
        this.repository = repository;
        this.outboxRepo = outboxRepo;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void processPayment(OrderCreatedEvent event){
        Optional<Payment> existing = repository.findByOrderId(event.getOrderId());
        if (existing.isPresent()) {
            return;
        }
        Payment payment = new Payment(
                event.getUserId(),
                event.getOrderId(),
                event.getAmount()
        );

        repository.save(payment);

        boolean success = false;
        for (int i = 0; i <= MAX_RETRIES; i++) {
            success = callBankMock();
            if (success) break;
            payment.setRetryCount(i + 1);
        }

        OutboxEvent outbox = new OutboxEvent();
        outbox.setAggregateType("PAYMENT");
        outbox.setAggregateId(payment.getPaymentId().toString());
        payment.setStatus(success ? "SUCCESS":"FAILED");
        if (success){
            repository.save(payment);
            PaymentSuccessEvent paymentSuccessEvent = new PaymentSuccessEvent(
                    payment.getOrderId(),
                    payment.getPaymentId(),
                    payment.getUserId(),
                    payment.getAmount()
            );
            outbox.setEventType("PAYMENT_SUCCESS");
            try {
                outbox.setPayload(objectMapper.writeValueAsString(paymentSuccessEvent));
            } catch (JsonProcessingException e) {
                throw new RuntimeException("Failed to serialize event", e);
            }
        }
        else {
            payment.setFailureReason("MAX_RETRIES_EXCEEDED");
            repository.save(payment);
            PaymentFailedEvent failedEvent = new PaymentFailedEvent(
                    payment.getOrderId(),
                    payment.getFailureReason()
            );
            outbox.setEventType("PAYMENT_FAILED");
            try {
                outbox.setPayload(objectMapper.writeValueAsString(failedEvent));
            } catch (JsonProcessingException e) {
                throw new RuntimeException("Failed to serialize event", e);
            }
        }
        outboxRepo.save(outbox);
    }

    private boolean callBankMock() {
        return Math.random() > 0.3; // 70% success
    }
}
