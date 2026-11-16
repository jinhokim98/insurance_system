package com.example.insurancesystem.payout;

import com.example.insurancesystem.ledger.LedgerEntry;
import com.example.insurancesystem.ledger.LedgerRepository;
import com.example.insurancesystem.approval.policy.ApprovalPolicy;
import com.example.insurancesystem.approval.request.ApprovalRequest;
import com.example.insurancesystem.approval.request.ApprovalRequestRepository;
import com.example.insurancesystem.approval.request.ApprovalRequestStatus;
import com.example.insurancesystem.approval.request.ApprovalType;
import com.example.insurancesystem.approval.policy.ApprovalRequirement;
import com.example.insurancesystem.manager.Manager;
import com.example.insurancesystem.manager.ManagerRepository;
import com.example.insurancesystem.receipt.Receipt;
import com.example.insurancesystem.receipt.ReceiptRepository;
import com.example.insurancesystem.receipt.ReceiptStatus;
import com.example.insurancesystem.review.ClaimReview;
import com.example.insurancesystem.review.ReviewDecision;
import com.example.insurancesystem.review.ReviewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PayoutServiceTest {
	@Mock PayoutRepository payoutRepository;
	@Mock LedgerRepository ledgerRepository;
	@Mock ReviewRepository reviewRepository;
	@Mock ReceiptRepository receiptRepository;
	@Mock ManagerRepository managerRepository;
	@Mock ApprovalRequestRepository approvalRequestRepository;
	@Mock ApprovalPolicy approvalPolicy;

	private PayoutService service;
	private Receipt receipt;
	private ClaimReview review;

	@BeforeEach
	void setUp() {
		service = new PayoutServiceImpl(
				payoutRepository, ledgerRepository, reviewRepository,
				receiptRepository, managerRepository,
				approvalRequestRepository, approvalPolicy
		);
		receipt = new Receipt(
				10L, 20L, 7L,
				LocalDateTime.of(2026, 11, 10, 10, 0),
				"서울시",
				"접촉 사고",
				1_000_000L,
				ReceiptStatus.APPROVED
		);
		review = new ClaimReview(
				30L, 10L, 7L, ReviewDecision.APPROVED,
				800_000L, "승인", LocalDateTime.now()
		);
	}

	@Test
	@DisplayName("승인된 심사 결과를 지급하고 원장을 기록한다")
	void paysApprovedReview() {
		// given
		Payout payout = new Payout(40L, 10L, 800_000L, LocalDateTime.now());
		when(managerRepository.findById(7L)).thenReturn(Optional.of(new Manager(7L, "보상팀")));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(receipt));
		when(reviewRepository.findByReceiptId(10L)).thenReturn(Optional.of(review));
		when(approvalPolicy.determine(800_000L))
				.thenReturn(new ApprovalRequirement(false, List.of()));
		when(payoutRepository.findByReceiptId(10L)).thenReturn(Optional.empty());
		when(payoutRepository.create(10L, 800_000L)).thenReturn(payout);
		when(ledgerRepository.create(
				"PAYOUT", 40L, "INSURANCE_EXPENSE", "CASH", 800_000L
		)).thenReturn(new LedgerEntry(
				50L, "PAYOUT", 40L, "INSURANCE_EXPENSE", "CASH", 800_000L, LocalDateTime.now()
		));
		when(receiptRepository.updateStatus(
				10L, 7L, ReceiptStatus.APPROVED, ReceiptStatus.PAYMENT_COMPLETED
		)).thenReturn(1);

		// when
		Payout result = service.payout(10L, 7L);

		// then
		assertThat(result).isSameAs(payout);
		verify(payoutRepository).create(10L, 800_000L);
		verify(ledgerRepository).create(
				"PAYOUT", 40L, "INSURANCE_EXPENSE", "CASH", 800_000L
		);
		verify(receiptRepository).updateStatus(
				10L, 7L, ReceiptStatus.APPROVED, ReceiptStatus.PAYMENT_COMPLETED
		);
	}

	@Test
	@DisplayName("거절된 심사 결과는 지급할 수 없다")
	void rejectsRejectedReview() {
		// given
		ClaimReview rejected = new ClaimReview(
				30L, 10L, 7L, ReviewDecision.REJECTED, null, "거절", LocalDateTime.now()
		);
		when(managerRepository.findById(7L)).thenReturn(Optional.of(new Manager(7L, "보상팀")));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(receipt));
		when(reviewRepository.findByReceiptId(10L)).thenReturn(Optional.of(rejected));

		// when then
		assertThatThrownBy(() -> service.payout(10L, 7L))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(409);
	}

	@Test
	@DisplayName("심사 결과가 없으면 지급할 수 없다")
	void rejectsMissingReview() {
		// given
		when(managerRepository.findById(7L)).thenReturn(Optional.of(new Manager(7L, "보상팀")));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(receipt));
		when(reviewRepository.findByReceiptId(10L)).thenReturn(Optional.empty());

		// when then
		assertThatThrownBy(() -> service.payout(10L, 7L))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(409);
	}

	@Test
	@DisplayName("이미 지급된 접수는 다시 지급할 수 없다")
	void rejectsDuplicatePayout() {
		// given
		when(managerRepository.findById(7L)).thenReturn(Optional.of(new Manager(7L, "보상팀")));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(receipt));
		when(reviewRepository.findByReceiptId(10L)).thenReturn(Optional.of(review));
		when(payoutRepository.findByReceiptId(10L))
				.thenReturn(Optional.of(new Payout(40L, 10L, 800_000L, LocalDateTime.now())));

		// when then
		assertThatThrownBy(() -> service.payout(10L, 7L))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(409);
	}
	@Test
	void doesNotWritePayoutOrLedgerWhenStatusChangedConcurrently() {
		when(managerRepository.findById(7L)).thenReturn(Optional.of(new Manager(7L, "보상팀")));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(receipt));
		when(reviewRepository.findByReceiptId(10L)).thenReturn(Optional.of(review));
		when(approvalPolicy.determine(800_000L))
				.thenReturn(new ApprovalRequirement(false, List.of()));
		when(payoutRepository.findByReceiptId(10L)).thenReturn(Optional.empty());
		when(receiptRepository.updateStatus(10L, 7L, ReceiptStatus.APPROVED, ReceiptStatus.PAYMENT_COMPLETED)).thenReturn(0);
		assertThatThrownBy(() -> service.payout(10L, 7L))
				.isInstanceOf(ResponseStatusException.class).extracting("statusCode.value").isEqualTo(409);
		verify(payoutRepository, never()).create(10L, 800_000L);
		verifyNoInteractions(ledgerRepository);
	}

	@Test
	@DisplayName("결재가 필요한 금액인데 결재 요청이 없으면 지급할 수 없다")
	void rejectsPayoutWithoutApprovalRequest() {
		// given
		ClaimReview highAmountReview = new ClaimReview(
				30L, 10L, 7L, ReviewDecision.APPROVED,
				2_000_000L, "승인", LocalDateTime.now()
		);
		when(managerRepository.findById(7L)).thenReturn(Optional.of(new Manager(7L, "보상팀")));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(receipt));
		when(reviewRepository.findByReceiptId(10L)).thenReturn(Optional.of(highAmountReview));
		when(payoutRepository.findByReceiptId(10L)).thenReturn(Optional.empty());
		when(approvalPolicy.determine(2_000_000L))
				.thenReturn(new ApprovalRequirement(true, List.of()));
		when(approvalRequestRepository.findByReceiptIdAndType(10L, ApprovalType.PAYOUT))
				.thenReturn(Optional.empty());

		// when then
		assertThatThrownBy(() -> service.payout(10L, 7L))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(409);
		verify(payoutRepository, never()).create(10L, 2_000_000L);
	}

	@Test
	@DisplayName("결재가 완료되지 않은 고액 지급은 처리할 수 없다")
	void rejectsPayoutWhenApprovalIsNotCompleted() {
		// given
		ClaimReview highAmountReview = new ClaimReview(
				30L, 10L, 7L, ReviewDecision.APPROVED,
				2_000_000L, "승인", LocalDateTime.now()
		);
		ApprovalRequest pendingRequest = new ApprovalRequest(
				60L, 10L, 7L, ApprovalType.PAYOUT, 2_000_000L,
				ApprovalRequestStatus.PENDING, LocalDateTime.now(), null
		);
		when(managerRepository.findById(7L)).thenReturn(Optional.of(new Manager(7L, "보상팀")));
		when(receiptRepository.findByIdAndManagerId(10L, 7L)).thenReturn(Optional.of(receipt));
		when(reviewRepository.findByReceiptId(10L)).thenReturn(Optional.of(highAmountReview));
		when(payoutRepository.findByReceiptId(10L)).thenReturn(Optional.empty());
		when(approvalPolicy.determine(2_000_000L))
				.thenReturn(new ApprovalRequirement(true, List.of()));
		when(approvalRequestRepository.findByReceiptIdAndType(10L, ApprovalType.PAYOUT))
				.thenReturn(Optional.of(pendingRequest));

		// when then
		assertThatThrownBy(() -> service.payout(10L, 7L))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value").isEqualTo(409);
		verify(payoutRepository, never()).create(10L, 2_000_000L);
	}

}
