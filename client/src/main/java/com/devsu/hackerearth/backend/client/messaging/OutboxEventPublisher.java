package com.devsu.hackerearth.backend.client.messaging;

import com.devsu.hackerearth.backend.client.model.OutboxEvent;

public interface OutboxEventPublisher {

	/**
	 * Publishes the event and returns only once the broker has accepted and routed it.
	 *
	 * @throws EventPublishingException if the broker did not confirm the message
	 */
	void publish(OutboxEvent event);
}
