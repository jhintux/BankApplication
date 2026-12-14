package com.devsu.hackerearth.backend.account.service.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.devsu.hackerearth.backend.account.exception.InsufficientBalanceException;
import com.devsu.hackerearth.backend.account.exception.InvalidTransactionException;
import com.devsu.hackerearth.backend.account.model.TransactionType;

class TransactionStrategyTest {

	private final DepositStrategy deposit = new DepositStrategy();
	private final WithdrawalStrategy withdrawal = new WithdrawalStrategy();

	@Test
	void depositAddsAmount() {
		assertEquals(new BigDecimal("150.50"), deposit.calculateBalance(new BigDecimal("100.00"), new BigDecimal("50.50")));
		assertThrows(InvalidTransactionException.class,
				() -> deposit.calculateBalance(BigDecimal.TEN, new BigDecimal("-1.00")));
	}

	@Test
	void withdrawalCanEmptyTheAccountButNeverOverdraw() {
		assertEquals(new BigDecimal("0.00"),
				withdrawal.calculateBalance(new BigDecimal("100.00"), new BigDecimal("-100.00")));

		InsufficientBalanceException ex = assertThrows(InsufficientBalanceException.class,
				() -> withdrawal.calculateBalance(new BigDecimal("100.00"), new BigDecimal("-100.01")));
		assertEquals("Saldo no disponible", ex.getMessage());

		assertThrows(InvalidTransactionException.class,
				() -> withdrawal.calculateBalance(BigDecimal.TEN, new BigDecimal("5.00")));
	}

	@Test
	void resolverReturnsStrategyPerType() {
		TransactionStrategyResolver resolver = new TransactionStrategyResolver(List.of(deposit, withdrawal));

		assertSame(deposit, resolver.resolve(TransactionType.DEPOSIT));
		assertSame(withdrawal, resolver.resolve(TransactionType.WITHDRAWAL));
		assertThrows(IllegalStateException.class, () -> new TransactionStrategyResolver(List.of(deposit)));
	}

	@Test
	void typeIsDerivedFromSignAndParsedFromSpanishOrEnglish() {
		assertEquals(TransactionType.DEPOSIT, TransactionType.fromAmount(new BigDecimal("0.01")));
		assertEquals(TransactionType.WITHDRAWAL, TransactionType.fromAmount(new BigDecimal("-0.01")));
		assertEquals(TransactionType.DEPOSIT, TransactionType.from("Depósito"));
		assertEquals(TransactionType.WITHDRAWAL, TransactionType.from("retiro"));
		assertThrows(IllegalArgumentException.class, () -> TransactionType.fromAmount(BigDecimal.ZERO));
	}
}
