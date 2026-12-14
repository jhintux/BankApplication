package com.devsu.hackerearth.backend.account.exception;

public class OperationNotAllowedException extends BusinessException {

	private static final long serialVersionUID = 1L;

	public OperationNotAllowedException(String message) {
		super(message);
	}
}
