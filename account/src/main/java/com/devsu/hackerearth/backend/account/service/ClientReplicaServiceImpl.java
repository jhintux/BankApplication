package com.devsu.hackerearth.backend.account.service;

import java.time.Clock;
import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsu.hackerearth.backend.account.exception.ClientNotAvailableException;
import com.devsu.hackerearth.backend.account.exception.ResourceNotFoundException;
import com.devsu.hackerearth.backend.account.messaging.ClientEventMessage;
import com.devsu.hackerearth.backend.account.model.ClientReplica;
import com.devsu.hackerearth.backend.account.repository.AccountRepository;
import com.devsu.hackerearth.backend.account.repository.ClientReplicaRepository;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@Transactional(readOnly = true)
public class ClientReplicaServiceImpl implements ClientReplicaService {

	private final ClientReplicaRepository clientReplicaRepository;
	private final AccountRepository accountRepository;
	private final Clock clock;

	public ClientReplicaServiceImpl(ClientReplicaRepository clientReplicaRepository,
			AccountRepository accountRepository, Clock clock) {
		this.clientReplicaRepository = clientReplicaRepository;
		this.accountRepository = accountRepository;
		this.clock = clock;
	}

	@Override
	@Transactional
	public void apply(ClientEventMessage event) {
		// Row lock so two consumers cannot interleave updates of the same client; a
		// concurrent first insert fails on the PK and is retried by the listener.
		ClientReplica replica = clientReplicaRepository.findForUpdate(event.getClientId())
				.orElseGet(() -> ClientReplica.newReplica(event.getClientId()));

		if (replica.isStale(event.getVersion())) {
			log.info("Evento {} ignorado: versión {} ya aplicada para el cliente {} (última {})",
					event.getEventId(), event.getVersion(), event.getClientId(), replica.getLastVersion());
			return;
		}

		LocalDateTime now = LocalDateTime.now(clock);
		switch (event.getEventType()) {
		case CREATED:
		case UPDATED:
			replica.apply(event.getName(), event.isActive(), event.getVersion(), now);
			break;
		case DELETED:
			replica.markDeleted(event.getName(), event.getVersion(), now);
			int deactivated = accountRepository.deactivateByClientId(event.getClientId());
			log.info("Cliente {} eliminado: {} cuentas desactivadas", event.getClientId(), deactivated);
			break;
		default:
			throw new IllegalArgumentException("Tipo de evento no soportado: " + event.getEventType());
		}
		clientReplicaRepository.save(replica);
		log.info("Evento {} {} aplicado al cliente {} (versión {})", event.getEventType(), event.getEventId(),
				event.getClientId(), event.getVersion());
	}

	@Override
	public ClientReplica getById(Long clientId) {
		return clientReplicaRepository.findById(clientId)
				.orElseThrow(() -> new ResourceNotFoundException("Cliente", clientId));
	}

	@Override
	public ClientReplica getAvailable(Long clientId) {
		return clientReplicaRepository.findById(clientId)
				.filter(ClientReplica::isAvailable)
				.orElseThrow(() -> new ClientNotAvailableException(clientId));
	}
}
