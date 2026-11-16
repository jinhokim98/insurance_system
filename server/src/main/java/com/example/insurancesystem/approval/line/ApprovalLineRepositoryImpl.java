package com.example.insurancesystem.approval.line;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class ApprovalLineRepositoryImpl implements ApprovalLineRepository {
	private final JdbcTemplate jdbcTemplate;

	public ApprovalLineRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public ApprovalLine findById(long id) {
		String sql = """
				SELECT id, approval_request_id, manager_id, step_order,
				       status, comment, processed_at
				FROM approval_line
				WHERE id = ?
				""";

		return jdbcTemplate.query(sql, this::mapToObject, id)
				.stream()
				.findFirst()
				.orElseThrow(() -> new IllegalArgumentException("결재선을 찾을 수 없습니다."));
	}

	@Override
	public ApprovalLine create(long approvalRequestId, long managerId, int stepOrder) {
		String sql = """
				INSERT INTO approval_line(
				    approval_request_id, manager_id, step_order
				) VALUES (?, ?, ?)
				""";

		GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
		int rows = jdbcTemplate.update(connection -> {
			PreparedStatement statement = connection.prepareStatement(
					sql,
					Statement.RETURN_GENERATED_KEYS
			);
			statement.setLong(1, approvalRequestId);
			statement.setLong(2, managerId);
			statement.setInt(3, stepOrder);
			return statement;
		}, keyHolder);

		Number generatedId = keyHolder.getKey();
		if (rows != 1 || generatedId == null) {
			throw new IllegalStateException("생성된 결재선 ID를 확인할 수 없습니다.");
		}

		return new ApprovalLine(
				generatedId.longValue(),
				approvalRequestId,
				managerId,
				stepOrder,
				ApprovalLineStatus.PENDING,
				null,
				null
		);
	}

	@Override
	public List<ApprovalLine> findByApprovalRequestId(long approvalRequestId) {
		String sql = """
				SELECT id, approval_request_id, manager_id, step_order,
				       status, comment, processed_at
				FROM approval_line
				WHERE approval_request_id = ?
				ORDER BY step_order ASC
				""";

		return jdbcTemplate.query(sql, this::mapToObject, approvalRequestId);
	}

	@Override
	public List<ApprovalLine> findByManagerIdAndStatus(
			long managerId,
			ApprovalLineStatus status
	) {
		String sql = """
				SELECT id, approval_request_id, manager_id, step_order,
				       status, comment, processed_at
				FROM approval_line
				WHERE manager_id = ?
				  AND status = ?
				ORDER BY id DESC
				""";

		return jdbcTemplate.query(sql, this::mapToObject, managerId, status.name());
	}

	@Override
	public int updateStatus(
			long approvalLineId,
			ApprovalLineStatus currentStatus,
			ApprovalLineStatus nextStatus,
			String comment
	) {
		String sql = """
				UPDATE approval_line
				SET status = ?, comment = ?, processed_at = CURRENT_TIMESTAMP
				WHERE id = ?
				  AND status = ?
				""";

		return jdbcTemplate.update(
				sql,
				nextStatus.name(),
				comment,
				approvalLineId,
				currentStatus.name()
		);
	}

	private ApprovalLine mapToObject(ResultSet rs, int rowNum) throws SQLException {
		return new ApprovalLine(
				rs.getLong("id"),
				rs.getLong("approval_request_id"),
				rs.getLong("manager_id"),
				rs.getInt("step_order"),
				ApprovalLineStatus.valueOf(rs.getString("status")),
				rs.getString("comment"),
				rs.getObject("processed_at", LocalDateTime.class)
		);
	}
}
