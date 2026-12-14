package com.devsu.hackerearth.backend.account.exception;

public class DuplicateResourceException extends BusinessException {

	private static final long serialVersionUID = 1L;

	public DuplicateResourceException(String message) {
		super(message);
	}
}
