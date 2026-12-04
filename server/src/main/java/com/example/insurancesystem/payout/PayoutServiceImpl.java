package com.example.insurancesystem.payout;

import com.example.insurancesystem.approval.request.ApprovalRequest;
import com.example.insurancesystem.approval.request.ApprovalRequestRepository;
import com.example.insurancesystem.approval.request.ApprovalRequestStatus;
import com.example.insurancesystem.approval.request.ApprovalType;
import com.example.insurancesystem.approval.policy.ApprovalPolicy;
import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import com.example.insurancesystem.manager.ManagerRepository;
import com.example.insurancesystem.ledger.LedgerService;
import com.example.insurancesystem.payout.event.PayoutCompleteEvent;
import com.example.insurancesystem.receipt.Receipt;
import com.example.insurancesystem.receipt.ReceiptRepository;
import com.example.insurancesystem.receipt.ReceiptStatus;
import com.example.insurancesystem.review.ClaimReview;
import com.example.insurancesystem.review.ReviewDecision;
import com.example.insurancesystem.review.ReviewRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class PayoutServiceImpl implements PayoutService {
	private final PayoutRepository payoutRepository;
	private final LedgerService ledgerService;
	private final ReviewRepository reviewRepository;
	private final ReceiptRepository receiptRepository;
	private final ManagerRepository managerRepository;
	private final ApprovalRequestRepository approvalRequestRepository;
	private final ApprovalPolicy approvalPolicy;
	private final ApplicationEventPublisher applicationEventPublisher;

	public PayoutServiceImpl(
			PayoutRepository payoutRepository,
			LedgerService ledgerService,
			ReviewRepository reviewRepository,
			ReceiptRepository receiptRepository,
			ManagerRepository managerRepository,
			ApprovalRequestRepository approvalRequestRepository,
			ApprovalPolicy approvalPolicy,
			ApplicationEventPublisher applicationEventPublisher
	) {
		this.payoutRepository = payoutRepository;
		this.ledgerService = ledgerService;
		this.reviewRepository = reviewRepository;
		this.receiptRepository = receiptRepository;
		this.managerRepository = managerRepository;
		this.approvalRequestRepository = approvalRequestRepository;
		this.approvalPolicy = approvalPolicy;
		this.applicationEventPublisher = applicationEventPublisher;
	}

	@Override
	@Transactional
	public Payout payout(long receiptId, long managerId) {
		if (receiptId <= 0 || managerId <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_REQUEST_ID);
		}

		log.info("payout requested receiptId={} managerId={}", receiptId, managerId);

		managerRepository.findById(managerId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.MANAGER_NOT_FOUND));

		Receipt receipt = receiptRepository.findByIdAndManagerId(receiptId, managerId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.RECEIPT_MANAGER_ACCESS_DENIED));

		ClaimReview review = reviewRepository.findByReceiptId(receiptId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.PAYOUT_REVIEW_NOT_FOUND));
		if (review.getDecision() != ReviewDecision.APPROVED) {
			throw new InsuranceException(ErrorCode.PAYOUT_REQUIRES_APPROVED_REVIEW);
		}

		if (payoutRepository.findByReceiptId(receiptId).isPresent()) {
			throw new InsuranceException(ErrorCode.PAYOUT_ALREADY_EXISTS);
		}

		if (review.getApprovedAmount() == null || review.getApprovedAmount() <= 0) {
			throw new InsuranceException(ErrorCode.PAYOUT_AMOUNT_MISSING);
		}

		if (approvalPolicy.determine(review.getApprovedAmount()).required()) {
			ApprovalRequest approvalRequest = approvalRequestRepository
					.findByReceiptIdAndType(receiptId, ApprovalType.PAYOUT)
					.orElseThrow(() -> new InsuranceException(ErrorCode.APPROVAL_REQUEST_REQUIRED));

			if (approvalRequest.getStatus() != ApprovalRequestStatus.APPROVED) {
				throw new InsuranceException(ErrorCode.APPROVAL_NOT_COMPLETED);
			}
		}

		int updated = receiptRepository.updateStatus(
				receiptId,
				managerId,
				ReceiptStatus.APPROVED,
				ReceiptStatus.PAYMENT_COMPLETED
		);
		if (updated != 1) {
			throw new InsuranceException(ErrorCode.PAYOUT_CONCURRENT_MODIFICATION);
		}

		long amount = review.getApprovedAmount();
		Payout payout = payoutRepository.create(receiptId, amount);
		ledgerService.recordDoubleEntry(
				"PAYOUT",
				payout.getId(),
				"CLAIM_EXPENSE",
				"CASH",
				amount
		);

		applicationEventPublisher.publishEvent(
				new PayoutCompleteEvent(
						payout.getId(),
						receiptId,
						managerId,
						amount
				)
		);

		return payout;
	}
}
