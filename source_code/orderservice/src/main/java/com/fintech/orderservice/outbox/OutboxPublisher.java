package com.fintech.orderservice.outbox;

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
    public void publishEvents() {

        List<OutboxEvent> events = repository.findByStatus("NEW");

        for (OutboxEvent event : events) {
            try {
                kafkaTemplate.send("order.created", event.getPayload());

                event.setStatus("SENT");
                repository.save(event);

            } catch (Exception e) {
                // leave as NEW → retry next cycle
            }
        }
    }
}
