package com.example.insurancesystem.ledger;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class LedgerSummaryRepositoryImpl implements LedgerSummaryRepository {
	private final JdbcTemplate jdbcTemplate;

	public LedgerSummaryRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public LedgerSummary findDailySummary(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					COALESCE(SUM(CASE WHEN entry_type = 'DEBIT' THEN amount ELSE 0 END), 0) AS debit_total,
					COALESCE(SUM(CASE WHEN entry_type = 'CREDIT' THEN amount ELSE 0 END), 0) AS credit_total
				FROM ledger_entry
				WHERE created_at >= ?
				  AND created_at < ?
				""";

		return jdbcTemplate.queryForObject(
				sql,
				(rs, rowNum) -> new LedgerSummary(
						startAt.toLocalDate(),
						rs.getLong("debit_total"),
						rs.getLong("credit_total")
				),
				startAt,
				endAt
		);
	}

	@Override
	public List<AccountSummary> findAccountSummaries(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					account,
					COALESCE(SUM(CASE WHEN entry_type = 'DEBIT' THEN amount ELSE 0 END), 0) AS debit_total,
					COALESCE(SUM(CASE WHEN entry_type = 'CREDIT' THEN amount ELSE 0 END), 0) AS credit_total,
					COALESCE(SUM(CASE WHEN entry_type = 'DEBIT' THEN amount ELSE -amount END), 0) AS balance
				FROM ledger_entry
				WHERE created_at >= ? AND created_at < ?
				GROUP BY account
				ORDER BY account
				""";

		return jdbcTemplate.query(
				sql,
				(rs, rowNum) -> new AccountSummary(
						rs.getString("account"),
						rs.getLong("debit_total"),
						rs.getLong("credit_total"),
						rs.getLong("balance")
				),
				startAt,
				endAt
		);
	}
}
