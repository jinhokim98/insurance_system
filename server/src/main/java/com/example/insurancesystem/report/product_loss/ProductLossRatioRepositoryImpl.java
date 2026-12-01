package com.example.insurancesystem.report.product_loss;

import com.example.insurancesystem.report.product_loss.dto.ProductFinancialSummary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public class ProductLossRatioRepositoryImpl implements ProductLossRatioRepository {
	private final JdbcTemplate jdbcTemplate;

	public ProductLossRatioRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public List<ProductFinancialSummary> findProductFinancialSummaries(
			LocalDateTime fromInclusive,
			LocalDateTime toExclusive
	) {
		String sql = """
				WITH premium_summary AS (
					SELECT
						ic.product_id,
						SUM(pl.amount) AS premium_income
					FROM insurance_contract ic
					JOIN premium_ledger pl
						ON pl.contract_id = ic.id
					WHERE pl.paid_at >= ?
					  AND pl.paid_at < ?
					GROUP BY ic.product_id
				),
				payout_summary AS (
					SELECT
						ic.product_id,
						SUM(p.amount) AS payout_amount
					FROM insurance_contract ic
					JOIN receipt r
						ON r.contract_id = ic.id
					JOIN payout p
						ON p.receipt_id = r.id
					WHERE p.paid_at >= ?
					  AND p.paid_at < ?
					GROUP BY ic.product_id
				)
				SELECT
					ip.id AS product_id,
					ip.name AS product_name,
					COALESCE(ps.premium_income, 0) AS premium_income,
					COALESCE(pas.payout_amount, 0) AS payout_amount
				FROM insurance_product ip
				LEFT JOIN premium_summary ps
					ON ps.product_id = ip.id
				LEFT JOIN payout_summary pas
					ON pas.product_id = ip.id
				ORDER BY ip.id
				""";

		return jdbcTemplate.query(
				sql,
				(rs, rowNum) -> new ProductFinancialSummary(
						rs.getLong("product_id"),
						rs.getString("product_name"),
						rs.getLong("premium_income"),
						rs.getLong("payout_amount")
				),
				fromInclusive,
				toExclusive,
				fromInclusive,
				toExclusive
		);
	}
}
