package com.example.insurancesystem.receipt;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class ReceiptRepositoryImpl implements ReceiptRepository {
	private final JdbcTemplate jdbcTemplate;

	public ReceiptRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	private Receipt mapToObject(ResultSet rs, int rowNum) throws SQLException {
		return new Receipt(
				rs.getLong("id"),
				rs.getLong("contract_id"),
				rs.getObject("manager_id", Long.class),
				rs.getObject("crash_time", LocalDateTime.class),
				rs.getString("crash_place"),
				rs.getString("crash_detail"),
				rs.getObject("bill_amount", Long.class),
				ReceiptStatus.valueOf(rs.getString("receipt_status"))
		);
	}

	@Override
	public List<Receipt> findByCustomerId(long customerId) {
		String sql = """
				SELECT r.id, r.contract_id, r.manager_id, r.crash_time, r.crash_place,
				       r.crash_detail, r.bill_amount, r.receipt_status
				FROM receipt r
				JOIN insurance_contract c ON c.id = r.contract_id
				WHERE c.customer_id = ?
				ORDER BY r.id DESC
				""";
		return jdbcTemplate.query(sql, this::mapToObject, customerId);
	}

	@Override
	public List<Receipt> findByManagerId(long managerId) {
		String sql = """
				SELECT id, contract_id, manager_id, crash_time, crash_place,
				       crash_detail, bill_amount, receipt_status
				FROM receipt
				WHERE manager_id = ?
				ORDER BY id DESC
				""";

		return jdbcTemplate.query(sql, this::mapToObject, managerId);
	}

	@Override
	public List<Receipt> findByManagerIdAndStatus(long managerId, ReceiptStatus receiptStatus) {
		String sql = """
				SELECT id, contract_id, manager_id, crash_time, crash_place,
				       crash_detail, bill_amount, receipt_status
				FROM receipt
				WHERE manager_id = ?
				  AND receipt_status = ?
				ORDER BY id DESC
				""";

		return jdbcTemplate.query(sql, this::mapToObject, managerId, receiptStatus.name());
	}

	@Override
	public List<Receipt> findByContractId(long contractId) {
		String sql = """
				SELECT id, contract_id, manager_id, crash_time, crash_place,
				       crash_detail, bill_amount, receipt_status
				FROM receipt
				WHERE contract_id = ?
				ORDER BY id DESC
				""";
		return jdbcTemplate.query(sql, this::mapToObject, contractId);
	}

	@Override
	public int startReview(long receiptId, long managerId) {
		String sql = """
				UPDATE receipt
				SET receipt_status = ?
				WHERE id = ?
				  AND manager_id = ?
				  AND receipt_status = ?
				""";

		return jdbcTemplate.update(
				sql,
				ReceiptStatus.REVIEW_START.name(),
				receiptId,
				managerId,
				ReceiptStatus.RECEIVED.name()
		);
	}

	@Override
	public int updateStatus(long receiptId, long managerId, ReceiptStatus currentStatus, ReceiptStatus nextStatus) {
		String sql = """
				UPDATE receipt
				SET receipt_status = ?
				WHERE id = ?
				  AND manager_id = ?
				  AND receipt_status = ?
				""";

		return jdbcTemplate.update(
				sql,
				nextStatus.name(),
				receiptId,
				managerId,
				currentStatus.name()
		);
	}

	@Override
	public Optional<Receipt> findByIdAndManagerId(long receiptId, long managerId) {
		String sql = """
				SELECT id, contract_id, manager_id, crash_time, crash_place,
				       crash_detail, bill_amount, receipt_status
				FROM receipt
				WHERE manager_id = ? AND id = ?;
				""";

		return jdbcTemplate.query(sql, this::mapToObject, managerId, receiptId).stream().findFirst();
	}

	@Override
	public Optional<Receipt> findByIdAndCustomerId(long receiptId, long customerId) {
		String sql = """
				SELECT r.id, r.contract_id, r.manager_id, r.crash_time,
				       r.crash_place, r.crash_detail, r.bill_amount, r.receipt_status
				FROM receipt r
				JOIN insurance_contract c ON c.id = r.contract_id
				WHERE r.id = ?
				  AND c.customer_id = ?
				""";

		return jdbcTemplate.query(sql, this::mapToObject, receiptId, customerId)
				.stream()
				.findFirst();
	}

	@Override
	public Optional<Receipt> findById(long id) {
		String sql = """
				SELECT id, contract_id, manager_id, crash_time, crash_place, crash_detail, bill_amount, receipt_status
				FROM receipt WHERE id = ?
				""";
		return jdbcTemplate.query(sql, this::mapToObject, id).stream().findFirst();
	}

	@Override
	public Receipt createReceipt(ReceiptRequest request) {
		String sql = """
				INSERT INTO receipt(contract_id, crash_time, crash_place, crash_detail, bill_amount)
				VALUES(?, ?, ?, ?, ?);
				""";

		GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
		int rows = jdbcTemplate.update(connection -> {
			PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
			statement.setLong(1, request.contractId());
			statement.setTimestamp(2, Timestamp.valueOf(request.crashTime()));
			statement.setString(3, request.crashPlace());
			statement.setString(4, request.crashDetail());
			statement.setObject(5, request.billAmount(), Types.BIGINT);
			return statement;
		}, keyHolder);

		Number generatedId = keyHolder.getKey();
		if (rows != 1 || generatedId == null) {
			throw new IllegalStateException("생성된 접수 id를 확인할 수 없습니다.");
		}

		return new Receipt(generatedId.longValue(), request.contractId(), null, request.crashTime(), request.crashPlace(), request.crashDetail(), request.billAmount(), ReceiptStatus.RECEIVED);
	}

	@Override
	public int updateReceipt(long id, ReceiptRequest request) {
		String sql = """
				UPDATE receipt
				SET crash_time = ?, crash_place = ?, crash_detail = ?, bill_amount = ?
				WHERE id = ? AND contract_id = ?
				""";
		return jdbcTemplate.update(sql,
				Timestamp.valueOf(request.crashTime()), request.crashPlace(),
				request.crashDetail(), request.billAmount(), id, request.contractId());
	}

	@Override
	public int deleteReceipt(long id) {
		return jdbcTemplate.update("DELETE FROM receipt WHERE id = ?", id);
	}

	@Override
	public List<Receipt> findByReceiptStatus(ReceiptStatus receiptStatus) {
		String sql = """
				SELECT id, contract_id, manager_id, crash_time, crash_place, crash_detail, bill_amount, receipt_status
				FROM receipt WHERE receipt_status = ? ORDER BY id DESC
				""";

		return jdbcTemplate.query(sql, this::mapToObject, receiptStatus.name());
	}

	@Override
	public int assignReceipt(long receiptId, long managerId) {
		String sql = """
				UPDATE receipt
				           SET manager_id = ?
				            WHERE id = ? AND manager_id IS NULL AND receipt_status = 'RECEIVED'
				""";

		return jdbcTemplate.update(sql, managerId, receiptId);
	}
}
