package com.example.insurancesystem.approval.line;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/managers/{managerId}/approval-lines")
public class ApprovalLineController {
	private final ApprovalLineService approvalLineService;

	public ApprovalLineController(ApprovalLineService approvalLineService) {
		this.approvalLineService = approvalLineService;
	}

	@GetMapping("/pending")
	public ResponseEntity<List<ApprovalLine>> findPendingByManagerId(
			@PathVariable long managerId
	) {
		return ResponseEntity.ok(approvalLineService.findPendingByManagerId(managerId));
	}

	@PostMapping("/{approvalLineId}/approve")
	public ResponseEntity<ApprovalLine> approve(
			@PathVariable long managerId,
			@PathVariable long approvalLineId,
			@RequestParam(required = false) String comment
	) {
		return ResponseEntity.ok(
				approvalLineService.approve(approvalLineId, managerId, comment)
		);
	}

	@PostMapping("/{approvalLineId}/reject")
	public ResponseEntity<ApprovalLine> reject(
			@PathVariable long managerId,
			@PathVariable long approvalLineId,
			@RequestParam String comment
	) {
		return ResponseEntity.ok(
				approvalLineService.reject(approvalLineId, managerId, comment)
		);
	}
}
