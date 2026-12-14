package com.devsu.hackerearth.backend.account.mapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.ClientReplica;
import com.devsu.hackerearth.backend.account.model.Money;
import com.devsu.hackerearth.backend.account.model.Transaction;
import com.devsu.hackerearth.backend.account.model.dto.BankStatementDto;
import com.devsu.hackerearth.backend.account.model.dto.StatementTransactionDto;
import com.devsu.hackerearth.backend.account.model.dto.TransactionDto;

@Component
public class TransactionMapper {

	public TransactionDto toDto(Transaction transaction) {
		return new TransactionDto(
				transaction.getId(),
				transaction.getDate(),
				transaction.getType(),
				transaction.getAmount(),
				transaction.getBalance(),
				transaction.getAccount().getId());
	}

	public BankStatementDto toStatement(ClientReplica client, Account account, List<Transaction> movements) {
		BigDecimal deposits = sum(movements, true);
		BigDecimal withdrawals = sum(movements, false);
		return BankStatementDto.builder()
				.clientId(client.getClientId())
				.client(client.getName())
				.accountNumber(account.getNumber())
				.accountType(account.getType())
				.initialAmount(account.getInitialAmount())
				.availableBalance(account.getBalance())
				.isActive(account.isActive())
				.totalDeposits(deposits)
				.totalWithdrawals(withdrawals)
				.transactions(movements.stream().map(this::toStatementLine).collect(Collectors.toList()))
				.build();
	}

	private StatementTransactionDto toStatementLine(Transaction transaction) {
		return StatementTransactionDto.builder()
				.id(transaction.getId())
				.date(transaction.getDate())
				.type(transaction.getType())
				.amount(transaction.getAmount())
				.balance(transaction.getBalance())
				.build();
	}

	private BigDecimal sum(List<Transaction> movements, boolean deposits) {
		return movements.stream()
				.map(Transaction::getAmount)
				.filter(amount -> deposits ? amount.signum() > 0 : amount.signum() < 0)
				.reduce(Money.of(0), BigDecimal::add);
	}
}
