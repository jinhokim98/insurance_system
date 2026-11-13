package com.example.insurancesystem.contract;

import com.example.insurancesystem.customer.Customer;
import com.example.insurancesystem.customer.CustomerRepository;
import com.example.insurancesystem.customer.Gender;
import com.example.insurancesystem.product.InsuranceProduct;
import com.example.insurancesystem.product.InsuranceProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InsuranceContractServiceTest {
	@Mock
	CustomerRepository customerRepository;
	@Mock
	InsuranceProductRepository productRepository;
	@Mock
	InsuranceContractRepository contractRepository;

	private InsuranceContractService service;
	private Customer customer;
	private InsuranceProduct product;
	private LocalDate validStartDate;

	@BeforeEach
	void setUp() {
		service = new InsuranceContractService(customerRepository, productRepository, contractRepository);
		validStartDate = LocalDate.now(ZoneId.of("Asia/Seoul")).plusDays(10);
	}

	@Test
	@DisplayName("고객과 상품이 존재하면 납부 대기 상태로 계약을 생성한다")
	void createContractWithCustomerAndProduct() {
		// given
		createCustomer();
		createProduct();
		when(contractRepository.existsOverlapping(
				eq("11가1111"),
				eq(validStartDate.atStartOfDay()),
				eq(validStartDate.plusDays(product.getCoveragePeriodDays()).atStartOfDay())
		)).thenReturn(false);
		when(contractRepository.create(any())).thenReturn(1L);

		// when
		long contractId = service.createContract(validRequest());

		// then
		assertThat(contractId).isEqualTo(1L);
		NewInsuranceContract contract = capturedContract();
		assertThat(contract.status()).isEqualTo(ContractStatus.PENDING_PAYMENT);
	}

	@Test
	@DisplayName("상품의 보장 한도와 보험료를 계약에 복사한다")
	void copiesProductTermsToContract() {
		// given
		createCustomer();
		createProduct();
		when(contractRepository.existsOverlapping(
				eq("11가1111"),
				eq(validStartDate.atStartOfDay()),
				eq(validStartDate.plusDays(product.getCoveragePeriodDays()).atStartOfDay())
		)).thenReturn(false);

		// when
		service.createContract(validRequest());

		// then
		NewInsuranceContract contract = capturedContract();
		assertThat(contract.coverageLimit()).isEqualTo(product.getCoverageLimit());
		assertThat(contract.premium()).isEqualTo(product.getPremium());
	}

	@Test
	@DisplayName("상품의 보장 기간으로 계약 종료일을 계산한다")
	void calculatesContractEndDate() {
		// given
		createCustomer();
		createProduct();
		when(contractRepository.existsOverlapping(
				eq("11가1111"),
				eq(validStartDate.atStartOfDay()),
				eq(validStartDate.plusDays(product.getCoveragePeriodDays()).atStartOfDay())
		)).thenReturn(false);

		// when
		service.createContract(validRequest());

		// then
		NewInsuranceContract contract = capturedContract();
		assertThat(contract.coverageStartsAt()).isEqualTo(validStartDate.atStartOfDay());
		assertThat(contract.coverageEndsAt())
				.isEqualTo(validStartDate.plusDays(product.getCoveragePeriodDays()).atStartOfDay());
	}

	@Test
	@DisplayName("차량번호 앞뒤 공백을 제거하고 계약을 생성한다")
	void trimsVehicleNumber() {
		// given
		createCustomer();
		createProduct();
		when(contractRepository.existsOverlapping(
				eq("11가1111"),
				eq(validStartDate.atStartOfDay()),
				eq(validStartDate.plusDays(product.getCoveragePeriodDays()).atStartOfDay())
		)).thenReturn(false);

		// when
		service.createContract(new CreateContractRequest(1L, 2L, " 11가1111 ", validStartDate));

		// then
		assertThat(capturedContract().vehicleNumber()).isEqualTo("11가1111");
	}

	@Test
	@DisplayName("보장 기간이 겹치지 않으면 계약을 생성한다")
	void createsContractWhenPeriodDoesNotOverlap() {
		// given
		createCustomer();
		createProduct();
		when(contractRepository.existsOverlapping(
				eq("11가1111"),
				eq(validStartDate.atStartOfDay()),
				eq(validStartDate.plusDays(product.getCoveragePeriodDays()).atStartOfDay())
		)).thenReturn(false);
		when(contractRepository.create(any())).thenReturn(1L);

		// when
		long contractId = service.createContract(validRequest());

		// then
		assertThat(contractId).isEqualTo(1L);
	}

	@Test
	@DisplayName("고객 ID가 유효하지 않으면 계약을 생성하지 않는다")
	void rejectsInvalidCustomerId() {
		assertBadRequest(new CreateContractRequest(0L, 2L, "11가1111", validStartDate));
	}

	@Test
	@DisplayName("상품 ID가 유효하지 않으면 계약을 생성하지 않는다")
	void rejectsInvalidProductId() {
		assertBadRequest(new CreateContractRequest(1L, 0L, "11가1111", validStartDate));
	}

	@Test
	@DisplayName("고객이 존재하지 않으면 계약을 생성하지 않는다")
	void rejectsMissingCustomer() {
		// given
		when(customerRepository.findById(1L)).thenReturn(Optional.empty());

		// when then
		assertNotFound(validRequest());
	}

	@Test
	@DisplayName("상품이 존재하지 않으면 계약을 생성하지 않는다")
	void rejectsMissingProduct() {
		// given
		createCustomer();
		when(productRepository.findById(2L)).thenReturn(Optional.empty());

		// when then
		assertNotFound(validRequest());
	}

	@Test
	@DisplayName("차량번호가 비어 있으면 계약을 생성하지 않는다")
	void rejectsBlankVehicleNumber() {
		assertBadRequest(new CreateContractRequest(1L, 2L, "   ", validStartDate));
	}

	@Test
	@DisplayName("차량번호가 20자를 초과하면 계약을 생성하지 않는다")
	void rejectsLongVehicleNumber() {
		assertBadRequest(new CreateContractRequest(1L, 2L, "가".repeat(21), validStartDate));
	}

	@Test
	@DisplayName("보장 시작일이 없으면 계약을 생성하지 않는다")
	void rejectsNullStartDate() {
		assertBadRequest(new CreateContractRequest(1L, 2L, "11가1111", null));
	}

	@Test
	@DisplayName("보장 시작일이 오늘 또는 과거이면 계약을 생성하지 않는다")
	void rejectsTodayOrPastStartDate() {
		// given
		LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

		// when then
		assertBadRequest(new CreateContractRequest(1L, 2L, "11가1111", today));
		assertBadRequest(new CreateContractRequest(1L, 2L, "11가1111", today.minusDays(1)));
	}

	@Test
	@DisplayName("같은 차량의 보장 기간이 겹치면 계약을 생성하지 않는다")
	void rejectsOverlappingPeriod() {
		// given
		createCustomer();
		createProduct();
		when(contractRepository.existsOverlapping(
				eq("11가1111"),
				eq(validStartDate.atStartOfDay()),
				eq(validStartDate.plusDays(product.getCoveragePeriodDays()).atStartOfDay())
		)).thenReturn(true);

		// when then
		assertThatThrownBy(() -> service.createContract(validRequest()))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value")
				.isEqualTo(409);
	}

	private void createCustomer() {
		customer = new Customer(1L, "홍길동", LocalDate.of(1990, 1, 1), Gender.MALE, LocalDate.of(2010, 1, 1));
		when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
	}

	private void createProduct() {
		product = new InsuranceProduct(2L, "자동차 대물배상", "상품 설명", 30_000_000L, 120_000L, 365);
		when(productRepository.findById(2L)).thenReturn(Optional.of(product));
	}

	private CreateContractRequest validRequest() {
		return new CreateContractRequest(1L, 2L, "11가1111", validStartDate);
	}

	private NewInsuranceContract capturedContract() {
		ArgumentCaptor<NewInsuranceContract> captor = ArgumentCaptor.forClass(NewInsuranceContract.class);
		// Mockito의 캡처는 테스트 검증을 위해서만 사용한다.
		verify(contractRepository).create(captor.capture());
		return captor.getValue();
	}

	private void assertBadRequest(CreateContractRequest request) {
		assertThatThrownBy(() -> service.createContract(request))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value")
				.isEqualTo(400);
	}

	private void assertNotFound(CreateContractRequest request) {
		assertThatThrownBy(() -> service.createContract(request))
				.isInstanceOf(ResponseStatusException.class)
				.extracting("statusCode.value")
				.isEqualTo(404);
	}
}
