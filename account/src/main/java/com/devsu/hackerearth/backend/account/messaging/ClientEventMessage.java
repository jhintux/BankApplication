package com.devsu.hackerearth.backend.account.messaging;

import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Contract of the events published by client-service (logical type id "ClientEvent"). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ClientEventMessage {

	public enum Type {
		CREATED, UPDATED, DELETED
	}

	private String eventId;
	private Type eventType;
	private long version;
	private OffsetDateTime occurredAt;
	private Long clientId;
	private String name;
	private boolean active;
}
