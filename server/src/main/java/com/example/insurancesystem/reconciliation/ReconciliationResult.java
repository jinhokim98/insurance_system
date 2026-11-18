package com.example.insurancesystem.reconciliation;

import java.time.LocalDate;
import java.util.List;

public record ReconciliationResult(
		LocalDate businessDate,
		List<ReconciliationItem> payoutsWithoutLedger,
		List<ReconciliationItem> ledgersWithoutPayout,
		List<ReconciliationItem> duplicatedLedgers,
		List<ReconciliationItem> payoutsWithAmountMismatch,
		List<ReconciliationItem> payoutsWithApprovedAmountMismatch,
		List<ReconciliationItem> overpaidPayouts,
		List<ReconciliationItem> completedReceiptsWithoutPayout,
		List<ReconciliationItem> payoutsWithoutCompletedReceipt,
		List<ReconciliationItem> payoutsBeforeApproval,
		List<ReconciliationItem> payoutsForRejectedReceipts,
		List<ReconciliationItem> ledgersWithNonPositiveAmount,
		List<ReconciliationItem> ledgersWithSameAccounts,
		List<ReconciliationItem> ledgersWithInvalidReferenceType
) {
	public boolean hasMismatch() {
		return !payoutsWithoutLedger.isEmpty()
				|| !ledgersWithoutPayout.isEmpty()
				|| !duplicatedLedgers.isEmpty()
				|| !payoutsWithAmountMismatch.isEmpty()
				|| !payoutsWithApprovedAmountMismatch.isEmpty()
				|| !overpaidPayouts.isEmpty()
				|| !completedReceiptsWithoutPayout.isEmpty()
				|| !payoutsWithoutCompletedReceipt.isEmpty()
				|| !payoutsBeforeApproval.isEmpty()
				|| !payoutsForRejectedReceipts.isEmpty()
				|| !ledgersWithNonPositiveAmount.isEmpty()
				|| !ledgersWithSameAccounts.isEmpty()
				|| !ledgersWithInvalidReferenceType.isEmpty();
	}

	public int totalMismatchCount() {
		return payoutsWithoutLedger.size()
				+ ledgersWithoutPayout.size()
				+ duplicatedLedgers.size()
				+ payoutsWithAmountMismatch.size()
				+ payoutsWithApprovedAmountMismatch.size()
				+ overpaidPayouts.size()
				+ completedReceiptsWithoutPayout.size()
				+ payoutsWithoutCompletedReceipt.size()
				+ payoutsBeforeApproval.size()
				+ payoutsForRejectedReceipts.size()
				+ ledgersWithNonPositiveAmount.size()
				+ ledgersWithSameAccounts.size()
				+ ledgersWithInvalidReferenceType.size();
	}
}
