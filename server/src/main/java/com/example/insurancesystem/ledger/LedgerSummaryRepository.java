package com.example.insurancesystem.ledger;

import java.time.LocalDateTime;
import java.util.List;

public interface LedgerSummaryRepository {
	LedgerSummary findDailySummary(
			LocalDateTime startAt,
			LocalDateTime endAt
	);

	List<AccountSummary> findAccountSummaries(
			LocalDateTime startAt,
			LocalDateTime endAt
	);
}
