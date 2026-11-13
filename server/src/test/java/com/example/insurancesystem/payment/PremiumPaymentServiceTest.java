package com.example.insurancesystem.payment;

import com.example.insurancesystem.contract.ContractStatus;
import com.example.insurancesystem.contract.InsuranceContract;
import com.example.insurancesystem.contract.InsuranceContractRepository;
import com.example.insurancesystem.ledger.LedgerEntry;
import com.example.insurancesystem.ledger.LedgerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PremiumPaymentServiceTest {
	@Mock
	private PremiumPaymentRepository premiumPaymentRepository;

	@Mock
	private InsuranceContractRepository contractRepository;

	@Mock
	private LedgerRepository ledgerRepository;

	private PremiumPaymentService service;
	private InsuranceContract contract;

	@BeforeEach
	void setUp() {
		service = new PremiumPaymentService(
				premiumPaymentRepository,
				contractRepository,
				ledgerRepository
		);
		contract = new InsuranceContract(
				10L,
				1L,
				2L,
				LocalDateTime.of(2026, 11, 13, 0, 0),
				LocalDateTime.of(2026, 12, 1, 0, 0),
				LocalDateTime.of(2027, 12, 1, 0, 0),
				"11가1111",
				30_000_000L,
				120_000L,
				ContractStatus.PENDING_PAYMENT
		);
	}

	@Test
	@DisplayName("납부 대기 계약의 보험료를 납부하고 계약을 활성화한다")
	void paysPremiumAndActivatesContract() {
		// given
		PremiumPayment payment = new PremiumPayment(
				20L, 10L, 120_000L, "MOCK", LocalDateTime.now()
		);
		LedgerEntry ledgerEntry = new LedgerEntry(
				30L, "PREMIUM_PAYMENT", 20L,
				"CASH", "PREMIUM_REVENUE", 120_000L, LocalDateTime.now()
		);
		when(contractRepository.findById(10L)).thenReturn(Optional.of(contract));
		when(premiumPaymentRepository.findByContractId(10L)).thenReturn(
				Optional.empty(),
				Optional.of(payment)
		);
		when(premiumPaymentRepository.save(10L, 120_000L, "MOCK")).thenReturn(payment);
		when(ledgerRepository.create(
				"PREMIUM_PAYMENT", 20L, "CASH", "PREMIUM_REVENUE", 120_000L
		)).thenReturn(ledgerEntry);
		when(contractRepository.activate(10L)).thenReturn(1);

		// when
		PremiumPayment result = service.pay(10L);

		// then
		assertThat(result).isSameAs(payment);
		verify(premiumPaymentRepository).save(10L, 120_000L, "MOCK");
		verify(ledgerRepository).create(
				"PREMIUM_PAYMENT", 20L, "CASH", "PREMIUM_REVENUE", 120_000L
		);
		verify(contractRepository).activate(10L);
	}

	@Test
	@DisplayName("이미 납부한 계약은 기존 납부 내역을 반환한다")
	void returnsExistingPayment() {
		// given
		PremiumPayment payment = new PremiumPayment(
				20L, 10L, 120_000L, "MOCK", LocalDateTime.now()
		);
		when(contractRepository.findById(10L)).thenReturn(Optional.of(contract));
		when(premiumPaymentRepository.findByContractId(10L)).thenReturn(Optional.of(payment));

		// when
		PremiumPayment result = service.pay(10L);

		// then
		assertThat(result).isSameAs(payment);
	}

	@Test
	@DisplayName("계약 ID가 유효하지 않으면 보험료를 납부하지 않는다")
	void rejectsInvalidContractId() {
		// given when then
		assertThatThrownBy(() -> service.pay(0L))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(400);
	}

	@Test
	@DisplayName("계약이 존재하지 않으면 보험료를 납부하지 않는다")
	void rejectsMissingContract() {
		// given
		when(contractRepository.findById(10L)).thenReturn(Optional.empty());

		// when then
		assertThatThrownBy(() -> service.pay(10L))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(404);
	}

	@Test
	@DisplayName("활성 계약은 다시 보험료를 납부할 수 없다")
	void rejectsActiveContract() {
		// given
		InsuranceContract activeContract = new InsuranceContract(
				10L, 1L, 2L, contract.getCreatedAt(), contract.getCoverageStartsAt(),
				contract.getCoverageEndsAt(), "11가1111", 30_000_000L, 120_000L,
				ContractStatus.ACTIVE
		);
		when(contractRepository.findById(10L)).thenReturn(Optional.of(activeContract));
		when(premiumPaymentRepository.findByContractId(10L)).thenReturn(Optional.empty());

		// when then
		assertThatThrownBy(() -> service.pay(10L))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(409);
	}

	@Test
	@DisplayName("계약 활성화에 실패하면 보험료 납부를 완료하지 않는다")
	void rejectsWhenContractActivationFails() {
		// given
		PremiumPayment payment = new PremiumPayment(20L, 10L, 120_000L, "MOCK", LocalDateTime.now());
		when(contractRepository.findById(10L)).thenReturn(Optional.of(contract));
		when(premiumPaymentRepository.findByContractId(10L)).thenReturn(Optional.empty());
		when(premiumPaymentRepository.save(10L, 120_000L, "MOCK")).thenReturn(payment);
		when(ledgerRepository.create("PREMIUM_PAYMENT", 20L, "CASH", "PREMIUM_REVENUE", 120_000L))
				.thenReturn(null);
		when(contractRepository.activate(10L)).thenReturn(0);

		// when then
		assertThatThrownBy(() -> service.pay(10L))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(409);
	}
}
