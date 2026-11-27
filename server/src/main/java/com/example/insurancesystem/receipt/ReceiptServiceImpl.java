package com.example.insurancesystem.receipt;

import com.example.insurancesystem.contract.ContractStatus;
import com.example.insurancesystem.contract.InsuranceContract;
import com.example.insurancesystem.contract.InsuranceContractRepository;
import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import com.example.insurancesystem.manager.Manager;
import com.example.insurancesystem.manager.ManagerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Service
public class ReceiptServiceImpl implements ReceiptService {
	private final ReceiptRepository receiptRepository;
	private final InsuranceContractRepository insuranceContractRepository;
	private final ManagerRepository managerRepository;

	public ReceiptServiceImpl(ReceiptRepository receiptRepository, InsuranceContractRepository insuranceContractRepository, ManagerRepository managerRepository) {
		this.receiptRepository = receiptRepository;
		this.insuranceContractRepository = insuranceContractRepository;
		this.managerRepository = managerRepository;
	}

	@Override
	public List<Receipt> findByStatus(ReceiptStatus status) {
		if (status == null) {
			throw new InsuranceException(ErrorCode.INVALID_RECEIPT_STATUS);
		}
		return receiptRepository.findByStatus(status);
	}

	@Override
	public Receipt createReceipt(ReceiptRequest request) {
		// 입력값 검증
		if (request.customerId() <= 0 || request.contractId() <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_CUSTOMER_AND_CONTRACT_ID);
		}
		if (request.crashTime() == null || request.crashTime().isAfter(LocalDateTime.now(ZoneId.of("Asia/Seoul")))) {
			throw new InsuranceException(ErrorCode.INVALID_CRASH_TIME);
		}
		if (request.crashPlace() == null || request.crashPlace().isBlank()
				|| request.crashDetail() == null || request.crashDetail().isBlank()) {
			throw new InsuranceException(ErrorCode.MISSING_CRASH_INFORMATION);
		}
		if (request.billAmount() != null && request.billAmount() < 0) {
			throw new InsuranceException(ErrorCode.NEGATIVE_BILL_AMOUNT);
		}

		// 계약 조회
		InsuranceContract contract = insuranceContractRepository.findById(request.contractId())
				.orElseThrow(() -> new InsuranceException(ErrorCode.CONTRACT_NOT_FOUND));

		if (contract.getCustomerId() != request.customerId()) {
			throw new InsuranceException(ErrorCode.RECEIPT_CUSTOMER_MISMATCH);
		}
		if (contract.getCoverageStartsAt() == null || contract.getCoverageEndsAt() == null
				|| request.crashTime().isBefore(contract.getCoverageStartsAt())
				|| request.crashTime().isAfter(contract.getCoverageEndsAt())) {
			throw new InsuranceException(ErrorCode.CRASH_OUTSIDE_COVERAGE_PERIOD);
		}

		// 납부 완료 상태 확인
		if (contract.getStatus() != ContractStatus.ACTIVE) {
			throw new InsuranceException(ErrorCode.CONTRACT_MUST_BE_ACTIVE_FOR_RECEIPT);
		}

		return receiptRepository.createReceipt(request);
	}

	@Override
	public Optional<Receipt> findById(long receiptId) {
		if (receiptId <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_RECEIPT_ID);
		}

		return receiptRepository.findById(receiptId);
	}

	@Override
	public List<Receipt> findByCustomerId(long customerId) {
		if (customerId <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_CUSTOMER_ID);
		}
		return receiptRepository.findByCustomerId(customerId);
	}

	@Override
	public List<Receipt> findByManagerId(long managerId) {
		validateManagerId(managerId);
		validateManager(managerId);
		return receiptRepository.findByManagerId(managerId);
	}

	@Override
	public List<Receipt> findReviewTargets(long managerId) {
		validateManagerId(managerId);
		validateManager(managerId);
		return receiptRepository.findByManagerIdAndStatus(managerId, ReceiptStatus.RECEIVED);
	}

	@Override
	@Transactional
	public void startReview(long receiptId, long managerId) {
		validateManagerId(managerId);
		validateManager(managerId);
		validateReceipt(receiptId);
		Receipt receipt = receiptRepository.findByIdAndManagerId(receiptId, managerId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.RECEIPT_MANAGER_ACCESS_DENIED));
		if (receipt.getReceiptStatus() != ReceiptStatus.RECEIVED) {
			throw new InsuranceException(ErrorCode.RECEIPT_REVIEW_NOT_STARTABLE);
		}

		if (receiptRepository.startReview(receiptId, managerId) != 1) {
			throw new InsuranceException(ErrorCode.RECEIPT_CONCURRENT_MODIFICATION);
		}
	}

	private void validateManagerId(long managerId) {
		if (managerId <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_MANAGER_ID);
		}
	}

	private Manager validateManager(Long managerId) {
		return managerRepository
				.findById(managerId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.MANAGER_NOT_FOUND));
	}

	private Receipt validateReceipt(Long receiptId) {
		return receiptRepository
				.findById(receiptId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.RECEIPT_NOT_FOUND));
	}

	@Override
	@Transactional
	public void assignManager(long receiptId, long managerId) {
		if (receiptId <= 0 || managerId <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_REQUEST_ID);
		}

		Manager manager = validateManager(managerId);
		Receipt receipt = validateReceipt(receiptId);
		try {
			receipt.assignManager(manager.getId());
		} catch (IllegalStateException exception) {
			throw new InsuranceException(ErrorCode.RECEIPT_ASSIGNMENT_CONFLICT);
		}

		if (receiptRepository.assignManager(receipt.getId(), receipt.getManagerId()) != 1) {
			throw new InsuranceException(ErrorCode.RECEIPT_ASSIGNMENT_CONCURRENT_MODIFICATION);
		}
	}


}
