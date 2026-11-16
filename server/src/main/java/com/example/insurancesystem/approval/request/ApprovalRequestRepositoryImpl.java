package com.example.insurancesystem.approval.request;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class ApprovalRequestRepositoryImpl implements ApprovalRequestRepository {
	private final JdbcTemplate jdbcTemplate;

	public ApprovalRequestRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	private ApprovalRequest mapToObject(ResultSet rs, int rowNum) throws SQLException {
		return new ApprovalRequest(
				rs.getLong("id"),
				rs.getLong("receipt_id"),
				rs.getLong("requested_by_manager_id"),
				ApprovalType.valueOf(rs.getString("approval_type")),
				rs.getLong("amount"),
				ApprovalRequestStatus.valueOf(rs.getString("status")),
				rs.getObject("created_at", LocalDateTime.class),
				rs.getObject("completed_at", LocalDateTime.class)
		);
	}

	@Override
	public Optional<ApprovalRequest> findById(long approvalRequestId) {
		String sql = """
				SELECT id, receipt_id, requested_by_manager_id, approval_type,
				       amount, status, created_at, completed_at
				FROM approval_request
				WHERE id = ?
				""";

		return jdbcTemplate.query(sql, this::mapToObject, approvalRequestId).stream().findFirst();
	}

	@Override
	public Optional<ApprovalRequest> findByReceiptIdAndType(long receiptId, ApprovalType approvalType) {
		String sql = """
				SELECT id, receipt_id, requested_by_manager_id, approval_type,
				       amount, status, created_at, completed_at
				FROM approval_request
				WHERE receipt_id = ?
				  AND approval_type = ?
				""";

		return jdbcTemplate.query(sql, this::mapToObject, receiptId, approvalType.name())
				.stream().findFirst();
	}

	@Override
	public List<ApprovalRequest> findByRequestedByManagerId(long managerId) {
		String sql = """
				SELECT id, receipt_id, requested_by_manager_id, approval_type,
				       amount, status, created_at, completed_at
				FROM approval_request
				WHERE requested_by_manager_id = ?
				ORDER BY created_at DESC
				""";

		return jdbcTemplate.query(sql, this::mapToObject, managerId);
	}

	@Override
	public ApprovalRequest create(
			long receiptId,
			long requestedByManagerId,
			ApprovalType approvalType,
			long amount
	) {
		String sql = """
				INSERT INTO approval_request(
				    receipt_id, requested_by_manager_id, approval_type, amount
				) VALUES (?, ?, ?, ?)
				""";

		GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
		int rows = jdbcTemplate.update(connection -> {
			PreparedStatement statement = connection.prepareStatement(
					sql, Statement.RETURN_GENERATED_KEYS
			);
			statement.setLong(1, receiptId);
			statement.setLong(2, requestedByManagerId);
			statement.setString(3, approvalType.name());
			statement.setLong(4, amount);
			return statement;
		}, keyHolder);

		Number generatedId = keyHolder.getKey();
		if (rows != 1 || generatedId == null) {
			throw new IllegalStateException("생성된 결재 요청 ID를 확인할 수 없습니다.");
		}

		LocalDateTime createdAt = LocalDateTime.now();
		return new ApprovalRequest(
				generatedId.longValue(), receiptId, requestedByManagerId,
				approvalType, amount, ApprovalRequestStatus.PENDING,
				createdAt, null
		);
	}

	@Override
	public int updateStatus(
			long approvalRequestId,
			ApprovalRequestStatus status,
			LocalDateTime completedAt
	) {
		String sql = """
				UPDATE approval_request
				SET status = ?, completed_at = ?
				WHERE id = ?
				""";

		return jdbcTemplate.update(sql, status.name(), completedAt, approvalRequestId);
	}
}
