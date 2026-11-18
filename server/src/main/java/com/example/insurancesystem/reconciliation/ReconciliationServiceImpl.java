package com.example.insurancesystem.reconciliation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ReconciliationServiceImpl implements ReconciliationService {

	private final ReconciliationRepository reconciliationRepository;

	public ReconciliationServiceImpl(
			ReconciliationRepository reconciliationRepository
	) {
		this.reconciliationRepository = reconciliationRepository;
	}

	@Override
	public ReconciliationResult reconcilePayouts(LocalDate businessDate) {
		LocalDateTime startAt = businessDate.atStartOfDay();
		LocalDateTime endAt = businessDate.plusDays(1).atStartOfDay();

		List<ReconciliationItem> payoutsWithoutLedger =
				reconciliationRepository.findPayoutsWithoutLedger(
						startAt,
						endAt
				);

		List<ReconciliationItem> ledgersWithoutPayout =
				reconciliationRepository.findLedgersWithoutPayout(
						startAt,
						endAt
				);

		List<ReconciliationItem> duplicatedLedgers =
				reconciliationRepository.findPayoutsWithDuplicatedLedger(
						startAt,
						endAt
				);

		List<ReconciliationItem> payoutsWithAmountMismatch =
				reconciliationRepository.findPayoutsWithAmountMismatch(
						startAt,
						endAt
				);

		List<ReconciliationItem> payoutsWithApprovedAmountMismatch =
				reconciliationRepository.findPayoutsWithApprovedAmountMismatch(
						startAt,
						endAt
				);

		List<ReconciliationItem> overpaidPayouts =
				reconciliationRepository.findOverpaidPayouts(
						startAt,
						endAt
				);

		List<ReconciliationItem> completedReceiptsWithoutPayout =
				reconciliationRepository.findCompletedReceiptsWithoutPayout(
						startAt,
						endAt
				);

		List<ReconciliationItem> payoutsWithoutCompletedReceipt =
				reconciliationRepository.findPayoutsWithoutCompletedReceipt(
						startAt,
						endAt
				);

		List<ReconciliationItem> payoutsBeforeApproval =
				reconciliationRepository.findPayoutsBeforeApproval(
						startAt,
						endAt
				);

		List<ReconciliationItem> payoutsForRejectedReceipts =
				reconciliationRepository.findPayoutsForRejectedReceipts(
						startAt,
						endAt
				);

		List<ReconciliationItem> ledgersWithNonPositiveAmount =
				reconciliationRepository.findLedgersWithNonPositiveAmount(
						startAt,
						endAt
				);

		List<ReconciliationItem> ledgersWithSameAccounts =
				reconciliationRepository.findLedgersWithSameAccounts(
						startAt,
						endAt
				);

		List<ReconciliationItem> ledgersWithInvalidReferenceType =
				reconciliationRepository.findLedgersWithInvalidReferenceType(
						startAt,
						endAt
				);

		return new ReconciliationResult(
				businessDate,
				payoutsWithoutLedger,
				ledgersWithoutPayout,
				duplicatedLedgers,
				payoutsWithAmountMismatch,
				payoutsWithApprovedAmountMismatch,
				overpaidPayouts,
				completedReceiptsWithoutPayout,
				payoutsWithoutCompletedReceipt,
				payoutsBeforeApproval,
				payoutsForRejectedReceipts,
				ledgersWithNonPositiveAmount,
				ledgersWithSameAccounts,
				ledgersWithInvalidReferenceType
		);
	}
}
