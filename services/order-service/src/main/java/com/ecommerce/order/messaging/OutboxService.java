package com.ecommerce.order.messaging;

import com.ecommerce.order.domain.OutboxEvent;
import com.ecommerce.order.repository.OutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OutboxService {

    private final OutboxRepository outbox;
    private final ObjectMapper objectMapper;

    /** MANDATORY: an event may only be recorded as part of a business transaction, never on its own. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(String topic, String key, Object event) {
        try {
            outbox.save(OutboxEvent.create(topic, key, event.getClass().getName(), objectMapper.writeValueAsString(event)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot serialize event " + event.getClass().getSimpleName(), e);
        }
    }
}
