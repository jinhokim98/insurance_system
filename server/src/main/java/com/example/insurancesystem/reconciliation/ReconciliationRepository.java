package com.example.insurancesystem.reconciliation;

import java.time.LocalDateTime;
import java.util.List;

public interface ReconciliationRepository {
	List<ReconciliationItem> findPayoutsWithoutLedger(
			LocalDateTime startAt,
			LocalDateTime endAt
	);

	List<ReconciliationItem> findLedgersWithoutPayout(
			LocalDateTime startAt,
			LocalDateTime endAt
	);

	List<ReconciliationItem> findPayoutsWithDuplicatedLedger(
			LocalDateTime startAt,
			LocalDateTime endAt
	);

	// 2차: 금액 검증
	List<ReconciliationItem> findPayoutsWithAmountMismatch(
			LocalDateTime startAt,
			LocalDateTime endAt
	);

	List<ReconciliationItem> findPayoutsWithApprovedAmountMismatch(
			LocalDateTime startAt,
			LocalDateTime endAt
	);

	List<ReconciliationItem> findOverpaidPayouts(
			LocalDateTime startAt,
			LocalDateTime endAt
	);

	// 3차: 상태 검증
	List<ReconciliationItem> findCompletedReceiptsWithoutPayout(
			LocalDateTime startAt,
			LocalDateTime endAt
	);

	List<ReconciliationItem> findPayoutsWithoutCompletedReceipt(
			LocalDateTime startAt,
			LocalDateTime endAt
	);

	List<ReconciliationItem> findPayoutsBeforeApproval(
			LocalDateTime startAt,
			LocalDateTime endAt
	);

	List<ReconciliationItem> findPayoutsForRejectedReceipts(
			LocalDateTime startAt,
			LocalDateTime endAt
	);

	// 4차: 원장 데이터 검증
	List<ReconciliationItem> findLedgersWithNonPositiveAmount(
			LocalDateTime startAt,
			LocalDateTime endAt
	);

	List<ReconciliationItem> findLedgersWithSameAccounts(
			LocalDateTime startAt,
			LocalDateTime endAt
	);

	List<ReconciliationItem> findLedgersWithInvalidReferenceType(
			LocalDateTime startAt,
			LocalDateTime endAt
	);
}
