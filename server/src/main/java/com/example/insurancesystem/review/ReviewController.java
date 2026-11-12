package com.example.insurancesystem.review;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/managers/{managerId}/receipts")
public class ReviewController {
	private final ReviewService reviewService;

	public ReviewController(ReviewService reviewService) {
		this.reviewService = reviewService;
	}

	@PostMapping("/{receiptId}/approve")
	public ResponseEntity<Void> approve(
			@PathVariable("managerId") long managerId,
			@PathVariable("receiptId") long receiptId,
			@RequestParam long approvedAmount,
			@RequestParam(required = false) String reason
	) {
		reviewService.approve(receiptId, managerId, approvedAmount, reason);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/{receiptId}/reject")
	public ResponseEntity<Void> reject(
			@PathVariable("managerId") long managerId,
			@PathVariable("receiptId") long receiptId,
			@RequestParam String reason
	) {
		reviewService.reject(receiptId, managerId, reason);
		return ResponseEntity.noContent().build();
	}
}
