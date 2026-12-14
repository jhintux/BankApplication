package com.devsu.hackerearth.backend.client.service;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.devsu.hackerearth.backend.client.exception.DuplicateResourceException;
import com.devsu.hackerearth.backend.client.exception.ResourceNotFoundException;
import com.devsu.hackerearth.backend.client.mapper.ClientMapper;
import com.devsu.hackerearth.backend.client.model.Client;
import com.devsu.hackerearth.backend.client.model.dto.ClientDto;
import com.devsu.hackerearth.backend.client.model.dto.PartialClientDto;
import com.devsu.hackerearth.backend.client.model.event.ClientEvent;
import com.devsu.hackerearth.backend.client.model.event.ClientEventType;
import com.devsu.hackerearth.backend.client.repository.ClientRepository;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@Transactional(readOnly = true)
public class ClientServiceImpl implements ClientService {

	private static final String RESOURCE = "Cliente";

	private final ClientRepository clientRepository;
	private final ClientMapper clientMapper;
	private final PasswordEncoder passwordEncoder;
	private final ApplicationEventPublisher eventPublisher;
	private final Clock clock;

	public ClientServiceImpl(ClientRepository clientRepository, ClientMapper clientMapper,
			PasswordEncoder passwordEncoder, ApplicationEventPublisher eventPublisher, Clock clock) {
		this.clientRepository = clientRepository;
		this.clientMapper = clientMapper;
		this.passwordEncoder = passwordEncoder;
		this.eventPublisher = eventPublisher;
		this.clock = clock;
	}

	@Override
	public List<ClientDto> getAll() {
		return clientRepository.findAll().stream()
				.map(clientMapper::toDto)
				.collect(Collectors.toList());
	}

	@Override
	public ClientDto getById(Long id) {
		return clientMapper.toDto(findClient(id));
	}

	@Override
	@Transactional
	public ClientDto create(ClientDto clientDto) {
		if (clientRepository.existsByDni(clientDto.getDni().trim())) {
			throw new DuplicateResourceException("Ya existe un cliente con el DNI indicado");
		}
		Client client = clientMapper.toNewEntity(clientDto);
		client.changePassword(clientDto.getPassword(), passwordEncoder);
		// Flush so the id and version exist before the event is built; a concurrent
		// duplicate DNI surfaces here as DataIntegrityViolationException (409).
		Client saved = clientRepository.saveAndFlush(client);
		publish(ClientEventType.CREATED, saved, saved.getVersion());
		log.info("Cliente creado id={}", saved.getId());
		return clientMapper.toDto(saved);
	}

	@Override
	@Transactional
	public ClientDto update(ClientDto clientDto) {
		Client client = findClient(clientDto.getId());
		if (clientRepository.existsByDniAndIdNot(clientDto.getDni().trim(), client.getId())) {
			throw new DuplicateResourceException("Ya existe otro cliente con el DNI indicado");
		}
		clientMapper.updateEntity(client, clientDto);
		if (StringUtils.hasText(clientDto.getPassword())) {
			client.changePassword(clientDto.getPassword(), passwordEncoder);
		}
		Client saved = clientRepository.saveAndFlush(client);
		publish(ClientEventType.UPDATED, saved, saved.getVersion());
		log.info("Cliente actualizado id={}", saved.getId());
		return clientMapper.toDto(saved);
	}

	@Override
	@Transactional
	public ClientDto partialUpdate(Long id, PartialClientDto partialClientDto) {
		Client client = findClient(id);
		client.changeStatus(partialClientDto.getIsActive());
		Client saved = clientRepository.saveAndFlush(client);
		publish(ClientEventType.UPDATED, saved, saved.getVersion());
		log.info("Estado del cliente id={} actualizado a activo={}", saved.getId(), saved.isActive());
		return clientMapper.toDto(saved);
	}

	@Override
	@Transactional
	public void deleteById(Long id) {
		Client client = findClient(id);
		clientRepository.delete(client);
		clientRepository.flush();
		// A delete does not bump @Version, so the tombstone takes the next one.
		publish(ClientEventType.DELETED, client, client.getVersion() + 1);
		log.info("Cliente eliminado id={}", id);
	}

	private Client findClient(Long id) {
		return clientRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
	}

	private void publish(ClientEventType type, Client client, long version) {
		eventPublisher.publishEvent(ClientEvent.of(type, client, version, OffsetDateTime.now(clock)));
	}
}
