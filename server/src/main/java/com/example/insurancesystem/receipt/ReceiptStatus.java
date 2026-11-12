package com.example.insurancesystem.receipt;

public enum ReceiptStatus {
	RECEIVED, // 고객 접수
	REVIEW_START, // 담당자가 확인하고 심사 시작
	APPROVED, // 심사 승인
	REJECTED, // 심사 거절
	PAYMENT_COMPLETED // 지급 완료
}
