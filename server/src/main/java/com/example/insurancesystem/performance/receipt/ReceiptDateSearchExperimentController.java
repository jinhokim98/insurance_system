package com.example.insurancesystem.performance.receipt;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/experiments/receipts/crash-date")
public class ReceiptDateSearchExperimentController {

	private final ReceiptDateSearchExperimentService receiptDateSearchExperimentService;

	public ReceiptDateSearchExperimentController(
			ReceiptDateSearchExperimentService receiptDateSearchExperimentService
	) {
		this.receiptDateSearchExperimentService = receiptDateSearchExperimentService;
	}

	@GetMapping("/function")
	public ResponseEntity<ReceiptDateSearchResult> searchUsingDateFunction(
			@RequestParam
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
			LocalDate date
	) {
		return ResponseEntity.ok(receiptDateSearchExperimentService.searchUsingDateFunction(date));
	}

	@GetMapping("/range")
	public ResponseEntity<ReceiptDateSearchResult> searchUsingDateRange(
			@RequestParam
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
			LocalDate date
	) {
		return ResponseEntity.ok(receiptDateSearchExperimentService.searchUsingDateRange(date));
	}
}
