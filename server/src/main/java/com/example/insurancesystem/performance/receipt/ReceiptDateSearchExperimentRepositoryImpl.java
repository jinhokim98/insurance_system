package com.example.insurancesystem.performance.receipt;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Repository
public class ReceiptDateSearchExperimentRepositoryImpl implements ReceiptDateSearchExperimentRepository {

	private final JdbcTemplate jdbcTemplate;

	public ReceiptDateSearchExperimentRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public long countByCrashDateUsingFunction(LocalDate crashDate) {
		String sql = """
				SELECT COUNT(*)
				FROM receipt
				WHERE DATE(crash_time) = ?
				""";

		return queryCount(sql, crashDate);
	}

	@Override
	public long countByCrashDateRange(LocalDateTime fromInclusive, LocalDateTime toExclusive) {
		String sql = """
				SELECT COUNT(*)
				FROM receipt
				WHERE crash_time >= ?
				  AND crash_time < ?
				""";

		return queryCount(sql, fromInclusive, toExclusive);
	}

	private long queryCount(String sql, Object... parameters) {
		Long count = jdbcTemplate.queryForObject(sql, Long.class, parameters);
		return count == null ? 0L : count;
	}
}
