package com.example.insurancesystem.global.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class InsuranceException extends RuntimeException {

	private final ErrorCode errorCode;

	public InsuranceException(ErrorCode errorCode) {
		super(errorCode.getMessage());
		this.errorCode = errorCode;
	}

	public HttpStatus getHttpStatus() {
		return errorCode.getHttpStatus();
	}
}
