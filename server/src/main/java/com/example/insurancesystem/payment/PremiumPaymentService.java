package com.example.insurancesystem.payment;

import com.example.insurancesystem.contract.ContractStatus;
import com.example.insurancesystem.contract.InsuranceContract;
import com.example.insurancesystem.contract.InsuranceContractRepository;
import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import com.example.insurancesystem.ledger.LedgerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class PremiumPaymentService {
	private final PremiumPaymentRepository premiumPaymentRepository;
	private final InsuranceContractRepository insuranceContractRepository;
	private final LedgerService ledgerService;

	public PremiumPaymentService(
			PremiumPaymentRepository premiumPaymentRepository,
			InsuranceContractRepository insuranceContractRepository,
			LedgerService ledgerService
	) {
		this.premiumPaymentRepository = premiumPaymentRepository;
		this.insuranceContractRepository = insuranceContractRepository;
		this.ledgerService = ledgerService;
	}

	@Transactional
	public PremiumPayment pay(long contractId) {
		if (contractId <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_CONTRACT_ID);
		}

		InsuranceContract contract = insuranceContractRepository
				.findById(contractId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.CONTRACT_NOT_FOUND));

		// 이미 냈으면 기존 기록 반환
		Optional<PremiumPayment> existingPayment = premiumPaymentRepository.findByContractId(contractId);
		if (existingPayment.isPresent()) {
			return existingPayment.get();
		}

		// 납부 가능한 상태 확인
		if (contract.getStatus() != ContractStatus.PENDING_PAYMENT) {
			throw new InsuranceException(ErrorCode.CONTRACT_NOT_PAYABLE);
		}

		PremiumPayment payment = premiumPaymentRepository.save(
				contractId,
				contract.getPremium(),
				"MOCK"
		);

		ledgerService.recordDoubleEntry(
				"PREMIUM_PAYMENT",
				payment.getId(),
				"CASH",
				"PREMIUM_REVENUE",
				payment.getAmount()
		);

		int updated = insuranceContractRepository.activate(contractId);

		if (updated != 1) {
			throw new InsuranceException(ErrorCode.CONTRACT_ACTIVATION_CONFLICT);
		}

		return premiumPaymentRepository.findByContractId(contractId)
				.orElseThrow(() -> new IllegalStateException(
						"저장한 납부 기록을 찾을 수 없습니다."
				));

	}
}
