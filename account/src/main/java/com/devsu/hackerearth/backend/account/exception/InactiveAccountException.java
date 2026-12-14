package com.devsu.hackerearth.backend.account.exception;

public class InactiveAccountException extends BusinessException {

	private static final long serialVersionUID = 1L;

	public InactiveAccountException(String accountNumber) {
		super("La cuenta " + accountNumber + " está inactiva");
	}
}
