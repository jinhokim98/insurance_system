package com.example.insurancesystem.reconciliation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public class ReconciliationRepositoryImpl implements ReconciliationRepository {
	private final JdbcTemplate jdbcTemplate;

	public ReconciliationRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	private RowMapper<ReconciliationItem> reconciliationItemRowMapper() {
		return (rs, rowNum) -> new ReconciliationItem(
				ReconciliationType.valueOf(rs.getString("reconciliation_type")),
				rs.getObject("payout_id", Long.class),
				rs.getObject("receipt_id", Long.class),
				rs.getObject("ledger_entry_id", Long.class),
				rs.getObject("reference_id", Long.class),
				rs.getObject("payout_amount", Long.class),
				rs.getObject("ledger_amount", Long.class),
				rs.getObject("ledger_count", Integer.class)
		);
	}

	@Override
	public List<ReconciliationItem> findPayoutsWithoutLedger(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					'PAYOUT_WITHOUT_LEDGER' AS reconciliation_type,
					p.id AS payout_id,
					p.receipt_id,
					NULL AS reference_id,
					p.amount AS payout_amount,
					NULL AS ledger_entry_id,
					NULL AS ledger_amount,
					0 AS ledger_count
				FROM payout p
					LEFT JOIN ledger_entry l
					ON l.reference_type = 'PAYOUT'
				   AND l.reference_id = p.id
				WHERE p.paid_at >= ?
				  AND p.paid_at < ?
				  AND l.id IS NULL
				""";

		return jdbcTemplate.query(
				sql,
				reconciliationItemRowMapper(),
				startAt,
				endAt
		);
	}

	@Override
	public List<ReconciliationItem> findLedgersWithoutPayout(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					'LEDGER_WITHOUT_PAYOUT' AS reconciliation_type,
					NULL AS payout_id,
					NULL AS receipt_id,
					l.id AS ledger_entry_id,
					l.reference_id,
					NULL AS payout_amount,
					l.amount AS ledger_amount,
					NULL AS ledger_count
				FROM ledger_entry l
				LEFT JOIN payout p
					ON l.reference_type = 'PAYOUT'
				   AND l.reference_id = p.id
				WHERE l.reference_type = 'PAYOUT'
				  AND l.created_at >= ?
				  AND l.created_at < ?
				  AND p.id IS NULL
				""";

		return jdbcTemplate.query(
				sql,
				reconciliationItemRowMapper(),
				startAt,
				endAt
		);
	}

	@Override
	public List<ReconciliationItem> findPayoutsWithDuplicatedLedger(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					'DUPLICATED_LEDGER' AS reconciliation_type,
					p.id AS payout_id,
					p.receipt_id,
					NULL AS ledger_entry_id,
					p.id AS reference_id,
					p.amount AS payout_amount,
					NULL AS ledger_amount,
					COUNT(l.id) AS ledger_count
				FROM payout p
				LEFT JOIN ledger_entry l
					ON l.reference_type = 'PAYOUT'
				   AND l.reference_id = p.id
				WHERE p.paid_at >= ?
				  AND p.paid_at < ?
				GROUP BY p.id, p.receipt_id, p.amount
				HAVING COUNT(l.id) > 1
				""";

		return jdbcTemplate.query(
				sql,
				reconciliationItemRowMapper(),
				startAt,
				endAt
		);
	}

	// 지급 금액과 원장 금액 불일치
	@Override
	public List<ReconciliationItem> findPayoutsWithAmountMismatch(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					'PAYOUT_AMOUNT_MISMATCH' AS reconciliation_type,
					p.id AS payout_id,
					p.receipt_id,
					l.id AS ledger_entry_id,
					l.reference_id,
					p.amount AS payout_amount,
					l.amount AS ledger_amount,
					NULL AS ledger_count
				FROM payout p
				JOIN ledger_entry l
					ON l.reference_type = 'PAYOUT'
				   AND l.reference_id = p.id
				WHERE p.paid_at >= ?
				  AND p.paid_at < ?
				  AND p.amount <> l.amount
				""";

		return jdbcTemplate.query(
				sql,
				reconciliationItemRowMapper(),
				startAt,
				endAt
		);
	}

	// 승인 금액과 지급 금액 불일치
	@Override
	public List<ReconciliationItem> findPayoutsWithApprovedAmountMismatch(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					'APPROVED_AMOUNT_MISMATCH' AS reconciliation_type,
					p.id AS payout_id,
					r.id AS receipt_id,
					NULL AS ledger_entry_id,
					NULL AS reference_id,
					p.amount AS payout_amount,
					cr.approved_amount AS ledger_amount,
					NULL AS ledger_count
				FROM payout p
				JOIN receipt r ON r.id = p.receipt_id
				JOIN claim_review cr ON cr.receipt_id = r.id
				WHERE cr.decision = 'APPROVED'
				  AND p.paid_at >= ?
				  AND p.paid_at < ?
				  AND cr.approved_amount <> p.amount
				""";

		return jdbcTemplate.query(
				sql,
				reconciliationItemRowMapper(),
				startAt,
				endAt
		);
	}

	// 청구 금액 초과 지급
	@Override
	public List<ReconciliationItem> findOverpaidPayouts(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					'OVERPAID_PAYOUT' AS reconciliation_type,
					p.id AS payout_id,
					r.id AS receipt_id,
					NULL AS ledger_entry_id,
					NULL AS reference_id,
					p.amount AS payout_amount,
					cr.approved_amount AS ledger_amount,
					NULL AS ledger_count
				FROM payout p
				JOIN receipt r ON r.id = p.receipt_id
				JOIN claim_review cr ON cr.receipt_id = r.id
				WHERE cr.decision = 'APPROVED'
				  AND p.paid_at >= ?
				  AND p.paid_at < ?
				  AND r.bill_amount < p.amount
				""";

		return jdbcTemplate.query(
				sql,
				reconciliationItemRowMapper(),
				startAt,
				endAt
		);
	}

	@Override
	public List<ReconciliationItem> findCompletedReceiptsWithoutPayout(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					'COMPLETED_RECEIPT_WITHOUT_PAYOUT' AS reconciliation_type,
					NULL AS payout_id,
					r.id AS receipt_id,
					NULL AS ledger_entry_id,
					NULL AS reference_id,
					NULL AS payout_amount,
					NULL AS ledger_amount,
					NULL AS ledger_count
				FROM receipt r
				LEFT JOIN payout p ON p.receipt_id = r.id
				WHERE r.receipt_status = 'PAYMENT_COMPLETED'
				  AND p.id IS NULL
				  AND r.crash_time >= ?
				  AND r.crash_time < ?
				""";

		return jdbcTemplate.query(sql, reconciliationItemRowMapper(), startAt, endAt);
	}

	@Override
	public List<ReconciliationItem> findPayoutsWithoutCompletedReceipt(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					'PAYOUT_WITHOUT_COMPLETED_RECEIPT' AS reconciliation_type,
					p.id AS payout_id,
					r.id AS receipt_id,
					NULL AS ledger_entry_id,
					NULL AS reference_id,
					p.amount AS payout_amount,
					NULL AS ledger_amount,
					NULL AS ledger_count
				FROM payout p
				JOIN receipt r ON r.id = p.receipt_id
				WHERE r.receipt_status <> 'PAYMENT_COMPLETED'
				  AND p.paid_at >= ?
				  AND p.paid_at < ?
				""";

		return jdbcTemplate.query(sql, reconciliationItemRowMapper(), startAt, endAt);
	}

	@Override
	public List<ReconciliationItem> findPayoutsBeforeApproval(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					'PAYOUT_BEFORE_APPROVAL' AS reconciliation_type,
					p.id AS payout_id,
					r.id AS receipt_id,
					NULL AS ledger_entry_id,
					NULL AS reference_id,
					p.amount AS payout_amount,
					cr.approved_amount AS ledger_amount,
					NULL AS ledger_count
				FROM payout p
				JOIN receipt r ON r.id = p.receipt_id
				LEFT JOIN claim_review cr ON cr.receipt_id = r.id
				WHERE p.paid_at >= ?
				  AND p.paid_at < ?
				  AND (cr.id IS NULL OR cr.decision <> 'APPROVED')
				""";

		return jdbcTemplate.query(sql, reconciliationItemRowMapper(), startAt, endAt);
	}

	@Override
	public List<ReconciliationItem> findPayoutsForRejectedReceipts(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					'PAYOUT_FOR_REJECTED_RECEIPT' AS reconciliation_type,
					p.id AS payout_id,
					r.id AS receipt_id,
					NULL AS ledger_entry_id,
					NULL AS reference_id,
					p.amount AS payout_amount,
					cr.approved_amount AS ledger_amount,
					NULL AS ledger_count
				FROM payout p
				JOIN receipt r ON r.id = p.receipt_id
				JOIN claim_review cr ON cr.receipt_id = r.id
				WHERE cr.decision = 'REJECTED'
				  AND p.paid_at >= ?
				  AND p.paid_at < ?
				""";

		return jdbcTemplate.query(sql, reconciliationItemRowMapper(), startAt, endAt);
	}

	@Override
	public List<ReconciliationItem> findLedgersWithNonPositiveAmount(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					'NON_POSITIVE_LEDGER_AMOUNT' AS reconciliation_type,
					NULL AS payout_id,
					NULL AS receipt_id,
					l.id AS ledger_entry_id,
					l.reference_id,
					NULL AS payout_amount,
					l.amount AS ledger_amount,
					NULL AS ledger_count
				FROM ledger_entry l
				WHERE l.amount <= 0
				  AND l.created_at >= ?
				  AND l.created_at < ?
				""";

		return jdbcTemplate.query(sql, reconciliationItemRowMapper(), startAt, endAt);
	}

	@Override
	public List<ReconciliationItem> findLedgersWithSameAccounts(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					'SAME_LEDGER_ACCOUNTS' AS reconciliation_type,
					NULL AS payout_id,
					NULL AS receipt_id,
					l.id AS ledger_entry_id,
					l.reference_id,
					NULL AS payout_amount,
					l.amount AS ledger_amount,
					NULL AS ledger_count
				FROM ledger_entry l
				WHERE l.debit_account = l.credit_account
				  AND l.created_at >= ?
				  AND l.created_at < ?
				""";

		return jdbcTemplate.query(sql, reconciliationItemRowMapper(), startAt, endAt);
	}

	@Override
	public List<ReconciliationItem> findLedgersWithInvalidReferenceType(LocalDateTime startAt, LocalDateTime endAt) {
		String sql = """
				SELECT
					'INVALID_LEDGER_REFERENCE_TYPE' AS reconciliation_type,
					NULL AS payout_id,
					NULL AS receipt_id,
					l.id AS ledger_entry_id,
					l.reference_id,
					NULL AS payout_amount,
					l.amount AS ledger_amount,
					NULL AS ledger_count
				FROM ledger_entry l
				WHERE l.reference_type NOT IN ('PAYOUT', 'PREMIUM_PAYMENT')
				  AND l.created_at >= ?
				  AND l.created_at < ?
				""";

		return jdbcTemplate.query(sql, reconciliationItemRowMapper(), startAt, endAt);
	}
}
