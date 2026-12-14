package com.devsu.hackerearth.backend.account.service.strategy;

import java.math.BigDecimal;

import org.springframework.stereotype.Component;

import com.devsu.hackerearth.backend.account.exception.InsufficientBalanceException;
import com.devsu.hackerearth.backend.account.exception.InvalidTransactionException;
import com.devsu.hackerearth.backend.account.model.TransactionType;

@Component
public class WithdrawalStrategy implements TransactionStrategy {

	@Override
	public TransactionType getType() {
		return TransactionType.WITHDRAWAL;
	}

	@Override
	public BigDecimal calculateBalance(BigDecimal currentBalance, BigDecimal amount) {
		if (amount.signum() >= 0) {
			throw new InvalidTransactionException("Un retiro debe tener un monto negativo");
		}
		BigDecimal result = currentBalance.add(amount);
		if (result.signum() < 0) {
			throw new InsufficientBalanceException();
		}
		return result;
	}
}
