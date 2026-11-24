package com.example.insurancesystem.dailyclosing;

import com.example.insurancesystem.dailyclosing.dto.DailyClosingResult;
import com.example.insurancesystem.ledger.AccountSummary;
import com.example.insurancesystem.ledger.LedgerSummary;
import com.example.insurancesystem.ledger.LedgerSummaryRepository;
import com.example.insurancesystem.reconciliation.ReconciliationResult;
import com.example.insurancesystem.reconciliation.ReconciliationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DailyClosingServiceImpl implements DailyClosingService {
	private final DailyClosingRepository dailyClosingRepository;
	private final LedgerSummaryRepository ledgerSummaryRepository;
	private final ReconciliationService reconciliationService;

	public DailyClosingServiceImpl(
			DailyClosingRepository dailyClosingRepository,
			LedgerSummaryRepository ledgerSummaryRepository,
			ReconciliationService reconciliationService
	) {
		this.dailyClosingRepository = dailyClosingRepository;
		this.ledgerSummaryRepository = ledgerSummaryRepository;
		this.reconciliationService = reconciliationService;
	}

	@Override
	@Transactional
	public DailyClosingResult close(LocalDate businessDate) {
		if (businessDate == null) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"업무일은 필수입니다."
			);
		}

		// 1. 이미 마감됐는지 조회
		if (dailyClosingRepository.findByBusinessDate(businessDate).isPresent()) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"해당 업무일은 이미 마감되었습니다."
			);
		}

		LocalDateTime startAt = businessDate.atStartOfDay();
		LocalDateTime endAt = businessDate.plusDays(1).atStartOfDay();
		LocalDateTime startedAt = LocalDateTime.now();

		long closingId = dailyClosingRepository.create(
				businessDate,
				0,
				0,
				0,
				DailyClosingStatus.RUNNING,
				startedAt
		);

		// 2. 원장 집계와 지급·원장 대사 실행
		LedgerSummary ledgerSummary = ledgerSummaryRepository.findDailySummary(startAt, endAt);
		List<AccountSummary> accountSummaries = ledgerSummaryRepository.findAccountSummaries(startAt, endAt);
		ReconciliationResult reconciliationResult = reconciliationService.reconcilePayouts(businessDate);

		// 3. 마감 성공 여부 판단
		boolean isBalanced = ledgerSummary.isBalanced();
		int mismatchCount = reconciliationResult.totalMismatchCount()
				+ (isBalanced ? 0 : 1);
		LocalDateTime completedAt = LocalDateTime.now();
		DailyClosingStatus status;

		if (isBalanced && !reconciliationResult.hasMismatch()) {
			int updated = dailyClosingRepository.complete(
					closingId,
					ledgerSummary.debitTotal(),
					ledgerSummary.creditTotal(),
					mismatchCount,
					completedAt
			);
			if (updated != 1) {
				throw new IllegalStateException("일일 마감 완료 상태를 저장하지 못했습니다.");
			}
			status = DailyClosingStatus.COMPLETED;
		} else {
			int updated = dailyClosingRepository.fail(
					closingId,
					ledgerSummary.debitTotal(),
					ledgerSummary.creditTotal(),
					mismatchCount,
					completedAt
			);
			if (updated != 1) {
				throw new IllegalStateException("일일 마감 실패 상태를 저장하지 못했습니다.");
			}
			status = DailyClosingStatus.FAILED;
		}

		return new DailyClosingResult(
				businessDate,
				ledgerSummary,
				accountSummaries,
				reconciliationResult,
				status
		);
	}

	@Override
	public DailyClosing getClosing(LocalDate businessDate) {
		return dailyClosingRepository.findByBusinessDate(businessDate)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"해당 업무일의 마감 결과가 없습니다."
				));
	}
}
