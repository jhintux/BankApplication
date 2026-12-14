package com.devsu.hackerearth.backend.account.model;

import java.util.Arrays;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum AccountType {

	SAVINGS("Ahorros", "AHORRO", "AHORROS", "SAVING", "SAVINGS"),
	CHECKING("Corriente", "CORRIENTE", "CHECKING", "CURRENT");

	private final String label;
	private final List<String> aliases;

	AccountType(String label, String... aliases) {
		this.label = label;
		this.aliases = Arrays.asList(aliases);
	}

	public String getLabel() {
		return label;
	}

	@JsonCreator
	public static AccountType from(String value) {
		AccountType type = fromOrNull(value);
		if (type == null && value != null) {
			throw new IllegalArgumentException("Tipo de cuenta inválido: " + value);
		}
		return type;
	}

	public static AccountType fromOrNull(String value) {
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
