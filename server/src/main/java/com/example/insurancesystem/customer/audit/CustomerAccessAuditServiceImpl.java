package com.example.insurancesystem.customer.audit;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Service
public class CustomerAccessAuditServiceImpl implements CustomerAccessAuditService {
	private static final ZoneId AUDIT_DATE_ZONE = ZoneId.of("Asia/Seoul");

	private final CustomerAccessAuditRepository customerAccessAuditRepository;

	public CustomerAccessAuditServiceImpl(CustomerAccessAuditRepository customerAccessAuditRepository) {
		this.customerAccessAuditRepository = customerAccessAuditRepository;
	}

	@Override
	public void recordReadSuccess(String actorUsername, long customerId, String requestId) {
		CustomerAccessAudit audit = new CustomerAccessAudit(
				null,
				null,
				actorUsername,
				CustomerAccessAudit.Action.CUSTOMER_DETAIL_READ,
				CustomerAccessAudit.Outcome.SUCCESS,
				customerId,
				requestId,
				null
		);
		customerAccessAuditRepository.save(audit);
	}

	@Override
	public void recordReadDenied(String actorUsername, Long requestedCustomerId, String requestId) {
		CustomerAccessAudit audit = new CustomerAccessAudit(
				null,
				null,
				actorUsername,
				CustomerAccessAudit.Action.CUSTOMER_DETAIL_READ,
				CustomerAccessAudit.Outcome.DENIED,
				requestedCustomerId,
				requestId,
				CustomerAccessAudit.Reason.INSUFFICIENT_ROLE
		);
		customerAccessAuditRepository.save(audit);
	}

	@Override
	public List<CustomerAccessAudit> findByDate(LocalDate date, Long customerId, String actorUsername, int page, int size) {
		return customerAccessAuditRepository.findByPeriod(
				date == null ? null : date.atStartOfDay(AUDIT_DATE_ZONE).toInstant(),
				date == null ? null : date.plusDays(1).atStartOfDay(AUDIT_DATE_ZONE).toInstant(),
				customerId, actorUsername, size, (long) page * size);
	}

	@Override
	public Optional<CustomerAccessAudit> findById(long id) {
		return customerAccessAuditRepository.findById(id);
	}

	@Override
	public void deleteAll() {
		customerAccessAuditRepository.deleteAll();
	}
}
