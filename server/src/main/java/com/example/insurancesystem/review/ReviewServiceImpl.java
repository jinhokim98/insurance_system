package com.example.insurancesystem.review;

import com.example.insurancesystem.manager.ManagerRepository;
import com.example.insurancesystem.receipt.Receipt;
import com.example.insurancesystem.receipt.ReceiptRepository;
import com.example.insurancesystem.receipt.ReceiptStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "고객 ID와 접수 ID가 유효하지 않습니다.");
		}
		return reviewRepository.findByReceiptIdAndCustomerId(receiptId, customerId);
	}

	private void completeReview(long receiptId, long managerId, ReviewDecision decision,
	                           Long approvedAmount, String reason) {
		if (receiptId <= 0 || managerId <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID가 유효하지 않습니다.");
		}
		managerRepository.findById(managerId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "매니저가 없습니다."));

		Receipt receipt = receiptRepository.findByIdAndManagerId(receiptId, managerId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "해당 담당자에게 배정된 접수가 아닙니다."));
		if (receipt.getReceiptStatus() != ReceiptStatus.REVIEW_START) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "심사 중인 접수만 심사 결과를 저장할 수 있습니다.");
		}
		if (reviewRepository.findByReceiptId(receiptId).isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 심사 결과가 존재합니다.");
		}
		if (decision == ReviewDecision.APPROVED && (approvedAmount == null || approvedAmount <= 0)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "승인 금액은 0보다 커야 합니다.");
		}
		if (decision == ReviewDecision.REJECTED && (reason == null || reason.isBlank())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "거절 사유를 입력해 주세요.");
		}
		if (decision == ReviewDecision.APPROVED && receipt.getBillAmount() != null
				&& approvedAmount > receipt.getBillAmount()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "승인 금액은 청구 금액을 초과할 수 없습니다.");
		}

		ReceiptStatus nextStatus = decision == ReviewDecision.APPROVED
				? ReceiptStatus.APPROVED : ReceiptStatus.REJECTED;
		if (receiptRepository.updateStatus(receiptId, managerId, ReceiptStatus.REVIEW_START, nextStatus) != 1) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "심사 처리 중 접수 상태가 변경되었습니다.");
		}
		reviewRepository.create(receiptId, managerId, decision, approvedAmount, reason);
	}
}
