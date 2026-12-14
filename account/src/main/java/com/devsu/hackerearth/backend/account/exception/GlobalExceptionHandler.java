package com.devsu.hackerearth.backend.account.exception;

import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import javax.servlet.http.HttpServletRequest;
import javax.validation.ConstraintViolationException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import com.fasterxml.jackson.databind.JsonMappingException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
		log.info("Recurso no encontrado en {}: {}", request.getRequestURI(), ex.getMessage());
		return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, Collections.emptyList());
	}

	@ExceptionHandler(DuplicateResourceException.class)
	public ResponseEntity<ErrorResponse> handleDuplicate(DuplicateResourceException ex, HttpServletRequest request) {
		log.warn("Conflicto en {}: {}", request.getRequestURI(), ex.getMessage());
		return build(HttpStatus.CONFLICT, ex.getMessage(), request, Collections.emptyList());
	}

	@ExceptionHandler(InvalidDateRangeException.class)
	public ResponseEntity<ErrorResponse> handleInvalidRange(InvalidDateRangeException ex, HttpServletRequest request) {
		log.info("Rango de fechas inválido en {}: {}", request.getRequestURI(), ex.getMessage());
		return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request, Collections.emptyList());
	}

	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ErrorResponse> handleBusiness(BusinessException ex, HttpServletRequest request) {
		log.warn("Regla de negocio violada en {}: {}", request.getRequestURI(), ex.getMessage());
		return build(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), request, Collections.emptyList());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex,
			HttpServletRequest request) {
		List<ErrorResponse.FieldViolation> errors = ex.getBindingResult().getFieldErrors().stream()
				.map(error -> new ErrorResponse.FieldViolation(error.getField(), error.getDefaultMessage()))
				.collect(Collectors.toList());
		log.info("Petición inválida en {}: {} errores de validación", request.getRequestURI(), errors.size());
		return build(HttpStatus.BAD_REQUEST, "La petición contiene datos inválidos", request, errors);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex,
			HttpServletRequest request) {
		List<ErrorResponse.FieldViolation> errors = ex.getConstraintViolations().stream()
				.map(v -> new ErrorResponse.FieldViolation(v.getPropertyPath().toString(), v.getMessage()))
				.collect(Collectors.toList());
		return build(HttpStatus.BAD_REQUEST, "La petición contiene datos inválidos", request, errors);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ErrorResponse> handleNotReadable(HttpMessageNotReadableException ex,
			HttpServletRequest request) {
		String message = "El cuerpo de la petición es inválido o está mal formado";
		if (ex.getCause() instanceof JsonMappingException) {
			String field = ((JsonMappingException) ex.getCause()).getPath().stream()
					.map(ref -> ref.getFieldName() != null ? ref.getFieldName() : "[" + ref.getIndex() + "]")
					.collect(Collectors.joining("."));
			if (!field.isEmpty()) {
				message = "Valor inválido para el campo '" + field + "'";
			}
		}
		log.info("Cuerpo ilegible en {}: {}", request.getRequestURI(), message);
		return build(HttpStatus.BAD_REQUEST, message, request, Collections.emptyList());
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
			HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, "Valor inválido para el parámetro '" + ex.getName() + "'", request,
				Collections.emptyList());
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex,
			HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, "Falta el parámetro obligatorio '" + ex.getParameterName() + "'",
				request, Collections.emptyList());
	}

	@ExceptionHandler(NoHandlerFoundException.class)
	public ResponseEntity<ErrorResponse> handleNoHandler(NoHandlerFoundException ex, HttpServletRequest request) {
		return build(HttpStatus.NOT_FOUND, "Recurso no encontrado", request, Collections.emptyList());
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
			HttpServletRequest request) {
		return build(HttpStatus.METHOD_NOT_ALLOWED, "Método " + ex.getMethod() + " no soportado", request,
				Collections.emptyList());
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMediaType(HttpMediaTypeNotSupportedException ex,
			HttpServletRequest request) {
		return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de contenido no soportado", request,
				Collections.emptyList());
	}

	@ExceptionHandler({ OptimisticLockingFailureException.class, PessimisticLockingFailureException.class })
	public ResponseEntity<ErrorResponse> handleLocking(RuntimeException ex, HttpServletRequest request) {
		log.warn("Conflicto de concurrencia en {}: {}", request.getRequestURI(), ex.getClass().getSimpleName());
		return build(HttpStatus.CONFLICT, "El recurso fue modificado por otra operación; intente nuevamente",
				request, Collections.emptyList());
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex,
			HttpServletRequest request) {
		log.warn("Violación de integridad en {}", request.getRequestURI(), ex);
		return build(HttpStatus.CONFLICT, "La operación viola una restricción de integridad de datos", request,
				Collections.emptyList());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("Error no controlado en {} {}", request.getMethod(), request.getRequestURI(), ex);
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error interno. Intente nuevamente más tarde",
				request, Collections.emptyList());
	}

	private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, HttpServletRequest request,
			List<ErrorResponse.FieldViolation> errors) {
		ErrorResponse body = ErrorResponse.builder()
				.timestamp(OffsetDateTime.now())
				.status(status.value())
				.error(status.getReasonPhrase())
				.message(message)
				.path(request.getRequestURI())
				.errors(errors)
				.build();
		return ResponseEntity.status(status).body(body);
	}
}
