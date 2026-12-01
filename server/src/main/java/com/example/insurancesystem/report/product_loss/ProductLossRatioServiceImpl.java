package com.example.insurancesystem.report.product_loss;

import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import com.example.insurancesystem.report.product_loss.dto.ProductFinancialSummary;
import com.example.insurancesystem.report.product_loss.dto.ProductLossRatioQuery;
import com.example.insurancesystem.report.product_loss.dto.ProductLossRatioResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProductLossRatioServiceImpl implements ProductLossRatioService {

	private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

	private final ProductLossRatioRepository productLossRatioRepository;

	public ProductLossRatioServiceImpl(ProductLossRatioRepository productLossRatioRepository) {
		this.productLossRatioRepository = productLossRatioRepository;
	}

	@Override
	public List<ProductLossRatioResponse> getProductLossRatios(ProductLossRatioQuery query) {
		validatePeriod(query);

		LocalDateTime fromInclusive = query.from().atStartOfDay();
		LocalDateTime toExclusive = query.to().plusDays(1).atStartOfDay();

		return productLossRatioRepository
				.findProductFinancialSummaries(fromInclusive, toExclusive)
				.stream()
				.map(this::toResponse)
				.toList();
	}

	private void validatePeriod(ProductLossRatioQuery query) {
		if (query == null
				|| query.from() == null
				|| query.to() == null
				|| query.from().isAfter(query.to())) {
			throw new InsuranceException(ErrorCode.INVALID_REPORT_PERIOD);
		}
	}

	private ProductLossRatioResponse toResponse(ProductFinancialSummary summary) {
		return new ProductLossRatioResponse(
				summary.productId(),
				summary.productName(),
				summary.premiumIncome(),
				summary.payoutAmount(),
				calculateLossRatioPercent(summary.premiumIncome(), summary.payoutAmount())
		);
	}

	private BigDecimal calculateLossRatioPercent(long premiumIncome, long payoutAmount) {
		if (premiumIncome == 0) {
			return BigDecimal.ZERO;
		}

		return BigDecimal.valueOf(payoutAmount)
				.multiply(ONE_HUNDRED)
				.divide(BigDecimal.valueOf(premiumIncome), 2, RoundingMode.HALF_UP);
	}
}
