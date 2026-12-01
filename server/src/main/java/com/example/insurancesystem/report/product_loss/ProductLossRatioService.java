package com.example.insurancesystem.report.product_loss;

import com.example.insurancesystem.report.product_loss.dto.ProductLossRatioQuery;
import com.example.insurancesystem.report.product_loss.dto.ProductLossRatioResponse;

import java.util.List;

public interface ProductLossRatioService {

	// 기간별 상품 손해율을 조회한다.
	List<ProductLossRatioResponse> getProductLossRatios(ProductLossRatioQuery query);
}
