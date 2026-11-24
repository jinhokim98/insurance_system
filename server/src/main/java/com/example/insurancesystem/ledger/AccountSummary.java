package com.example.insurancesystem.ledger;

public record AccountSummary(
		String account,
		long debitTotal,
		long creditTotal,
		long balance
) {
}
