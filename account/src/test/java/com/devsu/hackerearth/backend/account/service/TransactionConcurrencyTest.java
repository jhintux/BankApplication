package com.devsu.hackerearth.backend.account.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.devsu.hackerearth.backend.account.exception.InsufficientBalanceException;
import com.devsu.hackerearth.backend.account.messaging.ClientEventMessage;
import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.AccountType;
import com.devsu.hackerearth.backend.account.model.dto.TransactionDto;
import com.devsu.hackerearth.backend.account.repository.AccountRepository;

@SpringBootTest
@ActiveProfiles("test")
class TransactionConcurrencyTest {

	@Autowired
	private TransactionService transactionService;

	@Autowired
	private ClientReplicaService clientReplicaService;

	@Autowired
	private AccountRepository accountRepository;

	@Test
	void concurrentWithdrawalsNeverLeaveNegativeBalance() throws Exception {
		clientReplicaService.apply(ClientEventMessage.builder().eventId(UUID.randomUUID().toString())
				.eventType(ClientEventMessage.Type.CREATED).version(0).clientId(7001L).name("Concurrente")
				.active(true).build());
		Account account = accountRepository.save(Account.builder().number("700100").type(AccountType.SAVINGS)
				.initialAmount(new BigDecimal("100.00")).balance(new BigDecimal("100.00")).clientId(7001L).build());

		int attempts = 6;
		ExecutorService pool = Executors.newFixedThreadPool(attempts);
		CountDownLatch start = new CountDownLatch(1);
		List<Future<Boolean>> results = new ArrayList<>();
		for (int i = 0; i < attempts; i++) {
			results.add(pool.submit(() -> {
				start.await();
				TransactionDto withdrawal = new TransactionDto();
				withdrawal.setAccountId(account.getId());
				withdrawal.setAmount(new BigDecimal("-30.00"));
				try {
					transactionService.create(withdrawal);
					return true;
				} catch (InsufficientBalanceException e) {
					return false;
				}
			}));
		}
		start.countDown();

		int succeeded = 0;
		for (Future<Boolean> result : results) {
			if (result.get(30, TimeUnit.SECONDS)) {
				succeeded++;
			}
		}
		pool.shutdown();

		assertEquals(3, succeeded, "solo caben 3 retiros de 30 en un saldo de 100");
		assertEquals(new BigDecimal("10.00"), accountRepository.findById(account.getId()).orElseThrow().getBalance());
		assertEquals(new BigDecimal("10.00"), transactionService.getLastByAccountId(account.getId()).getBalance());
	}
}
