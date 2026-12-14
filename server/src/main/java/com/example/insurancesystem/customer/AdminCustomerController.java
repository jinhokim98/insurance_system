package com.example.insurancesystem.customer;

import com.example.insurancesystem.customer.audit.CustomerAccessAuditService;
import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import com.example.insurancesystem.global.logging.RequestLoggingFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
public class AdminCustomerController {
	public static final String DETAIL_PATH = "/api/admin/customers/{customerId}";

	private final CustomerRepository customerRepository;
	private final CustomerAccessAuditService auditService;

	public AdminCustomerController(CustomerRepository customerRepository, CustomerAccessAuditService auditService) {
		this.customerRepository = customerRepository;
		this.auditService = auditService;
	}

	@GetMapping(DETAIL_PATH)
	public Customer getCustomerById(
			@PathVariable("customerId") long customerId,
			Principal principal,
			@RequestAttribute(RequestLoggingFilter.REQUEST_ID) String requestId,
			HttpServletRequest request
	) {
		if (customerId <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_CUSTOMER_ID);
		}

		Customer customer = customerRepository.findById(customerId)
				.orElseThrow(() -> new InsuranceException(ErrorCode.CUSTOMER_NOT_FOUND));

		if (HttpMethod.GET.matches(request.getMethod())) {
			auditService.recordReadSuccess(principal.getName(), customerId, requestId);
		}

		return customer;
	}
}
