package com.example.insurancesystem.reconciliation;

public record ReconciliationItem(
		ReconciliationType type,
		Long payoutId,
		Long receiptId,
		Long ledgerEntryId,
		Long referenceId,
		Long payoutAmount,
		Long ledgerAmount,
		Integer ledgerCount
) {
}
