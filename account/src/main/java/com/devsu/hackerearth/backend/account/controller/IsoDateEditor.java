package com.devsu.hackerearth.backend.account.controller;

import java.beans.PropertyEditorSupport;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Date;

/**
 * Strict ISO-8601 (yyyy-MM-dd) parsing for {@link Date} request parameters.
 * SimpleDateFormat, used by @DateTimeFormat, silently ignores trailing text such as "2026-12-11x".
 */
class IsoDateEditor extends PropertyEditorSupport {

	@Override
	public void setAsText(String text) {
		if (text == null || text.isBlank()) {
			setValue(null);
			return;
		}
		try {
			LocalDate date = LocalDate.parse(text.trim());
			setValue(Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()));
		} catch (DateTimeParseException ex) {
			throw new IllegalArgumentException("Fecha inválida, se espera yyyy-MM-dd: " + text, ex);
		}
	}
}
