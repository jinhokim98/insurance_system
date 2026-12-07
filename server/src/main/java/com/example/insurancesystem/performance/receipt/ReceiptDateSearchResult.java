package com.example.insurancesystem.performance.receipt;

import java.time.LocalDate;

public record ReceiptDateSearchResult(
		LocalDate crashDate,
		long matchedReceiptCount,
		ReceiptDateSearchStrategy strategy
) {
}
