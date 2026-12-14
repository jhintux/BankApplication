package com.devsu.hackerearth.backend.account.exception;

public class ClientNotAvailableException extends BusinessException {

	private static final long serialVersionUID = 1L;

	public ClientNotAvailableException(Long clientId) {
		super("El cliente " + clientId + " no existe o no está activo");
	}
}
