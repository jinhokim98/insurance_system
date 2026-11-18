package com.example.insurancesystem.reconciliation;

import java.time.LocalDate;

public interface ReconciliationService {
	ReconciliationResult reconcilePayouts(LocalDate businessDate);
}
