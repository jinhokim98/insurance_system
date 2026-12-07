package com.example.insurancesystem.global.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {

	INVALID_REQUEST_ID("ID가 유효하지 않습니다.", HttpStatus.BAD_REQUEST),
	INVALID_REQUEST_FORMAT("요청 형식이 올바르지 않습니다.", HttpStatus.BAD_REQUEST),
	INVALID_CUSTOMER_ID("고객 ID가 유효하지 않습니다.", HttpStatus.BAD_REQUEST),
	INVALID_PRODUCT_ID("상품 ID가 유효하지 않습니다.", HttpStatus.BAD_REQUEST),
	INVALID_CONTRACT_ID("계약 ID가 유효하지 않습니다.", HttpStatus.BAD_REQUEST),
	INVALID_MANAGER_ID("담당자 ID가 유효하지 않습니다.", HttpStatus.BAD_REQUEST),
	INVALID_RECEIPT_ID("접수 ID가 유효하지 않습니다.", HttpStatus.BAD_REQUEST),
	INVALID_APPROVAL_REQUEST_ID("결재 요청 ID가 유효하지 않습니다.", HttpStatus.BAD_REQUEST),
	INVALID_CUSTOMER_AND_PRODUCT_ID("고객과 상품 ID가 유효하지 않습니다.", HttpStatus.BAD_REQUEST),
	INVALID_CUSTOMER_AND_CONTRACT_ID("고객과 계약을 선택해 주세요.", HttpStatus.BAD_REQUEST),
	INVALID_VEHICLE_NUMBER("차량번호는 1~20자로 입력해 주세요.", HttpStatus.BAD_REQUEST),
	INVALID_COVERAGE_START_DATE("보장 시작일은 내일 이후여야 합니다.", HttpStatus.BAD_REQUEST),
	INVALID_RECEIPT_STATUS("접수 상태를 선택해 주세요.", HttpStatus.BAD_REQUEST),
	INVALID_CRASH_TIME("사고 시각은 필수이며 미래일 수 없습니다.", HttpStatus.BAD_REQUEST),
	MISSING_CRASH_INFORMATION("사고 장소와 경위를 입력해 주세요.", HttpStatus.BAD_REQUEST),
	NEGATIVE_BILL_AMOUNT("예상 금액은 음수일 수 없습니다.", HttpStatus.BAD_REQUEST),
	RECEIPT_CUSTOMER_MISMATCH("선택한 고객의 계약이 아닙니다.", HttpStatus.BAD_REQUEST),
	CRASH_OUTSIDE_COVERAGE_PERIOD("사고 시각이 계약의 보장 기간 안에 있어야 합니다.", HttpStatus.BAD_REQUEST),
	INVALID_PRODUCT_INPUT("상품 입력값이 유효하지 않습니다.", HttpStatus.BAD_REQUEST),
	INVALID_APPROVED_AMOUNT("승인 금액은 0보다 커야 합니다.", HttpStatus.BAD_REQUEST),
	MISSING_REJECTION_REASON("거절 사유를 입력해 주세요.", HttpStatus.BAD_REQUEST),
	REJECTION_COMMENT_REQUIRED("반려 사유는 필수입니다.", HttpStatus.BAD_REQUEST),
	APPROVED_AMOUNT_EXCEEDS_BILL_AMOUNT("승인 금액은 청구 금액을 초과할 수 없습니다.", HttpStatus.BAD_REQUEST),
	REVIEW_NOT_APPROVED("승인된 심사만 결재를 요청할 수 있습니다.", HttpStatus.BAD_REQUEST),
	APPROVAL_NOT_REQUIRED("결재가 필요하지 않은 지급 건입니다.", HttpStatus.BAD_REQUEST),
	DAILY_CLOSING_DATE_REQUIRED("업무일은 필수입니다.", HttpStatus.BAD_REQUEST),
	INVALID_REPORT_PERIOD("조회 시작일과 종료일을 확인해 주세요.", HttpStatus.BAD_REQUEST),
	INVALID_EXPERIMENT_DATE("성능 실험 기준 일자를 확인해 주세요.", HttpStatus.BAD_REQUEST),

	CUSTOMER_NOT_FOUND("고객을 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
	PRODUCT_NOT_FOUND("상품을 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
	CONTRACT_NOT_FOUND("계약을 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
	RECEIPT_NOT_FOUND("접수를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
	MANAGER_NOT_FOUND("담당자를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
	CLAIM_REVIEW_NOT_FOUND("심사 결과를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
	APPROVAL_REQUEST_NOT_FOUND("결재 요청을 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
	APPROVAL_LINE_NOT_FOUND("결재선을 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
	DAILY_CLOSING_NOT_FOUND("일일 마감 결과를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),

	RECEIPT_MANAGER_ACCESS_DENIED("해당 담당자에게 배정된 접수가 아닙니다.", HttpStatus.FORBIDDEN),
	APPROVAL_ACCESS_DENIED("결재 권한이 없습니다.", HttpStatus.FORBIDDEN),
	APPROVAL_DOCUMENT_ACCESS_DENIED("결재 문서를 조회할 권한이 없습니다.", HttpStatus.FORBIDDEN),

	CONTRACT_STATE_CONFLICT("계약 상태가 변경되었거나 현재 처리할 수 없습니다.", HttpStatus.CONFLICT),
	CONTRACT_OVERLAP("해당 차량에 보장 기간이 겹치는 계약이 있습니다.", HttpStatus.CONFLICT),
	CONTRACT_MUST_BE_ACTIVE_FOR_RECEIPT("보험료 납부가 완료된 계약만 접수할 수 있습니다.", HttpStatus.CONFLICT),
	CONTRACT_NOT_PAYABLE("납부 대기 중인 계약만 납부할 수 있습니다.", HttpStatus.CONFLICT),
	CONTRACT_ACTIVATION_CONFLICT("계약 상태가 변경되어 납부를 완료할 수 없습니다.", HttpStatus.CONFLICT),
	RECEIPT_STATE_CONFLICT("접수 상태가 변경되었거나 현재 처리할 수 없습니다.", HttpStatus.CONFLICT),
	RECEIPT_REVIEW_NOT_STARTABLE("심사를 시작할 수 있는 상태가 아닙니다.", HttpStatus.CONFLICT),
	RECEIPT_CONCURRENT_MODIFICATION("다른 요청이 접수 상태를 변경했습니다.", HttpStatus.CONFLICT),
	RECEIPT_ASSIGNMENT_CONFLICT("미배정된 접수 상태에서만 담당자를 할당할 수 있습니다.", HttpStatus.CONFLICT),
	RECEIPT_ASSIGNMENT_CONCURRENT_MODIFICATION("다른 요청이 접수 상태 또는 담당자를 변경했습니다.", HttpStatus.CONFLICT),
	REVIEW_STATE_CONFLICT("심사 상태가 변경되었거나 현재 처리할 수 없습니다.", HttpStatus.CONFLICT),
	REVIEW_NOT_IN_PROGRESS("심사 중인 접수만 심사 결과를 저장할 수 있습니다.", HttpStatus.CONFLICT),
	REVIEW_ALREADY_EXISTS("이미 심사 결과가 존재합니다.", HttpStatus.CONFLICT),
	REVIEW_CONCURRENT_MODIFICATION("심사 처리 중 접수 상태가 변경되었습니다.", HttpStatus.CONFLICT),
	PAYOUT_STATE_CONFLICT("지급 상태가 변경되었거나 현재 처리할 수 없습니다.", HttpStatus.CONFLICT),
	PAYOUT_REVIEW_NOT_FOUND("심사 결과가 없습니다.", HttpStatus.CONFLICT),
	PAYOUT_REQUIRES_APPROVED_REVIEW("승인된 접수만 지급할 수 있습니다.", HttpStatus.CONFLICT),
	PAYOUT_ALREADY_EXISTS("이미 지급된 접수입니다.", HttpStatus.CONFLICT),
	PAYOUT_AMOUNT_MISSING("지급할 금액이 없습니다.", HttpStatus.CONFLICT),
	PAYOUT_CONCURRENT_MODIFICATION("지급 처리 중 접수 상태가 변경되었습니다.", HttpStatus.CONFLICT),
	APPROVAL_STATE_CONFLICT("결재 상태가 변경되었거나 현재 처리할 수 없습니다.", HttpStatus.CONFLICT),
	APPROVAL_REQUEST_REQUIRED("결재 요청이 없습니다.", HttpStatus.CONFLICT),
	APPROVAL_NOT_COMPLETED("결재가 완료되지 않았습니다.", HttpStatus.CONFLICT),
	APPROVAL_REQUEST_ALREADY_EXISTS("이미 결재 요청이 존재합니다.", HttpStatus.CONFLICT),
	APPROVER_NOT_FOUND("결재자를 찾을 수 없습니다.", HttpStatus.CONFLICT),
	APPROVAL_REQUEST_CLOSED("이미 종료된 결재 요청입니다.", HttpStatus.CONFLICT),
	PREVIOUS_APPROVAL_NOT_COMPLETED("이전 결재가 완료되지 않았습니다.", HttpStatus.CONFLICT),
	APPROVAL_LINE_CONCURRENT_MODIFICATION("결재선 상태가 변경되었습니다.", HttpStatus.CONFLICT),
	DAILY_CLOSING_CONFLICT("해당 업무일의 마감 상태가 유효하지 않습니다.", HttpStatus.CONFLICT),
	DAILY_CLOSING_ALREADY_COMPLETED("해당 업무일은 이미 마감되었습니다.", HttpStatus.CONFLICT),
	DATA_INTEGRITY_CONFLICT("다른 데이터에서 참조 중이어서 처리할 수 없습니다.", HttpStatus.CONFLICT),

	INTERNAL_SERVER_ERROR("서버 내부 오류가 발생했습니다.", HttpStatus.INTERNAL_SERVER_ERROR);

	private final String message;
	private final HttpStatus httpStatus;

	ErrorCode(String message, HttpStatus httpStatus) {
		this.message = message;
		this.httpStatus = httpStatus;
	}
}
