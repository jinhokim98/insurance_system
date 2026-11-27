package com.example.insurancesystem.review;

import com.example.insurancesystem.manager.ManagerRepository;
import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import com.example.insurancesystem.receipt.Receipt;
import com.example.insurancesystem.receipt.ReceiptRepository;
import com.example.insurancesystem.receipt.ReceiptStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class ReviewServiceImpl implements ReviewService {
	private final ReviewRepository reviewRepository;
	private final ReceiptRepository receiptRepository;
	private final ManagerRepository managerRepository;

	public ReviewServiceImpl(ReviewRepository reviewRepository, ReceiptRepository receiptRepository,
	                         ManagerRepository managerRepository) {
		this.reviewRepository = reviewRepository;
		this.receiptRepository = receiptRepository;
		this.managerRepository = managerRepository;
	}

	@Override
	@Transactional
	public void approve(long receiptId, long managerId, long approvedAmount, String reason) {
		completeReview(receiptId, managerId, ReviewDecision.APPROVED, approvedAmount, reason);
	}

	@Override
	@Transactional
	public void reject(long receiptId, long managerId, String reason) {
		completeReview(receiptId, managerId, ReviewDecision.REJECTED, null, reason);
	}

	@Override
	public Optional<ClaimReview> findByCustomer(long customerId, long receiptId) {
		if (customerId <= 0 || receiptId <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_CUSTOMER_AND_CONTRACT_ID);
		}
		return reviewRepository.findByReceiptIdAndCustomerId(receiptId, customerId);
	}

	private void completeReview(long receiptId, long managerId, ReviewDecision decision,
	                           Long approvedAmount, String reason) {
		if (receiptId <= 0 || managerId <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_REQUEST_ID);
		}
		managerRepository.findById(managerId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.MANAGER_NOT_FOUND));

		Receipt receipt = receiptRepository.findByIdAndManagerId(receiptId, managerId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.RECEIPT_MANAGER_ACCESS_DENIED));
		if (receipt.getReceiptStatus() != ReceiptStatus.REVIEW_START) {
			throw new InsuranceException(ErrorCode.REVIEW_NOT_IN_PROGRESS);
		}
		if (reviewRepository.findByReceiptId(receiptId).isPresent()) {
			throw new InsuranceException(ErrorCode.REVIEW_ALREADY_EXISTS);
		}
		if (decision == ReviewDecision.APPROVED && (approvedAmount == null || approvedAmount <= 0)) {
			throw new InsuranceException(ErrorCode.INVALID_APPROVED_AMOUNT);
		}
		if (decision == ReviewDecision.REJECTED && (reason == null || reason.isBlank())) {
			throw new InsuranceException(ErrorCode.MISSING_REJECTION_REASON);
		}
		if (decision == ReviewDecision.APPROVED && receipt.getBillAmount() != null
				&& approvedAmount > receipt.getBillAmount()) {
			throw new InsuranceException(ErrorCode.APPROVED_AMOUNT_EXCEEDS_BILL_AMOUNT);
		}

		ReceiptStatus nextStatus = decision == ReviewDecision.APPROVED
				? ReceiptStatus.APPROVED : ReceiptStatus.REJECTED;
		if (receiptRepository.updateStatus(receiptId, managerId, ReceiptStatus.REVIEW_START, nextStatus) != 1) {
			throw new InsuranceException(ErrorCode.REVIEW_CONCURRENT_MODIFICATION);
		}
		reviewRepository.create(receiptId, managerId, decision, approvedAmount, reason);
	}
}
