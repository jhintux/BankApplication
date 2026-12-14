package com.devsu.hackerearth.backend.account.model.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

import javax.validation.constraints.AssertTrue;
import javax.validation.constraints.Digits;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

import com.devsu.hackerearth.backend.account.model.Money;
import com.devsu.hackerearth.backend.account.model.TransactionType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonProperty.Access;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransactionDto {

	@JsonProperty(access = Access.READ_ONLY)
	private Long id;

	/** Assigned by the server when the movement is registered. */
	@JsonProperty(access = Access.READ_ONLY)
	private LocalDateTime date;

	/** Optional on input: derived from the amount sign and, if sent, it must match it. */
	private TransactionType type;

	@NotNull
	@Digits(integer = 17, fraction = 2)
	private BigDecimal amount;

	/** Account balance after the movement. */
	@JsonProperty(access = Access.READ_ONLY)
	private BigDecimal balance;

	@NotNull
	@Positive
	private Long accountId;

	/** Same signature as the original template DTO. */
	public TransactionDto(Long id, Date date, String type, double amount, double balance, Long accountId) {
		this(id,
				date == null ? null : LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault()),
				TransactionType.fromOrNull(type),
				Money.of(amount),
				Money.of(balance),
				accountId);
	}

	@JsonIgnore
	@AssertTrue(message = "el monto debe ser distinto de cero: positivo para depósitos, negativo para retiros")
	public boolean isAmountNonZero() {
		return amount == null || amount.signum() != 0;
	}
}
