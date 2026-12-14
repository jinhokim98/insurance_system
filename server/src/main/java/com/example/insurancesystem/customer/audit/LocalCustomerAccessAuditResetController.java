package com.example.insurancesystem.customer.audit;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Profile("local")
@RestController
public class LocalCustomerAccessAuditResetController {
	public static final String RESET_HEADER = "X-Audit-Reset";

	private final CustomerAccessAuditService auditService;

	public LocalCustomerAccessAuditResetController(CustomerAccessAuditService auditService) {
		this.auditService = auditService;
	}

	@DeleteMapping(path = CustomerAccessAuditController.PATH, headers = RESET_HEADER + "=true")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteAll() {
		auditService.deleteAll();
	}
}
