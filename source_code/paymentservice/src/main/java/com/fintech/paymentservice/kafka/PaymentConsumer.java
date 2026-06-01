package com.fintech.paymentservice.kafka;

import com.fintech.paymentservice.consumer.OrderCreatedEvent;
import com.fintech.paymentservice.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.retry.annotation.Retryable;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

@Component
public class PaymentConsumer {
    @Autowired
    private PaymentService service;

    @KafkaListener(
            topics = "order.created",
            groupId = "payment-group"
    )
    @Retryable(
            value = RuntimeException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 2000)
    )
    public void consume(OrderCreatedEvent event){
        service.processPayment(event);
    }
}
