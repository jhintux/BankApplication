package com.devsu.hackerearth.backend.account.model;

import java.math.BigDecimal;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.Index;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "account",
		uniqueConstraints = @UniqueConstraint(name = "uk_account_number", columnNames = "account_number"),
		indexes = @Index(name = "idx_account_client", columnList = "client_id"))
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class Account extends Base {

	@Column(name = "account_number", nullable = false, length = 20)
	private String number;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private AccountType type;

	@Column(name = "initial_amount", nullable = false, precision = 19, scale = 2)
	private BigDecimal initialAmount;

	/** Current available balance; only changes under a pessimistic lock. */
	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal balance;

	@Builder.Default
	@Column(name = "is_active", nullable = false)
	private boolean isActive = true;

	@Column(name = "client_id", nullable = false)
	private Long clientId;

	public void updateBalance(BigDecimal newBalance) {
		if (newBalance == null || newBalance.signum() < 0) {
			throw new IllegalStateException("El saldo de la cuenta no puede ser negativo");
		}
		this.balance = newBalance;
	}

	/** Only valid while the account has no movements: the balance restarts from the new amount. */
	public void resetInitialAmount(BigDecimal amount) {
		this.initialAmount = amount;
		updateBalance(amount);
	}
}
