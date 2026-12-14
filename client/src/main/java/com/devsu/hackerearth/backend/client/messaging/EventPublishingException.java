package com.devsu.hackerearth.backend.client.messaging;

public class EventPublishingException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public EventPublishingException(String message) {
		super(message);
	}

	public EventPublishingException(String message, Throwable cause) {
		super(message, cause);
	}
}
