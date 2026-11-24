package com.example.insurancesystem.dailyclosing;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public class DailyClosingRepositoryImpl implements DailyClosingRepository {
	private final JdbcTemplate jdbcTemplate;

	public DailyClosingRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public Optional<DailyClosing> findByBusinessDate(LocalDate businessDate) {
		String sql = """
				SELECT
					id, business_date, debit_total, credit_total,
					mismatch_count, status, started_at, completed_at
				FROM daily_closing
				WHERE business_date = ?
				""";

		return jdbcTemplate.query(sql, (rs, rowNum) -> new DailyClosing(
				rs.getLong("id"),
				rs.getObject("business_date", LocalDate.class),
				rs.getLong("debit_total"),
				rs.getLong("credit_total"),
				rs.getInt("mismatch_count"),
				DailyClosingStatus.valueOf(rs.getString("status")),
				rs.getObject("started_at", LocalDateTime.class),
				rs.getObject("completed_at", LocalDateTime.class)
		), businessDate).stream().findFirst();
	}

	@Override
	public long create(
			LocalDate businessDate,
			long debitTotal,
			long creditTotal,
			int mismatchCount,
			DailyClosingStatus status,
			LocalDateTime startedAt
	) {
		String sql = """
				INSERT INTO daily_closing(
					business_date, debit_total, credit_total,
					mismatch_count, status, started_at
				) VALUES (?, ?, ?, ?, ?, ?)
				""";

		GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
		int rows = jdbcTemplate.update(connection -> {
			PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
			statement.setObject(1, businessDate);
			statement.setLong(2, debitTotal);
			statement.setLong(3, creditTotal);
			statement.setInt(4, mismatchCount);
			statement.setString(5, status.name());
			statement.setObject(6, startedAt);
			return statement;
		}, keyHolder);

		Number generatedId = keyHolder.getKey();
		if (rows != 1 || generatedId == null) {
			throw new IllegalStateException("일일 마감 ID를 확인할 수 없습니다.");
		}

		return generatedId.longValue();
	}

	@Override
	public int complete(
			long closingId,
			long debitTotal,
			long creditTotal,
			int mismatchCount,
			LocalDateTime completedAt
	) {
		return updateStatus(
				closingId,
				debitTotal,
				creditTotal,
				mismatchCount,
				DailyClosingStatus.COMPLETED,
				completedAt
		);
	}

	@Override
	public int fail(
			long closingId,
			long debitTotal,
			long creditTotal,
			int mismatchCount,
			LocalDateTime completedAt
	) {
		return updateStatus(
				closingId,
				debitTotal,
				creditTotal,
				mismatchCount,
				DailyClosingStatus.FAILED,
				completedAt
		);
	}

	private int updateStatus(
			long closingId,
			long debitTotal,
			long creditTotal,
			int mismatchCount,
			DailyClosingStatus status,
			LocalDateTime completedAt
	) {
		String sql = """
				UPDATE daily_closing
				SET debit_total = ?,
					credit_total = ?,
					mismatch_count = ?,
					status = ?,
					completed_at = ?
				WHERE id = ?
				""";

		return jdbcTemplate.update(
				sql,
				debitTotal,
				creditTotal,
				mismatchCount,
				status.name(),
				completedAt,
				closingId
		);
	}
}
