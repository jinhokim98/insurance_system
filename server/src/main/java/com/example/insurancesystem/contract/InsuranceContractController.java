package com.example.insurancesystem.contract;

import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.net.URI;

@RestController
@RequestMapping("/api")
public class InsuranceContractController {
    private final InsuranceContractRepository repository;
    private final InsuranceContractService insuranceContractService;

    public InsuranceContractController(InsuranceContractRepository repository, InsuranceContractService insuranceContractService) {
        this.repository = repository;
        this.insuranceContractService = insuranceContractService;
    }

    @GetMapping("/customer/{customerId}/contracts")
    public ResponseEntity<List<InsuranceContract>> getCustomerContracts(
            @PathVariable("customerId") long customerId
    ) {
        if (customerId <= 0) {
            throw new InsuranceException(ErrorCode.INVALID_CUSTOMER_ID);
        }
        return ResponseEntity.ok(repository.findByCustomerId(customerId));
    }

    @GetMapping("/contracts/{id}")
    public ResponseEntity<InsuranceContract> getContract(@PathVariable("id") long id) {
        if (id <= 0) {
            throw new InsuranceException(ErrorCode.INVALID_CONTRACT_ID);
        }
        InsuranceContract contract = repository.findById(id)
                .orElseThrow(() -> new InsuranceException(ErrorCode.CONTRACT_NOT_FOUND));
        return ResponseEntity.ok(contract);
    }

    @PostMapping("/contract")
    public ResponseEntity<Long> createContract(@RequestBody CreateContractRequest request) {
        long id = insuranceContractService.createContract(request);

        return ResponseEntity.created(URI.create("/api/contracts/" + id)).body(id);
    }
}
