package com.devsu.hackerearth.backend.client.messaging;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.devsu.hackerearth.backend.client.model.OutboxEvent;
import com.devsu.hackerearth.backend.client.model.event.ClientEvent;
import com.devsu.hackerearth.backend.client.repository.OutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Observer of {@link ClientEvent}: stores the event in the outbox table. MANDATORY
 * propagation guarantees it is written atomically with the client change.
 */
@Component
public class ClientEventOutboxWriter {

	private final OutboxEventRepository outboxEventRepository;
	private final ObjectMapper objectMapper;
	private final Clock clock;

	public ClientEventOutboxWriter(OutboxEventRepository outboxEventRepository, ObjectMapper objectMapper,
			Clock clock) {
		this.outboxEventRepository = outboxEventRepository;
		this.objectMapper = objectMapper;
		this.clock = clock;
	}

	@EventListener
	@Transactional(propagation = Propagation.MANDATORY)
	public void onClientEvent(ClientEvent event) {
		outboxEventRepository.save(OutboxEvent.pending(
				event.getEventId(),
				event.getClientId(),
				event.getEventType().name(),
				event.getEventType().getRoutingKey(),
				serialize(event),
				LocalDateTime.now(clock)));
	}

	private String serialize(ClientEvent event) {
		try {
			return objectMapper.writeValueAsString(event);
		} catch (JsonProcessingException e) {
			throw new IllegalStateException("No se pudo serializar el evento " + event.getEventId(), e);
		}
	}
}
