package com.example.insurancesystem.customer.audit;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class CustomerAccessAuditRepositoryImpl implements CustomerAccessAuditRepository {
	private static final String SELECT_AUDITS = """
			SELECT id, occurred_at, actor_username, action, outcome, target_customer_id, request_id, reason
			FROM customer_access_audit
			""";

	private final JdbcTemplate jdbcTemplate;

	public CustomerAccessAuditRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public void save(CustomerAccessAudit audit) {
		String sql = """
				INSERT INTO customer_access_audit (
					actor_username, action, outcome, target_customer_id, request_id, reason
				)
				VALUES (?, ?, ?, ?, ?, ?)
				""";
		jdbcTemplate.update(sql,
				audit.actorUsername(),
				audit.action().name(),
				audit.outcome().name(),
				audit.targetCustomerId(),
				audit.requestId(),
				audit.reason() == null ? null : audit.reason().name());
	}

	@Override
	public List<CustomerAccessAudit> findByPeriod(Instant from, Instant to, Long customerId, String actorUsername,
			int limit, long offset) {
		String sql = SELECT_AUDITS + "WHERE 1 = 1\n";
		List<Object> parameters = new ArrayList<>();
		if (from != null && to != null) {
			sql += "AND occurred_at >= ? AND occurred_at < ?\n";
			parameters.add(Timestamp.from(from));
			parameters.add(Timestamp.from(to));
		}
		if (actorUsername != null) {
			sql += "AND actor_username = ?\n";
			parameters.add(actorUsername);
		}
		if (customerId != null) {
			sql += "AND target_customer_id = ?\n";
			parameters.add(customerId);
		}
		sql += "ORDER BY occurred_at DESC, id DESC LIMIT ? OFFSET ?";
		parameters.add(limit);
		parameters.add(offset);
		return jdbcTemplate.query(sql, this::mapAudit, parameters.toArray());
	}

	@Override
	public Optional<CustomerAccessAudit> findById(long id) {
		return jdbcTemplate.query(SELECT_AUDITS + "WHERE id = ?", this::mapAudit, id)
				.stream().findFirst();
	}

	@Override
	public void deleteAll() {
		jdbcTemplate.update("DELETE FROM customer_access_audit");
	}

	private CustomerAccessAudit mapAudit(ResultSet row, int rowNumber) throws SQLException {
		String reason = row.getString("reason");
		return new CustomerAccessAudit(
				row.getLong("id"),
				row.getTimestamp("occurred_at").toInstant(),
				row.getString("actor_username"),
				CustomerAccessAudit.Action.valueOf(row.getString("action")),
				CustomerAccessAudit.Outcome.valueOf(row.getString("outcome")),
				row.getObject("target_customer_id", Long.class),
				row.getString("request_id"),
				reason == null ? null : CustomerAccessAudit.Reason.valueOf(reason));
	}
}
