package com.devsu.hackerearth.backend.account.model;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum TransactionType {

	DEPOSIT("Depósito", "DEPOSITO", "DEPOSIT", "CREDITO", "CREDIT"),
	WITHDRAWAL("Retiro", "RETIRO", "WITHDRAWAL", "DEBITO", "DEBIT");

	private final String label;
	private final List<String> aliases;

	TransactionType(String label, String... aliases) {
		this.label = label;
		this.aliases = Arrays.asList(aliases);
	}

	public String getLabel() {
		return label;
	}

	/** Positive amounts are deposits and negative amounts are withdrawals. */
	public static TransactionType fromAmount(BigDecimal amount) {
		if (amount == null || amount.signum() == 0) {
			throw new IllegalArgumentException("El monto del movimiento debe ser distinto de cero");
		}
		return amount.signum() > 0 ? DEPOSIT : WITHDRAWAL;
	}

	@JsonCreator
	public static TransactionType from(String value) {
		TransactionType type = fromOrNull(value);
		if (type == null && value != null) {
			throw new IllegalArgumentException("Tipo de movimiento inválido: " + value);
		}
		return type;
	}

	public static TransactionType fromOrNull(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String normalized = EnumParser.normalize(value);
		return Arrays.stream(values())
				.filter(type -> type.name().equals(normalized) || type.aliases.contains(normalized))
				.findFirst()
				.orElse(null);
	}
}
