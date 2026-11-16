package com.example.insurancesystem.review;

import com.example.insurancesystem.manager.Manager;
import com.example.insurancesystem.manager.ManagerRepository;
import com.example.insurancesystem.receipt.Receipt;
import com.example.insurancesystem.receipt.ReceiptRepository;
import com.example.insurancesystem.receipt.ReceiptStatus;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {
	@Mock ReviewRepository reviewRepository;
	@Mock ReceiptRepository receiptRepository;
	@Mock ManagerRepository managerRepository;

	private ReviewService service;
	private Receipt receipt;
	private Manager manager;

	@BeforeEach
	void setUp() {
		service = new ReviewServiceImpl(reviewRepository, receiptRepository, managerRepository);
		manager = new Manager(7L, "보상팀");
		receipt = new Receipt(
				10L, 20L, 7L,
				LocalDateTime.of(2026, 11, 10, 10, 0),
				"서울시",
				"접촉 사고",
				1_000_000L,
				ReceiptStatus.REVIEW_START
		);
	}

	@Test
	@DisplayName("심사 중인 접수를 승인하고 승인 금액을 저장한다")
	void approvesReceipt() {
		// given
		ClaimReview review = new ClaimReview(
				30L, 10L, 7L, ReviewDecision.APPROVED,
				800_000L, "보장 범위 내 승인", LocalDateTime.now()
		);
		when(managerRepository.findById(7L)).thenReturn(Optional.of(manager));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(receipt));
		when(reviewRepository.findByReceiptId(10L)).thenReturn(Optional.empty());
		when(reviewRepository.create(10L, 7L, ReviewDecision.APPROVED, 800_000L, "보장 범위 내 승인"))
				.thenReturn(review);

		when(receiptRepository.updateStatus(10L, 7L, ReceiptStatus.REVIEW_START, ReceiptStatus.APPROVED)).thenReturn(1);

		// when
		service.approve(10L, 7L, 800_000L, "보장 범위 내 승인");

		// then
		verify(reviewRepository).create(
				10L, 7L, ReviewDecision.APPROVED, 800_000L, "보장 범위 내 승인"
		);
	}

	@Test
	@DisplayName("심사 중인 접수를 거절하고 거절 사유를 저장한다")
	void rejectsReceipt() {
		// given
		ClaimReview review = new ClaimReview(
				31L, 10L, 7L, ReviewDecision.REJECTED,
				null, "보장 대상이 아님", LocalDateTime.now()
		);
		when(managerRepository.findById(7L)).thenReturn(Optional.of(manager));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(receipt));
		when(reviewRepository.findByReceiptId(10L)).thenReturn(Optional.empty());
		when(reviewRepository.create(10L, 7L, ReviewDecision.REJECTED, null, "보장 대상이 아님"))
				.thenReturn(review);

		when(receiptRepository.updateStatus(10L, 7L, ReceiptStatus.REVIEW_START, ReceiptStatus.REJECTED)).thenReturn(1);

		// when
		service.reject(10L, 7L, "보장 대상이 아님");

		// then
		verify(reviewRepository).create(
				10L, 7L, ReviewDecision.REJECTED, null, "보장 대상이 아님"
		);
	}

	@Test
	@DisplayName("고객은 자신의 심사 결과를 조회한다")
	void findsReviewForCustomer() {
		// given
		ClaimReview review = new ClaimReview(
				30L, 10L, 7L, ReviewDecision.APPROVED,
				800_000L, "승인", LocalDateTime.now()
		);
		when(reviewRepository.findByReceiptIdAndCustomerId(10L, 1L))
				.thenReturn(Optional.of(review));

		// when
		Optional<ClaimReview> result = service.findByCustomer(1L, 10L);

		// then
		assertThat(result).containsSame(review);
	}

	@Test
	@DisplayName("존재하지 않는 담당자는 심사 결과를 저장할 수 없다")
	void rejectsMissingManager() {
		// given
		when(managerRepository.findById(7L)).thenReturn(Optional.empty());

		// when then
		assertThatThrownBy(() -> service.approve(10L, 7L, 800_000L, "승인"))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(404);
	}

	@Test
	@DisplayName("다른 담당자에게 배정된 접수는 심사할 수 없다")
	void rejectsReceiptAssignedToOtherManager() {
		// given
		when(managerRepository.findById(7L)).thenReturn(Optional.of(manager));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.empty());

		// when then
		assertThatThrownBy(() -> service.approve(10L, 7L, 800_000L, "승인"))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(403);
	}

	@Test
	@DisplayName("심사 중이 아닌 접수는 승인할 수 없다")
	void rejectsReceiptNotUnderReview() {
		// given
		Receipt received = new Receipt(
				10L, 20L, 7L, receipt.getCrashTime(), receipt.getCrashPlace(),
				receipt.getCrashDetail(), receipt.getBillAmount(), ReceiptStatus.RECEIVED
		);
		when(managerRepository.findById(7L)).thenReturn(Optional.of(manager));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(received));

		// when then
		assertThatThrownBy(() -> service.approve(10L, 7L, 800_000L, "승인"))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(409);
	}

	@Test
	@DisplayName("승인 금액이 청구 금액을 초과하면 승인할 수 없다")
	void rejectsApprovalAmountOverBillAmount() {
		// given
		when(managerRepository.findById(7L)).thenReturn(Optional.of(manager));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(receipt));
		when(reviewRepository.findByReceiptId(10L)).thenReturn(Optional.empty());

		// when then
		assertThatThrownBy(() -> service.approve(10L, 7L, 1_000_001L, "승인"))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(400);
	}

	@Test
	@DisplayName("거절 사유가 없으면 거절할 수 없다")
	void rejectsWithoutReason() {
		// given
		when(managerRepository.findById(7L)).thenReturn(Optional.of(manager));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(receipt));
		when(reviewRepository.findByReceiptId(10L)).thenReturn(Optional.empty());

		// when then
		assertThatThrownBy(() -> service.reject(10L, 7L, " "))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(400);
	}

	@Test
	@DisplayName("이미 심사 결과가 있으면 다시 심사할 수 없다")
	void rejectsDuplicateReview() {
		// given
		ClaimReview existingReview = new ClaimReview(
				30L, 10L, 7L, ReviewDecision.APPROVED,
				800_000L, "기존 승인", LocalDateTime.now()
		);
		when(managerRepository.findById(7L)).thenReturn(Optional.of(manager));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(receipt));
		when(reviewRepository.findByReceiptId(10L)).thenReturn(Optional.of(existingReview));

		// when then
		assertThatThrownBy(() -> service.approve(10L, 7L, 800_000L, "재승인"))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(409);
	}
	@Test
	void doesNotCreateReviewWhenStatusChangedConcurrently() {
		when(managerRepository.findById(7L)).thenReturn(Optional.of(manager));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(receipt));
		when(reviewRepository.findByReceiptId(10L)).thenReturn(Optional.empty());
		when(receiptRepository.updateStatus(10L, 7L, ReceiptStatus.REVIEW_START, ReceiptStatus.APPROVED)).thenReturn(0);
		assertThatThrownBy(() -> service.approve(10L, 7L, 800_000L, "승인"))
				.isInstanceOf(ResponseStatusException.class).extracting("statusCode.value").isEqualTo(409);
		verify(reviewRepository, never()).create(anyLong(), anyLong(), any(), any(), any());
	}

}
