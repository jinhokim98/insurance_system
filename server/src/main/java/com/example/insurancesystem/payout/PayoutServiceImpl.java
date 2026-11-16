package com.example.insurancesystem.payout;

import com.example.insurancesystem.approval.request.ApprovalRequest;
import com.example.insurancesystem.approval.request.ApprovalRequestRepository;
import com.example.insurancesystem.approval.request.ApprovalRequestStatus;
import com.example.insurancesystem.approval.request.ApprovalType;
import com.example.insurancesystem.approval.policy.ApprovalPolicy;
import com.example.insurancesystem.manager.ManagerRepository;
import com.example.insurancesystem.ledger.LedgerRepository;
import com.example.insurancesystem.receipt.Receipt;
import com.example.insurancesystem.receipt.ReceiptRepository;
import com.example.insurancesystem.receipt.ReceiptStatus;
import com.example.insurancesystem.review.ClaimReview;
import com.example.insurancesystem.review.ReviewDecision;
import com.example.insurancesystem.review.ReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PayoutServiceImpl implements PayoutService {
	private final PayoutRepository payoutRepository;
	private final LedgerRepository ledgerRepository;
	private final ReviewRepository reviewRepository;
	private final ReceiptRepository receiptRepository;
	private final ManagerRepository managerRepository;
	private final ApprovalRequestRepository approvalRequestRepository;
	private final ApprovalPolicy approvalPolicy;

	public PayoutServiceImpl(
			PayoutRepository payoutRepository,
			LedgerRepository ledgerRepository,
			ReviewRepository reviewRepository,
			ReceiptRepository receiptRepository,
			ManagerRepository managerRepository,
			ApprovalRequestRepository approvalRequestRepository,
			ApprovalPolicy approvalPolicy
	) {
		this.payoutRepository = payoutRepository;
		this.ledgerRepository = ledgerRepository;
		this.reviewRepository = reviewRepository;
		this.receiptRepository = receiptRepository;
		this.managerRepository = managerRepository;
		this.approvalRequestRepository = approvalRequestRepository;
		this.approvalPolicy = approvalPolicy;
	}

	@Override
	@Transactional
	public Payout payout(long receiptId, long managerId) {
		if (receiptId <= 0 || managerId <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID가 유효하지 않습니다.");
		}

		managerRepository.findById(managerId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "매니저가 없습니다."));

		Receipt receipt = receiptRepository.findByIdAndManagerId(receiptId, managerId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.FORBIDDEN,
						"해당 담당자에게 배정된 접수가 아닙니다."
				));

		ClaimReview review = reviewRepository.findByReceiptId(receiptId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.CONFLICT,
						"심사 결과가 없습니다."
				));
		if (review.getDecision() != ReviewDecision.APPROVED) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"승인된 접수만 지급할 수 있습니다."
			);
		}

		if (payoutRepository.findByReceiptId(receiptId).isPresent()) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"이미 지급된 접수입니다."
			);
		}

		if (review.getApprovedAmount() == null || review.getApprovedAmount() <= 0) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"지급할 금액이 없습니다."
			);
		}

		if (approvalPolicy.determine(review.getApprovedAmount()).required()) {
			ApprovalRequest approvalRequest = approvalRequestRepository
					.findByReceiptIdAndType(receiptId, ApprovalType.PAYOUT)
					.orElseThrow(() -> new ResponseStatusException(
							HttpStatus.CONFLICT,
							"결재 요청이 없습니다."
					));

			if (approvalRequest.getStatus() != ApprovalRequestStatus.APPROVED) {
				throw new ResponseStatusException(
						HttpStatus.CONFLICT,
						"결재가 완료되지 않았습니다."
				);
			}
		}

		int updated = receiptRepository.updateStatus(
				receiptId,
				managerId,
				ReceiptStatus.APPROVED,
				ReceiptStatus.PAYMENT_COMPLETED
		);
		if (updated != 1) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"지급 처리 중 접수 상태가 변경되었습니다."
			);
		}

		long amount = review.getApprovedAmount();
		Payout payout = payoutRepository.create(receiptId, amount);
		ledgerRepository.create(
				"PAYOUT",
				payout.getId(),
				"INSURANCE_EXPENSE",
				"CASH",
				amount
		);

		return payout;
	}
}
