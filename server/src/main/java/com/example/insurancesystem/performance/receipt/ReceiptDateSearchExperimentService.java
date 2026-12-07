package com.example.insurancesystem.performance.receipt;

import java.time.LocalDate;

public interface ReceiptDateSearchExperimentService {

	ReceiptDateSearchResult searchUsingDateFunction(LocalDate crashDate);

	ReceiptDateSearchResult searchUsingDateRange(LocalDate crashDate);
}
