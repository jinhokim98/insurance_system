package com.example.insurancesystem.transaction;

import com.example.insurancesystem.IntegrationTest;
import com.example.insurancesystem.payout.PayoutRepository;
import com.example.insurancesystem.receipt.ReceiptRepository;
import com.example.insurancesystem.receipt.ReceiptStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import com.example.insurancesystem.ledger.LedgerRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PayoutTransactionExperimentTest extends IntegrationTest {
	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PayoutWithoutTransactionExperimentService withoutTransactionService;

	@Autowired
	private PayoutWithTransactionExperimentService withTransactionService;

	@BeforeEach
	void setUp() {
		jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 0");
		jdbcTemplate.execute("TRUNCATE TABLE ledger_entry");
		jdbcTemplate.execute("TRUNCATE TABLE payout");
		jdbcTemplate.execute("TRUNCATE TABLE claim_review");
		jdbcTemplate.execute("TRUNCATE TABLE receipt");
		jdbcTemplate.execute("TRUNCATE TABLE premium_ledger");
		jdbcTemplate.execute("TRUNCATE TABLE insurance_contract");
		jdbcTemplate.execute("TRUNCATE TABLE manager");
		jdbcTemplate.execute("TRUNCATE TABLE insurance_product");
		jdbcTemplate.execute("TRUNCATE TABLE customer");
		jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 1");

		jdbcTemplate.update("""
				INSERT INTO customer(id, name, birth_date, gender, license_issued_date)
				VALUES (1, '트랜잭션 실험 고객', '1990-01-01', 'MALE', '2010-01-01')
				""");
		jdbcTemplate.update("""
				INSERT INTO insurance_product(
					id, name, description, coverage_limit, premium, coverage_period_days
				) VALUES (1, '실험 상품', '트랜잭션 실험용 상품', 20000000, 100000, 365)
				""");
		jdbcTemplate.update("""
				INSERT INTO manager(id, department, title)
				VALUES (1, '자동차 보상팀', 'CLAIMS_ADJUSTER')
				""");
		jdbcTemplate.update("""
				INSERT INTO insurance_contract(
					id, customer_id, product_id, coverage_starts_at,
					coverage_ends_at, vehicle_number, coverage_limit, premium, status
				) VALUES (
					1, 1, 1, '2026-01-01 00:00:00', '2027-01-01 00:00:00',
					'11가1111', 20000000, 100000, 'ACTIVE'
				)
				""");
		jdbcTemplate.update("""
				INSERT INTO receipt(
					id, contract_id, manager_id, crash_time, crash_place,
					crash_detail, bill_amount, receipt_status
				) VALUES (
					1, 1, 1, '2026-11-10 10:00:00', '서울시',
					'트랜잭션 실험 사고', 800000, 'APPROVED'
				)
				""");
	}

	@Test
	@DisplayName("트랜잭션이 없으면 지급과 원장 기록의 원자성이 깨진다")
	void breaksAtomicityWhenLedgerSaveFailsWithoutTransaction() {
		// when
		assertThatThrownBy(() -> withoutTransactionService.payoutWithFailure(1L, 1L, 800_000L))
				.isInstanceOf(RuntimeException.class)
				.hasMessage("원장 저장 직전 강제 예외");

		// then
		String receiptStatus = jdbcTemplate.queryForObject(
				"SELECT receipt_status FROM receipt WHERE id = 1",
				String.class
		);
		Integer payoutCount = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM payout WHERE receipt_id = 1",
				Integer.class
		);
		Integer ledgerCount = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM ledger_entry WHERE reference_type = 'PAYOUT' AND reference_id = 1",
				Integer.class
		);

		assertThat(receiptStatus).isEqualTo(ReceiptStatus.PAYMENT_COMPLETED.name());
		assertThat(payoutCount).isEqualTo(1);
		assertThat(ledgerCount).isZero();
	}

	@Test
	@DisplayName("트랜잭션이 있으면 원장 저장 전 예외 발생 시 지급 작업 전체가 롤백된다")
	void rollsBackEntirePayoutWhenLedgerSaveFailsWithTransaction() {
		// when
		assertThatThrownBy(() -> withTransactionService.payoutWithFailure(1L, 1L, 800_000L))
				.isInstanceOf(RuntimeException.class)
				.hasMessage("원장 저장 직전 강제 예외");

		// then
		String receiptStatus = jdbcTemplate.queryForObject(
				"SELECT receipt_status FROM receipt WHERE id = 1",
				String.class
		);
		Integer payoutCount = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM payout WHERE receipt_id = 1",
				Integer.class
		);
		Integer ledgerCount = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM ledger_entry WHERE reference_type = 'PAYOUT' AND reference_id = 1",
				Integer.class
		);

		assertThat(receiptStatus).isEqualTo(ReceiptStatus.APPROVED.name());
		assertThat(payoutCount).isZero();
		assertThat(ledgerCount).isZero();
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class ExperimentConfiguration {
		@Bean
		PayoutWithoutTransactionExperimentService withoutTransactionService(
				ReceiptRepository receiptRepository,
				PayoutRepository payoutRepository,
				LedgerRepository ledgerRepository
		) {
			return new PayoutWithoutTransactionExperimentService(
					receiptRepository, payoutRepository, ledgerRepository
			);
		}

		@Bean
		PayoutWithTransactionExperimentService withTransactionService(
				ReceiptRepository receiptRepository,
				PayoutRepository payoutRepository,
				LedgerRepository ledgerRepository
		) {
			return new PayoutWithTransactionExperimentService(
					receiptRepository, payoutRepository, ledgerRepository
			);
		}
	}
}
