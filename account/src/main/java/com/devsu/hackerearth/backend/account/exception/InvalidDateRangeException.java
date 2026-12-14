package com.devsu.hackerearth.backend.account.exception;

/** Malformed request rather than a business rule, so it maps to 400. */
public class InvalidDateRangeException extends BusinessException {

	private static final long serialVersionUID = 1L;

	public InvalidDateRangeException(String message) {
		super(message);
	}
}
