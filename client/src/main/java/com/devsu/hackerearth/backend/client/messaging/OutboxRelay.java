package com.devsu.hackerearth.backend.client.messaging;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.devsu.hackerearth.backend.client.config.MessagingProperties;
import com.devsu.hackerearth.backend.client.model.OutboxEvent;
import com.devsu.hackerearth.backend.client.repository.OutboxEventRepository;

import lombok.extern.slf4j.Slf4j;

/**
 * Publishes pending outbox events in insertion order. Stops at the first
 * failure so events of the same client are never delivered out of order by
 * this relay; the batch is retried on the next tick (at-least-once delivery).
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.messaging.relay", name = "enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelay {

	private final OutboxEventRepository outboxEventRepository;
	private final OutboxEventPublisher publisher;
	private final MessagingProperties properties;
	private final Clock clock;

	public OutboxRelay(OutboxEventRepository outboxEventRepository, OutboxEventPublisher publisher,
			MessagingProperties properties, Clock clock) {
		this.outboxEventRepository = outboxEventRepository;
		this.publisher = publisher;
		this.properties = properties;
		this.clock = clock;
	}

	@Scheduled(fixedDelayString = "${app.messaging.relay.interval-ms:1000}")
	public void publishPending() {
		List<OutboxEvent> pending = outboxEventRepository
				.findByPublishedAtIsNullOrderByIdAsc(PageRequest.of(0, properties.getRelay().getBatchSize()));
		for (OutboxEvent event : pending) {
			try {
				publisher.publish(event);
				event.markPublished(LocalDateTime.now(clock));
				outboxEventRepository.save(event);
				log.debug("Evento {} {} publicado", event.getEventType(), event.getEventId());
			} catch (RuntimeException ex) {
				event.markFailed(ex.getMessage());
				outboxEventRepository.save(event);
				log.warn("No se pudo publicar el evento {} (intento {}): {}", event.getEventId(), event.getAttempts(),
						ex.getMessage());
				return;
			}
		}
	}
}
