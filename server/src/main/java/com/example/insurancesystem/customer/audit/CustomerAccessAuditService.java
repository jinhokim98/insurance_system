package com.example.insurancesystem.customer.audit;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CustomerAccessAuditService {
	void recordReadSuccess(String actorUsername, long customerId, String requestId);

	void recordReadDenied(String actorUsername, Long requestedCustomerId, String requestId);

	List<CustomerAccessAudit> findByDate(LocalDate date, Long customerId, String actorUsername, int page, int size);

	Optional<CustomerAccessAudit> findById(long id);

	void deleteAll();
}
