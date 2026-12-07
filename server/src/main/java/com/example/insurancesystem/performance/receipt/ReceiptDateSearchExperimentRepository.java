package com.example.insurancesystem.performance.receipt;

import java.time.LocalDate;
import java.time.LocalDateTime;

public interface ReceiptDateSearchExperimentRepository {

	// 컬럼에 DATE 함수를 적용한 날짜 조회를 수행한다. 인덱스 활용 비교를 위한 실험용 메서드다.
	long countByCrashDateUsingFunction(LocalDate crashDate);

	// 날짜 범위 조건으로 사고 접수 건수를 조회한다.
	long countByCrashDateRange(LocalDateTime fromInclusive, LocalDateTime toExclusive);
}
