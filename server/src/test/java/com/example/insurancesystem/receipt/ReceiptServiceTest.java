package com.example.insurancesystem.receipt;

import com.example.insurancesystem.contract.ContractStatus;
import com.example.insurancesystem.contract.InsuranceContract;
import com.example.insurancesystem.contract.InsuranceContractRepository;
import com.example.insurancesystem.manager.Manager;
import com.example.insurancesystem.manager.ManagerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ReceiptServiceTest {
	@Mock ReceiptRepository receiptRepository;
	@Mock InsuranceContractRepository contractRepository;
	@Mock ManagerRepository managerRepository;

	private ReceiptService service;
	private InsuranceContract activeContract;
	private Manager manager;
	private Receipt receipt;

	@BeforeEach
	void setUp() {
		service = new ReceiptServiceImpl(receiptRepository, contractRepository, managerRepository);
		activeContract = new InsuranceContract(
				20L, 1L, 2L,
				LocalDateTime.of(2026, 1, 1, 0, 0),
				LocalDateTime.of(2026, 1, 1, 0, 0),
				LocalDateTime.of(2027, 1, 1, 0, 0),
				"11가1111", 30_000_000L, 120_000L, ContractStatus.ACTIVE
		);
		manager = new Manager(7L, "보상팀");
		receipt = new Receipt(
				10L, 20L, 7L,
				LocalDateTime.of(2026, 6, 1, 10, 0),
				"서울시", "접촉 사고", 1_000_000L, ReceiptStatus.RECEIVED
		);
	}

	@Test
	@DisplayName("활성 계약의 사고를 접수한다")
	void createsReceiptForActiveContract() {
		// given
		ReceiptRequest request = new ReceiptRequest(
				20L, 1L, LocalDateTime.of(2026, 6, 1, 10, 0),
				"서울시", "접촉 사고", 1_000_000L
		);
		when(contractRepository.findById(20L)).thenReturn(Optional.of(activeContract));
		when(receiptRepository.createReceipt(request)).thenReturn(receipt);

		// when
		Receipt result = service.createReceipt(request);

		// then
		assertThat(result).isSameAs(receipt);
		verify(receiptRepository).createReceipt(request);
	}

	@Test
	@DisplayName("고객의 접수 목록을 조회한다")
	void findsReceiptsByCustomer() {
		// given
		when(receiptRepository.findByCustomerId(1L)).thenReturn(List.of(receipt));

		// when
		List<Receipt> result = service.findByCustomerId(1L);

		// then
		assertThat(result).containsExactly(receipt);
	}

	@Test
	@DisplayName("담당자의 접수 목록을 조회한다")
	void findsReceiptsByManager() {
		// given
		when(managerRepository.findById(7L)).thenReturn(Optional.of(manager));
		when(receiptRepository.findByManagerId(7L)).thenReturn(List.of(receipt));

		// when
		List<Receipt> result = service.findByManagerId(7L);

		// then
		assertThat(result).containsExactly(receipt);
	}

	@Test
	@DisplayName("담당자의 심사 대상을 조회한다")
	void findsReviewTargets() {
		// given
		when(managerRepository.findById(7L)).thenReturn(Optional.of(manager));
		when(receiptRepository.findByManagerIdAndStatus(7L, ReceiptStatus.RECEIVED))
				.thenReturn(List.of(receipt));

		// when
		List<Receipt> result = service.findReviewTargets(7L);

		// then
		assertThat(result).containsExactly(receipt);
	}

	@Test
	@DisplayName("접수에 담당자를 배정한다")
	void assignsManager() {
		// given
		Receipt unassignedReceipt = new Receipt(
				10L, 20L, null,
				receipt.getCrashTime(), receipt.getCrashPlace(), receipt.getCrashDetail(),
				receipt.getBillAmount(), ReceiptStatus.RECEIVED
		);
		when(managerRepository.findById(7L)).thenReturn(Optional.of(manager));
		when(receiptRepository.findById(10L)).thenReturn(Optional.of(unassignedReceipt));
		when(receiptRepository.assignManager(10L, 7L)).thenReturn(1);

		// when
		service.assignManager(10L, 7L);

		// then
		verify(receiptRepository).assignManager(10L, 7L);
	}

	@Test
	@DisplayName("담당자가 배정된 접수의 심사를 시작한다")
	void startsReview() {
		// given
		when(managerRepository.findById(7L)).thenReturn(Optional.of(manager));
		when(receiptRepository.findById(10L)).thenReturn(Optional.of(receipt));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(receipt));
		when(receiptRepository.startReview(10L, 7L)).thenReturn(1);

		// when
		service.startReview(10L, 7L);

		// then
		verify(receiptRepository).startReview(10L, 7L);
	}

	@Test
	@DisplayName("활성 상태가 아닌 계약은 사고를 접수할 수 없다")
	void rejectsInactiveContract() {
		// given
		InsuranceContract pending = new InsuranceContract(
				20L, 1L, 2L, activeContract.getCreatedAt(), activeContract.getCoverageStartsAt(),
				activeContract.getCoverageEndsAt(), "11가1111", 30_000_000L, 120_000L,
				ContractStatus.PENDING_PAYMENT
		);
		ReceiptRequest request = new ReceiptRequest(
				20L, 1L, LocalDateTime.of(2026, 6, 1, 10, 0), "서울시", "사고", 1_000_000L
		);
		when(contractRepository.findById(20L)).thenReturn(Optional.of(pending));

		// when then
		assertThatThrownBy(() -> service.createReceipt(request))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(409);
	}

	@Test
	@DisplayName("다른 고객의 계약으로 사고를 접수할 수 없다")
	void rejectsOtherCustomersContract() {
		// given
		ReceiptRequest request = new ReceiptRequest(
				20L, 999L, LocalDateTime.of(2026, 6, 1, 10, 0), "서울시", "사고", 1_000_000L
		);
		when(contractRepository.findById(20L)).thenReturn(Optional.of(activeContract));

		// when then
		assertThatThrownBy(() -> service.createReceipt(request))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(400);
	}

	@Test
	@DisplayName("보장 기간 밖의 사고는 접수할 수 없다")
	void rejectsCrashOutsideCoveragePeriod() {
		// given
		ReceiptRequest request = new ReceiptRequest(
				20L, 1L, LocalDateTime.of(2025, 6, 1, 10, 0), "서울시", "사고", 1_000_000L
		);
		when(contractRepository.findById(20L)).thenReturn(Optional.of(activeContract));

		// when then
		assertThatThrownBy(() -> service.createReceipt(request))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(400);
	}

	@Test
	@DisplayName("미래의 사고 시각은 접수할 수 없다")
	void rejectsFutureCrashTime() {
		// given
		ReceiptRequest request = new ReceiptRequest(
				20L, 1L, LocalDateTime.now().plusDays(1), "서울시", "사고", 1_000_000L
		);

		// when then
		assertThatThrownBy(() -> service.createReceipt(request))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(400);
	}

	@Test
	@DisplayName("사고 장소와 내용이 없으면 접수할 수 없다")
	void rejectsMissingCrashInformation() {
		// given
		ReceiptRequest request = new ReceiptRequest(
				20L, 1L, LocalDateTime.of(2026, 6, 1, 10, 0), "", "", 1_000_000L
		);

		// when then
		assertThatThrownBy(() -> service.createReceipt(request))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(400);
	}

	@Test
	@DisplayName("예상 청구 금액이 음수이면 접수할 수 없다")
	void rejectsNegativeBillAmount() {
		// given
		ReceiptRequest request = new ReceiptRequest(
				20L, 1L, LocalDateTime.of(2026, 6, 1, 10, 0), "서울시", "사고", -1L
		);

		// when then
		assertThatThrownBy(() -> service.createReceipt(request))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(400);
	}

	@Test
	@DisplayName("다른 담당자는 접수의 심사를 시작할 수 없다")
	void rejectsReviewByOtherManager() {
		// given
		when(managerRepository.findById(8L)).thenReturn(Optional.of(new Manager(8L, "보상팀")));
		when(receiptRepository.findById(10L)).thenReturn(Optional.of(receipt));
		when(receiptRepository.findByIdAndManagerId(10L, 8L)).thenReturn(Optional.empty());

		// when then
		assertThatThrownBy(() -> service.startReview(10L, 8L))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(403);
	}
}
