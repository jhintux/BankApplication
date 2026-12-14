package com.devsu.hackerearth.backend.account;

import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.devsu.hackerearth.backend.account.controller.AccountController;
import com.devsu.hackerearth.backend.account.messaging.ClientEventListener;
import com.devsu.hackerearth.backend.account.messaging.ClientEventMessage;
import com.devsu.hackerearth.backend.account.model.dto.AccountDto;
import com.devsu.hackerearth.backend.account.service.AccountService;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class sampleTest {

	private AccountService accountService = mock(AccountService.class);
	private AccountController accountController = new AccountController(accountService);

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private ClientEventListener clientEventListener;

	@Test
	void createAccountTest() {
		// Arrange
		AccountDto newAccount = new AccountDto(1L, "number", "savings", 0.0, true, 1L);
		AccountDto createdAccount = new AccountDto(1L, "number", "savings", 0.0, true, 1L);
		when(accountService.create(newAccount)).thenReturn(createdAccount);

		// Act
		ResponseEntity<AccountDto> response = accountController.create(newAccount);

		// Assert
		assertEquals(HttpStatus.CREATED, response.getStatusCode());
		assertEquals(createdAccount, response.getBody());
	}

	// F6: client replicated by event -> account -> deposit -> overdraft rejected -> withdrawal -> statement.
	@Test
	void bankStatementFlowIntegrationTest() throws Exception {
		long clientId = 500L;
		clientEventListener.onClientEvent(ClientEventMessage.builder()
				.eventId(UUID.randomUUID().toString())
				.eventType(ClientEventMessage.Type.CREATED)
				.version(0)
				.clientId(clientId)
				.name("Jose Lema")
				.active(true)
				.build());

		MvcResult created = mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
				.content("{\"number\":\"478758\",\"type\":\"Ahorros\",\"initialAmount\":2000,\"clientId\":500}"))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", matchesPattern("/api/accounts/\\d+")))
				.andExpect(jsonPath("$.type").value("SAVINGS"))
				.andExpect(jsonPath("$.isActive").value(true))
				.andExpect(jsonPath("$.balance").value(2000.0))
				.andReturn();
		long accountId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

		mockMvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON)
				.content("{\"accountId\":" + accountId + ",\"amount\":600}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.type").value("DEPOSIT"))
				.andExpect(jsonPath("$.balance").value(2600.0));

		mockMvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON)
				.content("{\"accountId\":" + accountId + ",\"amount\":-3000}"))
				.andExpect(status().isUnprocessableEntity())
				.andExpect(jsonPath("$.message").value("Saldo no disponible"));

		mockMvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON)
				.content("{\"accountId\":" + accountId + ",\"amount\":-575,\"type\":\"Retiro\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.type").value("WITHDRAWAL"))
				.andExpect(jsonPath("$.balance").value(2025.0));

		mockMvc.perform(get("/api/accounts/{id}", accountId))
				.andExpect(jsonPath("$.balance").value(2025.0));

		String today = LocalDate.now().toString();
		mockMvc.perform(get("/api/transactions/clients/{clientId}/report", clientId)
				.param("dateTransactionStart", today)
				.param("dateTransactionEnd", today))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].client").value("Jose Lema"))
				.andExpect(jsonPath("$[0].accountNumber").value("478758"))
				.andExpect(jsonPath("$[0].initialAmount").value(2000.0))
				.andExpect(jsonPath("$[0].availableBalance").value(2025.0))
				.andExpect(jsonPath("$[0].totalDeposits").value(600.0))
				.andExpect(jsonPath("$[0].totalWithdrawals").value(-575.0))
				.andExpect(jsonPath("$[0].transactions.length()").value(2))
				.andExpect(jsonPath("$[0].transactions[1].balance").value(2025.0));

		mockMvc.perform(get("/api/transactions/clients/{clientId}/report", clientId)
				.param("dateTransactionStart", today)
				.param("dateTransactionEnd", LocalDate.now().minusDays(1).toString()))
				.andExpect(status().isBadRequest());

		mockMvc.perform(get("/api/transactions/clients/{clientId}/report", clientId)
				.param("dateTransactionStart", "11/12/2026")
				.param("dateTransactionEnd", today))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Valor inválido para el parámetro 'dateTransactionStart'"));

		mockMvc.perform(get("/api/transactions/clients/{clientId}/report", clientId)
				.param("dateTransactionStart", today)
				.param("dateTransactionEnd", today + "x"))
				.andExpect(status().isBadRequest());
	}
}
