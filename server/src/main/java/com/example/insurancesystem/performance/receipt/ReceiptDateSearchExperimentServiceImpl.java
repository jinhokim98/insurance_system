package com.example.insurancesystem.performance.receipt;

import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class ReceiptDateSearchExperimentServiceImpl implements ReceiptDateSearchExperimentService {

	private final ReceiptDateSearchExperimentRepository receiptDateSearchExperimentRepository;

	public ReceiptDateSearchExperimentServiceImpl(
			ReceiptDateSearchExperimentRepository receiptDateSearchExperimentRepository
	) {
		this.receiptDateSearchExperimentRepository = receiptDateSearchExperimentRepository;
	}

	@Override
	public ReceiptDateSearchResult searchUsingDateFunction(LocalDate crashDate) {
		validateCrashDate(crashDate);

		long matchedReceiptCount = receiptDateSearchExperimentRepository
				.countByCrashDateUsingFunction(crashDate);

		return new ReceiptDateSearchResult(
				crashDate,
				matchedReceiptCount,
				ReceiptDateSearchStrategy.DATE_FUNCTION
		);
	}

	@Override
	public ReceiptDateSearchResult searchUsingDateRange(LocalDate crashDate) {
		validateCrashDate(crashDate);

		LocalDateTime fromInclusive = crashDate.atStartOfDay();
		LocalDateTime toExclusive = crashDate.plusDays(1).atStartOfDay();
		long matchedReceiptCount = receiptDateSearchExperimentRepository
				.countByCrashDateRange(fromInclusive, toExclusive);

		return new ReceiptDateSearchResult(
				crashDate,
				matchedReceiptCount,
				ReceiptDateSearchStrategy.DATE_RANGE
		);
	}

	private void validateCrashDate(LocalDate crashDate) {
		if (crashDate == null) {
			throw new InsuranceException(ErrorCode.INVALID_EXPERIMENT_DATE);
		}
	}
}
