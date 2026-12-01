package com.example.insurancesystem.report.product_loss;

import com.example.insurancesystem.report.product_loss.dto.ProductLossRatioQuery;
import com.example.insurancesystem.report.product_loss.dto.ProductLossRatioResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports/product-loss-ratios")
public class ProductLossRatioController {

	private final ProductLossRatioService productLossRatioService;

	public ProductLossRatioController(ProductLossRatioService productLossRatioService) {
		this.productLossRatioService = productLossRatioService;
	}

	@GetMapping
	public ResponseEntity<List<ProductLossRatioResponse>> getProductLossRatios(
			@RequestParam
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
			LocalDate from,
			@RequestParam
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
			LocalDate to
	) {
		ProductLossRatioQuery query = new ProductLossRatioQuery(from, to);

		return ResponseEntity.ok(productLossRatioService.getProductLossRatios(query));
	}
}
