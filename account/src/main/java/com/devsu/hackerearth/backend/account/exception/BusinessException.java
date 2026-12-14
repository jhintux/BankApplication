package com.devsu.hackerearth.backend.account.exception;

/** Root of the domain exceptions. Unless a subclass says otherwise it maps to 422. */
public abstract class BusinessException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	protected BusinessException(String message) {
		super(message);
	}
}
