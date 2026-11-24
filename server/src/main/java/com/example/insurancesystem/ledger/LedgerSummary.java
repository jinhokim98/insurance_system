package com.example.insurancesystem.ledger;

import java.time.LocalDate;

public record LedgerSummary(
		LocalDate businessDate,
		long debitTotal,
		long creditTotal
) {
	public boolean isBalanced() {
		return debitTotal == creditTotal;
	}
}
