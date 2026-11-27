package com.example.insurancesystem.contract;

import com.example.insurancesystem.customer.Customer;
import com.example.insurancesystem.customer.CustomerRepository;
import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import com.example.insurancesystem.product.InsuranceProduct;
import com.example.insurancesystem.product.InsuranceProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;


@Service
public class InsuranceContractService {
	private final CustomerRepository customerRepository;
	private final InsuranceProductRepository productRepository;
	private final InsuranceContractRepository insuranceContractRepository;

	public InsuranceContractService(
			CustomerRepository customerRepository,
			InsuranceProductRepository insuranceProductRepository,
			InsuranceContractRepository insuranceContractRepository
	) {
		this.customerRepository = customerRepository;
		this.productRepository = insuranceProductRepository;
		this.insuranceContractRepository = insuranceContractRepository;
	}

	@Transactional
	public long createContract(CreateContractRequest request) {
		if (request.customerId() <= 0 || request.productId() <= 0) {
			throw new InsuranceException(ErrorCode.INVALID_CUSTOMER_AND_PRODUCT_ID);
		}
		if (request.vehicleNumber() == null || request.vehicleNumber().isBlank()
				|| request.vehicleNumber().codePointCount(0, request.vehicleNumber().length()) > 20) {
			throw new InsuranceException(ErrorCode.INVALID_VEHICLE_NUMBER);
		}
		if (request.coverageStartDate() == null
				|| !request.coverageStartDate().isAfter(LocalDate.now(ZoneId.of("Asia/Seoul")))) {
			throw new InsuranceException(ErrorCode.INVALID_COVERAGE_START_DATE);
		}

		Customer customer = customerRepository
				.findById(request.customerId())
				.orElseThrow(() -> new InsuranceException(ErrorCode.CUSTOMER_NOT_FOUND));

		InsuranceProduct product = productRepository
				.findById(request.productId())
				.orElseThrow(() -> new InsuranceException(ErrorCode.PRODUCT_NOT_FOUND));

		// 중복검사
		LocalDateTime startsAt = request.coverageStartDate().atStartOfDay();
		LocalDateTime endsAt = startsAt.plusDays(product.getCoveragePeriodDays());
		boolean overlapping = insuranceContractRepository.existsOverlapping(
				request.vehicleNumber().strip(),
				startsAt,
				endsAt
		);

		if (overlapping) {
			throw new InsuranceException(ErrorCode.CONTRACT_OVERLAP);
		}

		NewInsuranceContract contract = new NewInsuranceContract(
				customer.getId(), product.getId(), request.vehicleNumber().strip(),
				startsAt, endsAt, product.getCoverageLimit(), product.getPremium(),
				ContractStatus.PENDING_PAYMENT
		);
		return insuranceContractRepository.create(contract);
	}

}
