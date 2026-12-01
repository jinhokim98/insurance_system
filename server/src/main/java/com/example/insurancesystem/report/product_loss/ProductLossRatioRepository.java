package com.example.insurancesystem.report.product_loss;

import com.example.insurancesystem.report.product_loss.dto.ProductFinancialSummary;

import java.time.LocalDateTime;
import java.util.List;

public interface ProductLossRatioRepository {

	// 조회 기간 안의 상품별 납부 보험료와 지급 보험금 합계를 조회한다.
	List<ProductFinancialSummary> findProductFinancialSummaries(
			LocalDateTime fromInclusive,
			LocalDateTime toExclusive
	);
}
