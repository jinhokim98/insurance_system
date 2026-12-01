package com.example.insurancesystem.report.product_loss.dto;

import java.math.BigDecimal;

public record ProductLossRatioResponse(
		long productId,
		String productName,
		long premiumIncome,
		long payoutAmount,
		BigDecimal lossRatioPercent
) {
}
