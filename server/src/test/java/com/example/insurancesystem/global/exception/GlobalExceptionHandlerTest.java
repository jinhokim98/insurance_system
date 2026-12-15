package com.example.insurancesystem.global.exception;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

	private final GlobalExceptionHandler handler = new GlobalExceptionHandler(new SimpleMeterRegistry());

	@Test
	void 업무예외는_정의한_상태코드와_오류코드로_응답한다() {
		// given
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/receipts/2/payout");
		InsuranceException exception = new InsuranceException(ErrorCode.PAYOUT_ALREADY_EXISTS);

		// when
		ResponseEntity<ErrorResponse> response = handler.handleInsuranceException(exception, request);

		// then
		assertThat(response.getStatusCode().value()).isEqualTo(409);
		assertThat(response.getBody())
				.extracting(ErrorResponse::code, ErrorResponse::message, ErrorResponse::path)
				.containsExactly("PAYOUT_ALREADY_EXISTS", "이미 지급된 접수입니다.", "/api/receipts/2/payout");
	}

	@Test
	void 예상하지_못한_예외는_내부오류로_응답한다() {
		// given
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/receipts/2");

		// when
		ResponseEntity<ErrorResponse> response = handler.handleUnexpectedException(
				new IllegalStateException("생성 키가 없습니다."), request
		);

		// then
		assertThat(response.getStatusCode().value()).isEqualTo(500);
		assertThat(response.getBody().code()).isEqualTo("INTERNAL_SERVER_ERROR");
	}
}
