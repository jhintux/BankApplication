package com.devsu.hackerearth.backend.account.exception;

public class InvalidTransactionException extends BusinessException {

	private static final long serialVersionUID = 1L;

	public InvalidTransactionException(String message) {
		super(message);
	}
}
