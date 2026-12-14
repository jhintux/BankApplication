package com.devsu.hackerearth.backend.account.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Money {

	public static final int SCALE = 2;

	private Money() {
	}

	/** Inputs are validated to have at most 2 decimals, so this never rounds them. */
	public static BigDecimal normalize(BigDecimal amount) {
		return amount == null ? null : amount.setScale(SCALE, RoundingMode.UNNECESSARY);
	}

	public static BigDecimal of(double amount) {
		return BigDecimal.valueOf(amount).setScale(SCALE, RoundingMode.HALF_EVEN);
	}
}
