package com.devsu.hackerearth.backend.client.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import com.devsu.hackerearth.backend.client.config.MessagingProperties;
import com.devsu.hackerearth.backend.client.model.OutboxEvent;
import com.devsu.hackerearth.backend.client.repository.OutboxEventRepository;

class OutboxRelayTest {

	private final OutboxEventRepository repository = mock(OutboxEventRepository.class);
	private final OutboxEventPublisher publisher = mock(OutboxEventPublisher.class);
	private final OutboxRelay relay = new OutboxRelay(repository, publisher, new MessagingProperties(),
			Clock.systemUTC());

	@Test
	void stopsAtFirstFailureToPreserveOrder() {
		OutboxEvent first = event("e1");
		OutboxEvent second = event("e2");
		OutboxEvent third = event("e3");
		when(repository.findByPublishedAtIsNullOrderByIdAsc(any(Pageable.class)))
				.thenReturn(List.of(first, second, third));
		doThrow(new EventPublishingException("broker caído")).when(publisher).publish(second);

		relay.publishPending();

		assertNotNull(first.getPublishedAt());
		assertNull(second.getPublishedAt());
		assertEquals(1, second.getAttempts());
		assertEquals("broker caído", second.getLastError());
		verify(publisher, never()).publish(third);
	}

	private OutboxEvent event(String id) {
		return OutboxEvent.pending(id, 1L, "UPDATED", "client.updated", "{}", LocalDateTime.now());
	}
}
