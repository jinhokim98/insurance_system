package com.example.insurancesystem.review;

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
public class ReviewRepositoryImpl implements ReviewRepository {
	private final JdbcTemplate jdbcTemplate;

	public ReviewRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public Optional<ClaimReview> findByReceiptId(long receiptId) {
		String sql = """
				SELECT id, receipt_id, manager_id, decision,
				       approved_amount, reason, reviewed_at
				FROM claim_review
				WHERE receipt_id = ?
				ORDER BY id DESC
				LIMIT 1
				""";
		return jdbcTemplate.query(sql, this::mapReview, receiptId).stream().findFirst();
	}

	@Override
	public Optional<ClaimReview> findByReceiptIdAndCustomerId(long receiptId, long customerId) {
		String sql = """
				SELECT r.id, r.receipt_id, r.manager_id, r.decision,
				       r.approved_amount, r.reason, r.reviewed_at
				FROM claim_review r
				JOIN receipt receipt_data ON receipt_data.id = r.receipt_id
				JOIN insurance_contract c ON c.id = receipt_data.contract_id
				WHERE r.receipt_id = ?
				  AND c.customer_id = ?
				ORDER BY r.id DESC
				LIMIT 1
				""";
		return jdbcTemplate.query(sql, this::mapReview, receiptId, customerId).stream().findFirst();
	}

	@Override
	public ClaimReview create(long receiptId, long managerId, ReviewDecision decision,
	                          Long approvedAmount, String reason) {
		String sql = """
				INSERT INTO claim_review(
				    receipt_id, manager_id, decision, approved_amount, reason
				) VALUES (?, ?, ?, ?, ?)
				""";
		GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
		int rows = jdbcTemplate.update(connection -> {
			PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
			statement.setLong(1, receiptId);
			statement.setLong(2, managerId);
			statement.setString(3, decision.name());
			if (approvedAmount == null) statement.setNull(4, java.sql.Types.BIGINT);
			else statement.setLong(4, approvedAmount);
			statement.setString(5, reason);
			return statement;
		}, keyHolder);

		Number generatedId = keyHolder.getKey();
		if (rows != 1 || generatedId == null) {
			throw new IllegalStateException("생성된 심사 ID를 확인할 수 없습니다.");
		}

		return new ClaimReview(generatedId.longValue(), receiptId, managerId, decision,
				approvedAmount, reason, LocalDateTime.now());
	}

	private ClaimReview mapReview(ResultSet rs, int rowNum) throws SQLException {
		return new ClaimReview(
				rs.getLong("id"), rs.getLong("receipt_id"), rs.getLong("manager_id"),
				ReviewDecision.valueOf(rs.getString("decision")),
				rs.getObject("approved_amount", Long.class), rs.getString("reason"),
				rs.getObject("reviewed_at", LocalDateTime.class)
		);
	}
}
