package com.example.insurancesystem.dailyclosing.dto;

import com.example.insurancesystem.dailyclosing.DailyClosingStatus;
import com.example.insurancesystem.ledger.AccountSummary;
import com.example.insurancesystem.ledger.LedgerSummary;
import com.example.insurancesystem.reconciliation.ReconciliationResult;

import java.time.LocalDate;
import java.util.List;

public record DailyClosingResult(
		LocalDate businessDate,
		LedgerSummary ledgerSummary,
		List<AccountSummary> accountSummaries,
		ReconciliationResult reconciliationResult,
		DailyClosingStatus status
) {
}
