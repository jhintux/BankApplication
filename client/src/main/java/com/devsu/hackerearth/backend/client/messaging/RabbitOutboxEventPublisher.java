package com.devsu.hackerearth.backend.client.messaging;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.devsu.hackerearth.backend.client.config.MessagingProperties;
import com.devsu.hackerearth.backend.client.model.OutboxEvent;

@Component
public class RabbitOutboxEventPublisher implements OutboxEventPublisher {

	/** Logical type id shared with consumers; decouples them from this service's class names. */
	static final String TYPE_ID = "ClientEvent";

	private final RabbitTemplate rabbitTemplate;
	private final MessagingProperties properties;

	public RabbitOutboxEventPublisher(RabbitTemplate rabbitTemplate, MessagingProperties properties) {
		this.rabbitTemplate = rabbitTemplate;
		this.properties = properties;
	}

	@Override
	public void publish(OutboxEvent event) {
		Message message = MessageBuilder.withBody(event.getPayload().getBytes(StandardCharsets.UTF_8))
				.setContentType(MessageProperties.CONTENT_TYPE_JSON)
				.setContentEncoding(StandardCharsets.UTF_8.name())
				.setMessageId(event.getEventId())
				.setType(event.getEventType())
				.setHeader("__TypeId__", TYPE_ID)
				.setTimestamp(Timestamp.valueOf(event.getCreatedAt()))
				.setDeliveryMode(MessageDeliveryMode.PERSISTENT)
				.build();

		CorrelationData correlation = new CorrelationData(event.getEventId());
		rabbitTemplate.send(properties.getExchange(), event.getRoutingKey(), message, correlation);

		CorrelationData.Confirm confirm = awaitConfirm(correlation);
		if (!confirm.isAck()) {
			throw new EventPublishingException("El broker rechazó el evento: " + confirm.getReason());
		}
		// Returned messages are set on the correlation before the confirm completes.
		if (correlation.getReturned() != null) {
			throw new EventPublishingException("Evento no enrutable (" + correlation.getReturned().getReplyText()
					+ "); se reintentará cuando exista una cola enlazada");
		}
	}

	private CorrelationData.Confirm awaitConfirm(CorrelationData correlation) {
		try {
			return correlation.getFuture().get(properties.getRelay().getConfirmTimeoutMs(), TimeUnit.MILLISECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new EventPublishingException("Publicación interrumpida", e);
		} catch (ExecutionException | TimeoutException e) {
			throw new EventPublishingException("Sin confirmación del broker", e);
		}
	}
}
