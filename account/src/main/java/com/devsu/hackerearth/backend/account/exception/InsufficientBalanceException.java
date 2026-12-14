package com.devsu.hackerearth.backend.account.exception;

public class InsufficientBalanceException extends BusinessException {

	private static final long serialVersionUID = 1L;

	public static final String MESSAGE = "Saldo no disponible";

	public InsufficientBalanceException() {
		super(MESSAGE);
	}
}
