package com.devsu.hackerearth.backend.account.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import javax.persistence.EntityManagerFactory;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.devsu.hackerearth.backend.account.exception.ClientNotAvailableException;
import com.devsu.hackerearth.backend.account.exception.InactiveAccountException;
import com.devsu.hackerearth.backend.account.exception.InsufficientBalanceException;
import com.devsu.hackerearth.backend.account.exception.InvalidTransactionException;
import com.devsu.hackerearth.backend.account.exception.OperationNotAllowedException;
import com.devsu.hackerearth.backend.account.messaging.ClientEventMessage;
import com.devsu.hackerearth.backend.account.model.AccountType;
import com.devsu.hackerearth.backend.account.model.TransactionType;
import com.devsu.hackerearth.backend.account.model.dto.AccountDto;
import com.devsu.hackerearth.backend.account.model.dto.BankStatementDto;
import com.devsu.hackerearth.backend.account.model.dto.PartialAccountDto;
import com.devsu.hackerearth.backend.account.model.dto.TransactionDto;

@SpringBootTest
@ActiveProfiles("test")
class TransactionServiceIntegrationTest {

	@Autowired
	private TransactionService transactionService;

	@Autowired
	private AccountService accountService;

	@Autowired
	private ClientReplicaService clientReplicaService;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@Test
	void onlyTheLatestMovementCanBeCorrectedOrAnnulled() {
		AccountDto account = newAccount(8001L, "800100", "100.00");
		TransactionDto first = transactionService.create(movement(account.getId(), "50.00", null));
		TransactionDto second = transactionService.create(movement(account.getId(), "-20.00", null));

		assertThrows(OperationNotAllowedException.class,
				() -> transactionService.update(first.getId(), movement(account.getId(), "10.00", null)));
		assertThrows(OperationNotAllowedException.class, () -> transactionService.deleteById(first.getId()));

		TransactionDto corrected = transactionService.update(second.getId(), movement(account.getId(), "-30.00", null));
		assertEquals(new BigDecimal("120.00"), corrected.getBalance());
		assertThrows(InsufficientBalanceException.class,
				() -> transactionService.update(second.getId(), movement(account.getId(), "-500.00", null)));

		transactionService.deleteById(second.getId());
		assertEquals(new BigDecimal("150.00"), accountService.getById(account.getId()).getBalance());

		assertThrows(OperationNotAllowedException.class, () -> accountService.deleteById(account.getId()));
	}

	@Test
	void businessRulesOnMovements() {
		AccountDto account = newAccount(8002L, "800200", "10.00");

		assertThrows(InvalidTransactionException.class,
				() -> transactionService.create(movement(account.getId(), "5.00", TransactionType.WITHDRAWAL)));

		accountService.partialUpdate(account.getId(), new PartialAccountDto(false));
		assertThrows(InactiveAccountException.class,
				() -> transactionService.create(movement(account.getId(), "5.00", null)));

		clientReplicaService.apply(ClientEventMessage.builder().eventId(UUID.randomUUID().toString())
				.eventType(ClientEventMessage.Type.UPDATED).version(1).clientId(8002L).name("Cliente 8002")
				.active(false).build());
		assertThrows(ClientNotAvailableException.class,
				() -> accountService.partialUpdate(account.getId(), new PartialAccountDto(true)));
		assertThrows(ClientNotAvailableException.class,
				() -> accountService.create(new AccountDto(null, "800201", AccountType.SAVINGS, BigDecimal.ONE, true,
						8002L, null)));
	}

	@Test
	void statementUsesAConstantNumberOfQueries() {
		AccountDto first = newAccount(8003L, "800300", "100.00");
		List<Long> accountIds = List.of(first.getId(),
				accountService.create(new AccountDto(null, "800301", AccountType.CHECKING, new BigDecimal("50.00"), true,
						8003L, null)).getId(),
				accountService.create(new AccountDto(null, "800302", AccountType.SAVINGS, new BigDecimal("10.00"), true,
						8003L, null)).getId());
		for (Long accountId : accountIds) {
			transactionService.create(movement(accountId, "5.00", null));
			transactionService.create(movement(accountId, "-1.00", null));
		}

		Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
		statistics.setStatisticsEnabled(true);
		statistics.clear();
		Date today = new Date();
		List<BankStatementDto> statement = transactionService.getAllByAccountClientIdAndDateBetween(8003L, today, today);
		long queries = statistics.getPrepareStatementCount();
		statistics.setStatisticsEnabled(false);

		assertEquals(3, statement.size());
		statement.forEach(account -> assertEquals(2, account.getTransactions().size()));
		assertEquals(3, queries, "réplica del cliente + cuentas + movimientos, sin N+1");
	}

	private AccountDto newAccount(long clientId, String number, String initialAmount) {
		clientReplicaService.apply(ClientEventMessage.builder().eventId(UUID.randomUUID().toString())
				.eventType(ClientEventMessage.Type.CREATED).version(0).clientId(clientId)
				.name("Cliente " + clientId).active(true).build());
		return accountService.create(new AccountDto(null, number, AccountType.SAVINGS, new BigDecimal(initialAmount),
				true, clientId, null));
	}

	private TransactionDto movement(Long accountId, String amount, TransactionType type) {
		TransactionDto dto = new TransactionDto();
		dto.setAccountId(accountId);
		dto.setAmount(new BigDecimal(amount));
		dto.setType(type);
		return dto;
	}
}
