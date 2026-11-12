package com.example.insurancesystem.payout;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public class PayoutRepositoryImpl implements PayoutRepository {
	private final JdbcTemplate jdbcTemplate;

	public PayoutRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public Optional<Payout> findByReceiptId(long receiptId) {
		String sql = """
				SELECT id, receipt_id, amount, paid_at
				FROM payout
				WHERE receipt_id = ?
				""";
		return jdbcTemplate.query(sql, this::mapPayout, receiptId).stream().findFirst();
	}

	@Override
	public Payout create(long receiptId, long amount) {
		String sql = """
				INSERT INTO payout(receipt_id, amount, paid_at)
				VALUES (?, ?, CURRENT_TIMESTAMP)
				""";
		GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
		int rows = jdbcTemplate.update(connection -> {
			PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
			statement.setLong(1, receiptId);
			statement.setLong(2, amount);
			return statement;
		}, keyHolder);

		Number generatedId = keyHolder.getKey();
		if (rows != 1 || generatedId == null) {
			throw new IllegalStateException("생성된 지급 ID를 확인할 수 없습니다.");
		}
		return new Payout(generatedId.longValue(), receiptId, amount, LocalDateTime.now());
	}

	private Payout mapPayout(ResultSet rs, int rowNum) throws SQLException {
		return new Payout(rs.getLong("id"), rs.getLong("receipt_id"),
				rs.getLong("amount"), rs.getObject("paid_at", LocalDateTime.class));
	}
}
