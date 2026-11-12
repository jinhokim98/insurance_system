package com.example.insurancesystem.payout;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/managers/{managerId}/receipts")
public class PayoutController {
	private final PayoutService payoutService;

	public PayoutController(PayoutService payoutService) {
		this.payoutService = payoutService;
	}

	@PostMapping("/{receiptId}/payout")
	public ResponseEntity<Payout> payout(
			@PathVariable("managerId") long managerId,
			@PathVariable("receiptId") long receiptId
	) {
		return ResponseEntity.ok(payoutService.payout(receiptId, managerId));
	}
}
