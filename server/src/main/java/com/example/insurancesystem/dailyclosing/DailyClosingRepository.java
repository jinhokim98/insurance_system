package com.example.insurancesystem.dailyclosing;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

public interface DailyClosingRepository {

	Optional<DailyClosing> findByBusinessDate(LocalDate businessDate);

	long create(
			LocalDate businessDate,
			long debitTotal,
			long creditTotal,
			int mismatchCount,
			DailyClosingStatus status,
			LocalDateTime startedAt
	);

	int complete(
			long closingId,
			long debitTotal,
			long creditTotal,
			int mismatchCount,
			LocalDateTime completedAt
	);

	int fail(
			long closingId,
			long debitTotal,
			long creditTotal,
			int mismatchCount,
			LocalDateTime completedAt
	);
}
