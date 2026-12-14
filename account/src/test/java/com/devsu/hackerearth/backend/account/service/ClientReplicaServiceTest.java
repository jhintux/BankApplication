package com.devsu.hackerearth.backend.account.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.devsu.hackerearth.backend.account.exception.ClientNotAvailableException;
import com.devsu.hackerearth.backend.account.messaging.ClientEventListener;
import com.devsu.hackerearth.backend.account.messaging.ClientEventMessage;
import com.devsu.hackerearth.backend.account.messaging.ClientEventMessage.Type;
import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.AccountType;
import com.devsu.hackerearth.backend.account.model.ClientReplica;
import com.devsu.hackerearth.backend.account.repository.AccountRepository;
import com.devsu.hackerearth.backend.account.repository.ClientReplicaRepository;

@SpringBootTest
@ActiveProfiles("test")
class ClientReplicaServiceTest {

	@Autowired
	private ClientReplicaService service;

	@Autowired
	private ClientEventListener listener;

	@Autowired
	private ClientReplicaRepository replicaRepository;

	@Autowired
	private AccountRepository accountRepository;

	@Test
	void duplicatedAndOutOfOrderEventsAreIgnored() {
		long id = 9001L;
		service.apply(event(id, Type.CREATED, 0, "Ana", true));
		service.apply(event(id, Type.UPDATED, 2, "Ana María", false));
		service.apply(event(id, Type.UPDATED, 1, "Ana (desfasado)", true));
		service.apply(event(id, Type.UPDATED, 2, "Ana María", false));

		ClientReplica replica = replicaRepository.findById(id).orElseThrow();
		assertEquals("Ana María", replica.getName());
		assertFalse(replica.isActive());
		assertEquals(2, replica.getLastVersion());
	}

	@Test
	void deleteDeactivatesAccountsAndOlderEventsCannotResurrectTheClient() {
		long id = 9002L;
		service.apply(event(id, Type.CREATED, 0, "Pedro", true));
		Account account = accountRepository.save(Account.builder().number("900200").type(AccountType.CHECKING)
				.initialAmount(BigDecimal.TEN).balance(BigDecimal.TEN).clientId(id).build());

		service.apply(event(id, Type.DELETED, 1, "Pedro", false));
		service.apply(event(id, Type.UPDATED, 0, "Pedro", true));

		ClientReplica replica = replicaRepository.findById(id).orElseThrow();
		assertTrue(replica.isDeleted());
		assertFalse(replica.isAvailable());
		assertFalse(accountRepository.findById(account.getId()).orElseThrow().isActive());
		assertThrows(ClientNotAvailableException.class, () -> service.getAvailable(id));
	}

	@Test
	void malformedEventIsRejectedWithoutRequeue() {
		assertThrows(AmqpRejectAndDontRequeueException.class, () -> listener.onClientEvent(new ClientEventMessage()));
	}

	private ClientEventMessage event(long clientId, Type type, long version, String name, boolean active) {
		return ClientEventMessage.builder().eventId(UUID.randomUUID().toString()).eventType(type).version(version)
				.clientId(clientId).name(name).active(active).build();
	}
}
