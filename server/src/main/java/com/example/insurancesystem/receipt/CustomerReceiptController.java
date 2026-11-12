package com.example.insurancesystem.receipt;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers/{customerId}/receipts")
public class CustomerReceiptController {
	private final ReceiptService receiptService;

	public CustomerReceiptController(ReceiptService receiptService) {
		this.receiptService = receiptService;
	}

	@GetMapping("/{receiptId}/review-result")
	public ResponseEntity<Receipt> getReviewResult(
			@PathVariable("customerId") long customerId,
			@PathVariable("receiptId") long receiptId
	) {
		return receiptService.findReviewResult(customerId, receiptId)
				.map(ResponseEntity::ok)
				.orElseGet(() -> ResponseEntity.notFound().build());
	}
}
