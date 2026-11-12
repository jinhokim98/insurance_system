package com.example.insurancesystem.receipt;

import com.example.insurancesystem.contract.ContractStatus;
import com.example.insurancesystem.contract.InsuranceContract;
import com.example.insurancesystem.contract.InsuranceContractRepository;
import com.example.insurancesystem.manager.Manager;
import com.example.insurancesystem.manager.ManagerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Member;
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
	public List<Receipt> findByReceiptStatus(ReceiptStatus receiptStatus) {
		if (receiptStatus == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "접수 상태를 선택해 주세요.");
		}
		return receiptRepository.findByReceiptStatus(receiptStatus);
	}

	@Override
	public Receipt createReceipt(ReceiptRequest request) {
		// 입력값 검증
		if (request.customerId() <= 0 || request.contractId() <= 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "고객과 계약을 선택해 주세요.");
		}
		if (request.crashTime() == null || request.crashTime().isAfter(LocalDateTime.now(ZoneId.of("Asia/Seoul")))) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "사고 시각은 필수이며 미래일 수 없습니다.");
		}
		if (request.crashPlace() == null || request.crashPlace().isBlank()
				|| request.crashDetail() == null || request.crashDetail().isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "사고 장소와 경위를 입력해 주세요.");
		}
		if (request.billAmount() != null && request.billAmount() < 0) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"예상 금액은 음수일 수 없습니다."
			);
		}

		// 계약 조회
		InsuranceContract contract = insuranceContractRepository.findById(request.contractId()).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "계약을 찾을 수 없습니다.")
		);

		if (contract.getCustomerId() != request.customerId()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "선택한 고객의 계약이 아닙니다.");
		}
		if (contract.getCoverageStartsAt() == null || contract.getCoverageEndsAt() == null
				|| request.crashTime().isBefore(contract.getCoverageStartsAt())
				|| request.crashTime().isAfter(contract.getCoverageEndsAt())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "사고 시각이 계약의 보장 기간 안에 있어야 합니다.");
		}

		// 납부 완료 상태 확인
		if (contract.getStatus() != ContractStatus.ACTIVE) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"보험료 납부가 완료된 계약만 접수할 수 있습니다."
			);
		}

		return receiptRepository.createReceipt(request);
	}

	@Override
	public Optional<Receipt> findById(long receiptId) {
		if (receiptId <= 0) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"접수 id가 유효하지 않습니다."
			);
		}

		return receiptRepository.findById(receiptId);
	}

	@Override
	public List<Receipt> findByCustomerId(long customerId) {
		if (customerId <= 0) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"고객 ID가 유효하지 않습니다."
			);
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
	public Optional<Receipt> findReviewResult(long customerId, long receiptId) {
		if (customerId <= 0 || receiptId <= 0) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"고객 ID와 접수 ID가 유효하지 않습니다."
			);
		}

		Optional<Receipt> receipt = receiptRepository.findByIdAndCustomerId(receiptId, customerId);
		if (receipt.isEmpty()) {
			return Optional.empty();
		}

		ReceiptStatus status = receipt.get().getReceiptStatus();
		if (status != ReceiptStatus.APPROVED && status != ReceiptStatus.REJECTED) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"아직 심사가 완료되지 않은 접수입니다."
			);
		}

		return receipt;
	}

	@Override
	@Transactional
	public void startReview(long receiptId, long managerId) {
		validateManagerId(managerId);
		validateManager(managerId);
		validateReceipt(receiptId);
		Receipt receipt = receiptRepository.findByIdAndManagerId(receiptId, managerId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.FORBIDDEN,
						"해당 담당자에게 배정된 접수가 아닙니다."
				));
		if (receipt.getReceiptStatus() != ReceiptStatus.RECEIVED) {
			throw new ResponseStatusException(
						HttpStatus.CONFLICT,
						"심사를 시작할 수 있는 상태가 아닙니다."
			);
		}

		if (receiptRepository.startReview(receiptId, managerId) != 1) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"다른 요청이 접수 상태를 변경했습니다."
			);
		}
	}

	private void validateManagerId(long managerId) {
		if (managerId <= 0) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"담당자 ID가 유효하지 않습니다."
			);
		}
	}

	private Manager validateManager(Long managerId) {
		return managerRepository
				.findById(managerId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "매니저가 없습니다."));
	}

	private Receipt validateReceipt(Long receiptId) {
		return receiptRepository
				.findById(receiptId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "접수가 없습니다."));
	}

	@Override
	@Transactional
	public void assignManager(long receiptId, long managerId) {
		if (receiptId <= 0 || managerId <= 0) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"ID가 유효하지 않습니다."
			);
		}

		Manager manager = validateManager(managerId);
		Receipt receipt = validateReceipt(receiptId);
		try {
			receipt.assignManager(manager.getId());
		} catch (IllegalStateException exception) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
		}

		if (receiptRepository.assignReceipt(receipt.getId(), receipt.getManagerId()) != 1) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "다른 요청이 접수 상태 또는 담당자를 변경했습니다.");
		}
	}

	@Override
	@Transactional
	public void acceptReceipt(long receiptId, long managerId) {
		completeReview(receiptId, managerId, ReceiptStatus.APPROVED);
	}

	@Override
	@Transactional
	public void deniedReceipt(long receiptId, long managerId) {
		completeReview(receiptId, managerId, ReceiptStatus.REJECTED);
	}

	private void completeReview(long receiptId, long managerId, ReceiptStatus nextStatus) {
		validateManagerId(managerId);
		validateManager(managerId);
		validateReceipt(receiptId);

		Receipt receipt = receiptRepository.findByIdAndManagerId(receiptId, managerId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.FORBIDDEN,
						"해당 담당자에게 배정된 접수가 아닙니다."
				));

		if (receipt.getReceiptStatus() != ReceiptStatus.REVIEW_START) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"심사 중인 접수만 승인 또는 거절할 수 있습니다."
			);
		}

		if (receiptRepository.updateStatus(
				receiptId,
				managerId,
				ReceiptStatus.REVIEW_START,
				nextStatus
		) != 1) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"다른 요청이 심사 상태를 변경했습니다."
			);
		}
	}


}
