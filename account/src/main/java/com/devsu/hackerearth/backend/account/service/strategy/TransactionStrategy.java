package com.devsu.hackerearth.backend.account.service.strategy;

import java.math.BigDecimal;

import com.devsu.hackerearth.backend.account.model.TransactionType;

/** Balance rules for one movement type. */
public interface TransactionStrategy {

	TransactionType getType();

	/**
	 * @param currentBalance balance before the movement
	 * @param amount         signed amount of the movement
	 * @return balance after the movement
	 */
	BigDecimal calculateBalance(BigDecimal currentBalance, BigDecimal amount);
}
