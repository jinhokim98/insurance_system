package com.example.insurancesystem.payment;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class PremiumPaymentRepository {
	private final JdbcTemplate jdbcTemplate;

	public PremiumPaymentRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public Optional<PremiumPayment> findByContractId(long contractId) {
		String sql = """
				SELECT id, contract_id, amount, payment_method, paid_at
				FROM premium_ledger
				WHERE contract_id = ?
				""";

		List<PremiumPayment> payments = jdbcTemplate.query(
				sql,
				(rs, rowNum) -> new PremiumPayment(
						rs.getLong("id"),
						rs.getLong("contract_id"),
						rs.getLong("amount"),
						rs.getString("payment_method"),
						rs.getObject("paid_at", LocalDateTime.class)
				),
				contractId
		);

		return payments.stream().findFirst();
	}

	public PremiumPayment save(long contractId, long premium, String paymentMethod) {
		String sql = """
				INSERT INTO premium_ledger
				(contract_id, amount, payment_method, paid_at)
				VALUES (?, ?, ?, CURRENT_TIMESTAMP);
				""";

		GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

		int rows = jdbcTemplate.update(connection -> {
			java.sql.PreparedStatement statement = connection.prepareStatement(
					sql,
					java.sql.Statement.RETURN_GENERATED_KEYS
			);
			statement.setLong(1, contractId);
			statement.setLong(2, premium);
			statement.setString(3, paymentMethod);
			return statement;
		}, keyHolder);

		Number generatedId = keyHolder.getKey();
		if (rows != 1 || generatedId == null) {
			throw new IllegalStateException("생성된 보험료 납부 ID를 확인할 수 없습니다.");
		}

		return new PremiumPayment(
				generatedId.longValue(),
				contractId,
				premium,
				paymentMethod,
				java.time.LocalDateTime.now()
		);
	}

}
