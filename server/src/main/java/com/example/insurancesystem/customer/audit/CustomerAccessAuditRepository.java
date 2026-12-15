package com.example.insurancesystem.customer.audit;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CustomerAccessAuditRepository {
	void save(CustomerAccessAudit audit);

	List<CustomerAccessAudit> findByPeriod(Instant from, Instant to, Long customerId, String actorUsername, int limit, long offset);

	Optional<CustomerAccessAudit> findById(long id);

	void deleteAll();
}
