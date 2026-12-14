package com.devsu.hackerearth.backend.account.messaging;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.devsu.hackerearth.backend.account.service.ClientReplicaService;

import lombok.extern.slf4j.Slf4j;

/**
 * Transient failures are retried with backoff (spring.rabbitmq.listener.simple.retry);
 * malformed events go straight to the dead-letter queue.
 */
@Slf4j
@Component
public class ClientEventListener {

	private final ClientReplicaService clientReplicaService;

	public ClientEventListener(ClientReplicaService clientReplicaService) {
		this.clientReplicaService = clientReplicaService;
	}

	@RabbitListener(queues = "${app.messaging.client-events-queue}")
	public void onClientEvent(ClientEventMessage event) {
		if (event == null || event.getEventId() == null || event.getEventType() == null
				|| event.getClientId() == null || event.getVersion() < 0
				|| (event.getEventType() != ClientEventMessage.Type.DELETED && event.getName() == null)) {
			log.error("Evento de cliente inválido, se envía a la DLQ: {}", event);
			throw new AmqpRejectAndDontRequeueException("Evento de cliente inválido");
		}
		log.debug("Evento recibido {} {} cliente={}", event.getEventType(), event.getEventId(), event.getClientId());
		clientReplicaService.apply(event);
	}
}
