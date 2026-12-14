package com.devsu.hackerearth.backend.account.exception;

import java.time.OffsetDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class ErrorResponse {

	private final OffsetDateTime timestamp;
	private final int status;
	private final String error;
	private final String message;
	private final String path;
	private final List<FieldViolation> errors;

	@Getter
	@AllArgsConstructor
	public static class FieldViolation {
		private final String field;
		private final String message;
	}
}
