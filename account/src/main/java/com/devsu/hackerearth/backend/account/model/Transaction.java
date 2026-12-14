package com.devsu.hackerearth.backend.account.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.ForeignKey;
import javax.persistence.Index;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "transactions",
		indexes = @Index(name = "idx_transaction_account_date", columnList = "account_id, transaction_date"))
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class Transaction extends Base {

	@Column(name = "transaction_date", nullable = false)
	private LocalDateTime date;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private TransactionType type;

	/** Signed amount: positive for deposits, negative for withdrawals. */
	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal amount;

	/** Account balance right after this movement. */
	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal balance;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "account_id", nullable = false, foreignKey = @ForeignKey(name = "fk_transaction_account"))
	private Account account;

	/** Balance the account had before this movement was applied. */
	public BigDecimal previousBalance() {
		return balance.subtract(amount);
	}
}
