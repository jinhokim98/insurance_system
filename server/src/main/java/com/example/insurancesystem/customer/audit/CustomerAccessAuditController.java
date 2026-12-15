package com.example.insurancesystem.customer.audit;

import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(CustomerAccessAuditController.PATH)
public class CustomerAccessAuditController {
	static final String RESET_HEADER = "X-Audit-Reset";
	public static final String PATH = "/api/admin/customer-access-audits";

	private final CustomerAccessAuditService auditService;

	public CustomerAccessAuditController(CustomerAccessAuditService auditService) {
		this.auditService = auditService;
	}

	@GetMapping
	public List<CustomerAccessAudit> findByDate(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam(required = false) Long customerId,
			@RequestParam(required = false) String actorUsername,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "50") int size
	) {
		if (page < 0 || size < 1 || size > 100 || (customerId != null && customerId <= 0)) {
			throw new InsuranceException(ErrorCode.INVALID_REQUEST_FORMAT);
		}
		return auditService.findByDate(date, customerId, actorUsername == null || actorUsername.isBlank() ? null : actorUsername.trim(), page, size);
	}

	@GetMapping("/{id}")
	public ResponseEntity<CustomerAccessAudit> findById(@PathVariable long id) {
		if (id <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_REQUEST_ID);
		}
		return ResponseEntity.of(auditService.findById(id));
	}

	@DeleteMapping(headers = RESET_HEADER + "=true")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteAll() {
		auditService.deleteAll();
	}
}
