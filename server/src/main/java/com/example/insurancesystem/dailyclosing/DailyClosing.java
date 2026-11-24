package com.example.insurancesystem.dailyclosing;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record DailyClosing(
		long id,
		LocalDate businessDate,
		long debitTotal,
		long creditTotal,
		int mismatchCount,
		DailyClosingStatus status,
		LocalDateTime startedAt,
		LocalDateTime completedAt
) {
}
