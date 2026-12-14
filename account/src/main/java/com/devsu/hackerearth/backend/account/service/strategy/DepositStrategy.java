package com.devsu.hackerearth.backend.account.service.strategy;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.devsu.hackerearth.backend.account.exception.InvalidTransactionException;
import com.devsu.hackerearth.backend.account.model.TransactionType;

@Component
public class DepositStrategy implements TransactionStrategy {

	@Override
	public TransactionType getType() {
		return TransactionType.DEPOSIT;
	}

	@Override
	public BigDecimal calculateBalance(BigDecimal currentBalance, BigDecimal amount) {
		if (amount.signum() <= 0) {
			throw new InvalidTransactionException("Un depósito debe tener un monto positivo");
		}
		return currentBalance.add(amount);
	}
}
