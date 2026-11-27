package com.example.insurancesystem.global.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(InsuranceException.class)
	public ResponseEntity<ErrorResponse> handleInsuranceException(
			InsuranceException exception,
			HttpServletRequest request
	) {
		ErrorCode errorCode = exception.getErrorCode();
		log.warn("business error: code={}, method={}, path={}, message={}",
				errorCode.name(), request.getMethod(), request.getRequestURI(), exception.getMessage());
		return response(errorCode, exception.getMessage(), request);
	}

	@ExceptionHandler({
			MissingServletRequestParameterException.class,
			MethodArgumentTypeMismatchException.class,
			HttpMessageNotReadableException.class
	})
	public ResponseEntity<ErrorResponse> handleInvalidRequest(
			Exception exception,
			HttpServletRequest request
	) {
		log.warn("invalid request: method={}, path={}, exception={}",
				request.getMethod(), request.getRequestURI(), exception.getClass().getSimpleName());
		return response(ErrorCode.INVALID_REQUEST_FORMAT, ErrorCode.INVALID_REQUEST_FORMAT.getMessage(), request);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(
			DataIntegrityViolationException exception,
			HttpServletRequest request
	) {
		log.warn("data integrity conflict: method={}, path={}", request.getMethod(), request.getRequestURI(), exception);
		return response(ErrorCode.DATA_INTEGRITY_CONFLICT, ErrorCode.DATA_INTEGRITY_CONFLICT.getMessage(), request);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleUnexpectedException(
			Exception exception,
			HttpServletRequest request
	) {
		log.error("unexpected error: method={}, path={}", request.getMethod(), request.getRequestURI(), exception);
		return response(ErrorCode.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_SERVER_ERROR.getMessage(), request);
	}

	private ResponseEntity<ErrorResponse> response(
			ErrorCode errorCode,
			String message,
			HttpServletRequest request
	) {
		return ResponseEntity
				.status(errorCode.getHttpStatus())
				.body(ErrorResponse.of(errorCode, message, request.getRequestURI()));
	}
}
