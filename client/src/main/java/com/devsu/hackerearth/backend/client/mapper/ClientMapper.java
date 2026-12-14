package com.devsu.hackerearth.backend.client.mapper;

import org.springframework.stereotype.Component;

import com.devsu.hackerearth.backend.client.model.Client;
import com.devsu.hackerearth.backend.client.model.dto.ClientDto;

@Component
public class ClientMapper {

	/** The password is never copied to the response DTO. */
	public ClientDto toDto(Client client) {
		return new ClientDto(
				client.getId(),
				client.getDni(),
				client.getName(),
				null,
				client.getGender(),
				client.getAge(),
				client.getAddress(),
				client.getPhone(),
				client.isActive());
	}

	/** Builds a new client without password; the service hashes it. */
	public Client toNewEntity(ClientDto dto) {
		return Client.builder()
				.dni(dto.getDni().trim())
				.name(dto.getName().trim())
				.gender(dto.getGender().trim())
				.age(dto.getAge())
				.address(dto.getAddress().trim())
				.phone(dto.getPhone().trim())
				.isActive(dto.getIsActive() == null || dto.getIsActive())
				.build();
	}

	public void updateEntity(Client client, ClientDto dto) {
		client.setDni(dto.getDni().trim());
		client.setName(dto.getName().trim());
		client.setGender(dto.getGender().trim());
		client.setAge(dto.getAge());
		client.setAddress(dto.getAddress().trim());
		client.setPhone(dto.getPhone().trim());
		if (dto.getIsActive() != null) {
			client.changeStatus(dto.getIsActive());
		}
	}
}
