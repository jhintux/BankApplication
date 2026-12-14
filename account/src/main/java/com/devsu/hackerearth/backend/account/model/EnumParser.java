package com.devsu.hackerearth.backend.account.model;

import java.text.Normalizer;
import java.util.Locale;

final class EnumParser {

	private EnumParser() {
	}

	/** Upper-case, trimmed and without accents, so "Depósito" and "DEPOSITO" compare equal. */
	static String normalize(String value) {
		String withoutAccents = Normalizer.normalize(value.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return withoutAccents.toUpperCase(Locale.ROOT).replace(' ', '_');
	}
}
