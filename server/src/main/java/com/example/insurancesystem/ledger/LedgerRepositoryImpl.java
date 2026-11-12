package com.example.insurancesystem.ledger;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;

@Repository
public class LedgerRepositoryImpl implements LedgerRepository {
	private final JdbcTemplate jdbcTemplate;

	public LedgerRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public LedgerEntry create(String referenceType, long referenceId, String debitAccount,
	                          String creditAccount, long amount) {
		String sql = """
				INSERT INTO ledger_entry(
				    reference_type, reference_id, debit_account,
				    credit_account, amount, created_at
				) VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
				""";

		GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
		int rows = jdbcTemplate.update(connection -> {
			PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
			statement.setString(1, referenceType);
			statement.setLong(2, referenceId);
			statement.setString(3, debitAccount);
			statement.setString(4, creditAccount);
			statement.setLong(5, amount);
			return statement;
		}, keyHolder);

		Number generatedId = keyHolder.getKey();
		if (rows != 1 || generatedId == null) {
			throw new IllegalStateException("생성된 원장 ID를 확인할 수 없습니다.");
		}

		return new LedgerEntry(generatedId.longValue(), referenceType, referenceId,
				debitAccount, creditAccount, amount, LocalDateTime.now());
	}
}
