package com.example.insurancesystem.receipt;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/managers/{managerId}/receipts")
public class ManagerReceiptController {
	private final ReceiptService receiptService;

	public ManagerReceiptController(ReceiptService receiptService) {
		this.receiptService = receiptService;
	}

	@GetMapping
	public ResponseEntity<List<Receipt>> getReceiptsByManager(
			@PathVariable long managerId
	) {
		return ResponseEntity.ok(receiptService.findByManagerId(managerId));
	}

	@GetMapping("/review-targets")
	public ResponseEntity<List<Receipt>> getReviewTargets(
			@PathVariable long managerId
	) {
		return ResponseEntity.ok(receiptService.findReviewTargets(managerId));
	}

	@PostMapping("/{receiptId}/start-review")
	public ResponseEntity<Void> startReview(
			@PathVariable("managerId") long managerId,
			@PathVariable("receiptId") long receiptId
	) {
		receiptService.startReview(receiptId, managerId);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/{receiptId}/approve")
	public ResponseEntity<Void> approve(
			@PathVariable("managerId") long managerId,
			@PathVariable("receiptId") long receiptId
	) {
		receiptService.approveReceipt(receiptId, managerId);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/{receiptId}/reject")
	public ResponseEntity<Void> reject(
			@PathVariable("managerId") long managerId,
			@PathVariable("receiptId") long receiptId
	) {
		receiptService.rejectReceipt(receiptId, managerId);
		return ResponseEntity.noContent().build();
	}
}
