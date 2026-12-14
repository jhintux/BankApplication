package com.devsu.hackerearth.backend.account.exception;

public class ResourceNotFoundException extends BusinessException {

	private static final long serialVersionUID = 1L;

	public ResourceNotFoundException(String resource, Object id) {
		super(resource + " con id " + id + " no encontrado");
	}
}
