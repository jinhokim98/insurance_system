package com.example.insurancesystem.customer.audit;

import java.time.Instant;

public record CustomerAccessAudit(
		Long id,
		Instant occurredAt,
		String actorUsername,
		Action action,
		Outcome outcome,
		Long targetCustomerId,
		String requestId,
		Reason reason
) {
	public enum Action {
		CUSTOMER_DETAIL_READ
	}

	public enum Outcome {
		SUCCESS,
		DENIED
	}

	public enum Reason {
		INSUFFICIENT_ROLE
	}
}
