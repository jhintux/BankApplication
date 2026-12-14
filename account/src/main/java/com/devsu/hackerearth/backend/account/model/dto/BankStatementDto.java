package com.devsu.hackerearth.backend.account.model.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import com.devsu.hackerearth.backend.account.model.AccountType;
import com.devsu.hackerearth.backend.account.model.Money;
import com.devsu.hackerearth.backend.account.model.TransactionType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** One entry per client account: account data, current balance and its movements within the range. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BankStatementDto {

	private Long clientId;
	private String client;
	private String accountNumber;
	private AccountType accountType;
	private BigDecimal initialAmount;
	/** Current available balance of the account. */
	private BigDecimal availableBalance;
	private Boolean isActive;
	private BigDecimal totalDeposits;
	private BigDecimal totalWithdrawals;
	private List<StatementTransactionDto> transactions;

	/** Same signature as the original (flat) template DTO: one account with one movement. */
	public BankStatementDto(Date date, String client, String accountNumber, String accountType, double initialAmount,
			boolean isActive, String transactionType, double amount, double balance) {
		this.client = client;
		this.accountNumber = accountNumber;
		this.accountType = AccountType.fromOrNull(accountType);
		this.initialAmount = Money.of(initialAmount);
		this.availableBalance = Money.of(balance);
		this.isActive = isActive;
		BigDecimal movement = Money.of(amount);
		this.totalDeposits = movement.signum() > 0 ? movement : Money.of(0);
		this.totalWithdrawals = movement.signum() < 0 ? movement : Money.of(0);
		this.transactions = Collections.singletonList(StatementTransactionDto.builder()
				.date(date == null ? null : LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault()))
				.type(TransactionType.fromOrNull(transactionType))
				.amount(movement)
				.balance(Money.of(balance))
				.build());
	}
}
