package com.devsu.hackerearth.backend.client.model;

import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Index;
import javax.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Transactional outbox: the event is stored in the same transaction as the
 * client change and published to the broker afterwards by the relay.
 */
@Entity
@Table(name = "outbox_event", indexes = @Index(name = "idx_outbox_unpublished", columnList = "published_at, id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OutboxEvent extends Base {

	private static final int MAX_ERROR_LENGTH = 500;

	@Column(name = "event_id", nullable = false, unique = true, length = 36)
	private String eventId;

	@Column(name = "aggregate_id", nullable = false)
	private Long aggregateId;

	@Column(name = "event_type", nullable = false, length = 50)
	private String eventType;

	@Column(name = "routing_key", nullable = false, length = 100)
	private String routingKey;

	@Column(nullable = false, length = 4000)
	private String payload;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "published_at")
	private LocalDateTime publishedAt;

	@Column(nullable = false)
	private int attempts;

	@Column(name = "last_error", length = MAX_ERROR_LENGTH)
	private String lastError;

	public static OutboxEvent pending(String eventId, Long aggregateId, String eventType, String routingKey,
			String payload, LocalDateTime createdAt) {
		OutboxEvent event = new OutboxEvent();
		event.eventId = eventId;
		event.aggregateId = aggregateId;
		event.eventType = eventType;
		event.routingKey = routingKey;
		event.payload = payload;
		event.createdAt = createdAt;
		return event;
	}

	public void markPublished(LocalDateTime when) {
		this.publishedAt = when;
		this.attempts++;
		this.lastError = null;
	}

	public void markFailed(String error) {
		this.attempts++;
		this.lastError = error == null ? null : error.substring(0, Math.min(error.length(), MAX_ERROR_LENGTH));
	}
}
