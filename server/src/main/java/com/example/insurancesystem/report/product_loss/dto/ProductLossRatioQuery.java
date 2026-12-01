package com.example.insurancesystem.report.product_loss.dto;

import java.time.LocalDate;

public record ProductLossRatioQuery(
		LocalDate from,
		LocalDate to
) {
}
