package com.devsu.hackerearth.backend.client.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.devsu.hackerearth.backend.client.exception.DuplicateResourceException;
import com.devsu.hackerearth.backend.client.exception.ResourceNotFoundException;
import com.devsu.hackerearth.backend.client.mapper.ClientMapper;
import com.devsu.hackerearth.backend.client.model.Client;
import com.devsu.hackerearth.backend.client.model.dto.ClientDto;
import com.devsu.hackerearth.backend.client.model.dto.PartialClientDto;
import com.devsu.hackerearth.backend.client.model.event.ClientEvent;
import com.devsu.hackerearth.backend.client.model.event.ClientEventType;
import com.devsu.hackerearth.backend.client.repository.ClientRepository;

class ClientServiceImplTest {

	private final ClientRepository clientRepository = mock(ClientRepository.class);
	private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
	private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
	private ClientServiceImpl service;

	@BeforeEach
	void setUp() {
		Clock clock = Clock.fixed(Instant.parse("2026-12-11T15:00:00Z"), ZoneOffset.UTC);
		service = new ClientServiceImpl(clientRepository, new ClientMapper(), passwordEncoder, eventPublisher, clock);
	}

	@Test
	void createHashesPasswordPublishesEventAndNeverReturnsPassword() {
		when(clientRepository.existsByDni("1712345678")).thenReturn(false);
		when(clientRepository.saveAndFlush(any(Client.class))).thenAnswer(inv -> {
			Client c = inv.getArgument(0);
			c.setId(7L);
			return Client.builder().id(7L).name(c.getName()).dni(c.getDni()).gender(c.getGender()).age(c.getAge())
					.address(c.getAddress()).phone(c.getPhone()).password(c.getPassword()).version(0L).build();
		});

		ClientDto result = service.create(dto("1712345678"));

		ArgumentCaptor<Client> saved = ArgumentCaptor.forClass(Client.class);
		verify(clientRepository).saveAndFlush(saved.capture());
		assertTrue(passwordEncoder.matches("Secreta1234", saved.getValue().getPassword()));
		assertNull(result.getPassword());
		assertEquals(7L, result.getId());

		ArgumentCaptor<ClientEvent> event = ArgumentCaptor.forClass(ClientEvent.class);
		verify(eventPublisher).publishEvent(event.capture());
		assertEquals(ClientEventType.CREATED, event.getValue().getEventType());
		assertEquals(7L, event.getValue().getClientId());
		assertTrue(event.getValue().isActive());
	}

	@Test
	void createRejectsDuplicateDni() {
		when(clientRepository.existsByDni("1712345678")).thenReturn(true);

		assertThrows(DuplicateResourceException.class, () -> service.create(dto("1712345678")));
		verify(clientRepository, never()).saveAndFlush(any());
		verify(eventPublisher, never()).publishEvent(any());
	}

	@Test
	void partialUpdateDeactivatesAndPublishesUpdatedEvent() {
		Client client = Client.builder().id(3L).name("Juan Osorio").dni("1").gender("M").age(40)
				.address("A").phone("0988745874").password("hash").version(1L).build();
		when(clientRepository.findById(3L)).thenReturn(Optional.of(client));
		when(clientRepository.saveAndFlush(client)).thenReturn(client);

		ClientDto result = service.partialUpdate(3L, new PartialClientDto(false));

		assertFalse(result.getIsActive());
		ArgumentCaptor<ClientEvent> event = ArgumentCaptor.forClass(ClientEvent.class);
		verify(eventPublisher).publishEvent(event.capture());
		assertEquals(ClientEventType.UPDATED, event.getValue().getEventType());
		assertFalse(event.getValue().isActive());
	}

	@Test
	void deletePublishesTombstoneWithNextVersion() {
		Client client = Client.builder().id(4L).name("Ana").dni("2").gender("F").age(28)
				.address("A").phone("0988745874").password("hash").version(2L).build();
		when(clientRepository.findById(4L)).thenReturn(Optional.of(client));

		service.deleteById(4L);

		verify(clientRepository).delete(client);
		ArgumentCaptor<ClientEvent> event = ArgumentCaptor.forClass(ClientEvent.class);
		verify(eventPublisher).publishEvent(event.capture());
		assertEquals(ClientEventType.DELETED, event.getValue().getEventType());
		assertEquals(3L, event.getValue().getVersion());
		assertFalse(event.getValue().isActive());
	}

	@Test
	void getByIdThrowsWhenMissing() {
		when(clientRepository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> service.getById(99L));
	}

	private ClientDto dto(String dni) {
		return new ClientDto(null, dni, "Jose Lema", "Secreta1234", "M", 35, "Otavalo", "098254785", null);
	}
}
