package com.devsu.hackerearth.backend.client;

import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.devsu.hackerearth.backend.client.controller.ClientController;
import com.devsu.hackerearth.backend.client.model.Client;
import com.devsu.hackerearth.backend.client.model.OutboxEvent;
import com.devsu.hackerearth.backend.client.model.dto.ClientDto;
import com.devsu.hackerearth.backend.client.repository.ClientRepository;
import com.devsu.hackerearth.backend.client.repository.OutboxEventRepository;
import com.devsu.hackerearth.backend.client.service.ClientService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class sampleTest {

	private ClientService clientService = mock(ClientService.class);
	private ClientController clientController = new ClientController(clientService);

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private ClientRepository clientRepository;

	@Autowired
	private OutboxEventRepository outboxEventRepository;

    @Test
    void createClientTest() {
        // Arrange
        ClientDto newClient = new ClientDto(1L, "Dni", "Name", "Password", "Gender", 1, "Address", "9999999999", true);
        ClientDto createdClient = new ClientDto(1L, "Dni", "Name", "Password", "Gender", 1, "Address", "9999999999", true);
        when(clientService.create(newClient)).thenReturn(createdClient);

        // Act
        ResponseEntity<ClientDto> response = clientController.create(newClient);

        // Assert
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(createdClient, response.getBody());
    }

	// F5: unit test of the Client domain entity (no Spring involved).
	@Test
	void clientEntityHashesPasswordAndManagesStatus() {
		PasswordEncoder encoder = new BCryptPasswordEncoder(4);
		Client client = Client.builder()
				.name("Jose Lema")
				.dni("1712345678")
				.gender("M")
				.age(35)
				.address("Otavalo sn y principal")
				.phone("098254785")
				.build();

		client.changePassword("Secreta1234", encoder);

		assertTrue(client.isActive(), "un cliente nuevo está activo por defecto");
		assertNotEquals("Secreta1234", client.getPassword(), "la contraseña no se guarda en claro");
		assertTrue(client.getPassword().startsWith("$2"), "la contraseña se guarda como hash BCrypt");
		assertTrue(client.passwordMatches("Secreta1234", encoder));
		assertFalse(client.passwordMatches("otra-clave", encoder));

		client.deactivate();
		assertFalse(client.isActive());
		client.changeStatus(true);
		assertTrue(client.isActive());

		assertThrows(IllegalArgumentException.class, () -> client.changePassword("  ", encoder));
	}

	// F6: integration test through HTTP, JPA (H2) and the outbox.
	@Test
	void createClientIntegrationTest() throws Exception {
		String body = "{\"dni\":\"0102030405\",\"name\":\"Marianela Montalvo\",\"password\":\"Secreta1234\","
				+ "\"gender\":\"F\",\"age\":30,\"address\":\"Amazonas y NNUU\",\"phone\":\"097548965\"}";

		MvcResult result = mockMvc.perform(post("/api/clients").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", matchesPattern("/api/clients/\\d+")))
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.name").value("Marianela Montalvo"))
				.andExpect(jsonPath("$.isActive").value(true))
				.andExpect(jsonPath("$.password").doesNotExist())
				.andReturn();

		JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
		long id = json.get("id").asLong();

		Client stored = clientRepository.findById(id).orElseThrow();
		assertTrue(new BCryptPasswordEncoder().matches("Secreta1234", stored.getPassword()));

		List<OutboxEvent> events = outboxEventRepository.findByAggregateIdOrderByIdAsc(id);
		assertEquals(1, events.size());
		assertEquals("CREATED", events.get(0).getEventType());
		assertFalse(events.get(0).getPayload().contains("Secreta1234"));

		mockMvc.perform(post("/api/clients").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.path").value("/api/clients"));

		mockMvc.perform(post("/api/clients").contentType(MediaType.APPLICATION_JSON)
				.content("{\"dni\":\"\",\"name\":\"X\",\"gender\":\"F\",\"age\":30,\"address\":\"A\",\"phone\":\"abc\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[?(@.field == 'password')]").exists())
				.andExpect(jsonPath("$.errors[?(@.field == 'phone')]").exists());

		mockMvc.perform(get("/api/clients/{id}", 999_999))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Cliente con id 999999 no encontrado"))
				.andExpect(jsonPath("$.trace").doesNotExist());
	}
}
