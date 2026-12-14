package com.devsu.hackerearth.backend.account.service;

import com.devsu.hackerearth.backend.account.messaging.ClientEventMessage;
import com.devsu.hackerearth.backend.account.model.ClientReplica;

public interface ClientReplicaService {

	/** Applies an event idempotently: duplicated or older versions are ignored. */
	void apply(ClientEventMessage event);

	/** @throws com.devsu.hackerearth.backend.account.exception.ResourceNotFoundException if never replicated */
	ClientReplica getById(Long clientId);

	/** @throws com.devsu.hackerearth.backend.account.exception.ClientNotAvailableException if unknown, inactive or deleted */
	ClientReplica getAvailable(Long clientId);
}
