package com.example.insurancesystem.report.product_loss.dto;

public record ProductFinancialSummary(
		long productId,
		String productName,
		long premiumIncome,
		long payoutAmount
) {
}
