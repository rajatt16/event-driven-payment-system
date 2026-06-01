package com.fintech.paymentservice.outbox;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OutboxPublisher {
    @Autowired
    private OutboxRepository repository;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedRate = 5000)
    public void publish() {

        List<OutboxEvent> events = repository.findByStatus("NEW");

        for (OutboxEvent event : events) {
            try {
                String topic = mapTopic(event.getEventType());

                kafkaTemplate.send(topic, event.getPayload());

                event.setStatus("SENT");
                repository.save(event);

            } catch (Exception e) {
                // leave as NEW → retry later
            }
        }
    }

    private String mapTopic(String eventType) {
        switch (eventType) {
            case "PAYMENT_SUCCESS":
                return "payment.success";
            case "PAYMENT_FAILED":
                return "payment.failed";
            default:
                throw new RuntimeException("Unknown event type");
        }
    }
}
