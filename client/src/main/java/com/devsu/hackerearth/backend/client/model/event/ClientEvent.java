package com.devsu.hackerearth.backend.client.model.event;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.devsu.hackerearth.backend.client.model.Client;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Integration event published to the broker. Only carries the minimum data
 * other services need (no DNI, password or contact data).
 * {@code version} grows monotonically per client so consumers can discard
 * duplicated or out-of-order deliveries.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientEvent {

	private String eventId;
	private ClientEventType eventType;
	private long version;
	private OffsetDateTime occurredAt;
	private Long clientId;
	private String name;
	private boolean active;

	public static ClientEvent of(ClientEventType type, Client client, long version, OffsetDateTime occurredAt) {
		return ClientEvent.builder()
				.eventId(UUID.randomUUID().toString())
				.eventType(type)
				.version(version)
				.occurredAt(occurredAt)
				.clientId(client.getId())
				.name(client.getName())
				.active(type != ClientEventType.DELETED && client.isActive())
				.build();
	}
}
