package com.example.insurancesystem.product;

import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/product")
public class InsuranceProductController {
    private final InsuranceProductRepository repository;

    public InsuranceProductController(
            InsuranceProductRepository repository
    ) {
        this.repository = repository;
    }

    @GetMapping
    public ResponseEntity<List<InsuranceProduct>> getProducts() {
        List<InsuranceProduct> products = repository.findAll();
        return ResponseEntity.ok(products);
    }

    @GetMapping("/{id}")
    public ResponseEntity<InsuranceProduct> getProduct(
            @PathVariable("id") long id
    ) {
        if (id <= 0) {
            throw new InsuranceException(ErrorCode.INVALID_PRODUCT_ID);
        }
        InsuranceProduct product = repository.findById(id)
                .orElseThrow(() -> new InsuranceException(ErrorCode.PRODUCT_NOT_FOUND));
        return ResponseEntity.ok(product);
    }

    @PostMapping
    public ResponseEntity<Void> createProduct(
            @RequestBody CreateInsuranceProductRequest request
    ) {
        if (isInvalidName(request.name()) ||
                request.coverageLimit() <= 0 ||
                request.premium() <= 0 || request.coveragePeriodDays() <= 0) {
            throw new InsuranceException(ErrorCode.INVALID_PRODUCT_INPUT);
        }
        repository.save(request);
        return ResponseEntity.status(201).build();
    }

    @PatchMapping
    public ResponseEntity<Void> patchProduct(
            @RequestBody PatchInsuranceProductRequest request
    ) {
        if (request.id() <= 0 || isInvalidName(request.name())) {
            throw new InsuranceException(ErrorCode.INVALID_PRODUCT_INPUT);
        }

        int count = repository.patch(request);
        if (count == 0) {
            throw new InsuranceException(ErrorCode.PRODUCT_NOT_FOUND);
        }

        return ResponseEntity.status(200).build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(
            @PathVariable("id") long id
    ) {
        if (id <= 0) {
            throw new InsuranceException(ErrorCode.INVALID_PRODUCT_ID);
        }

        int count = repository.delete(id);
        if (count == 0) {
            throw new InsuranceException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        return ResponseEntity.status(204).build();
    }

    private boolean isInvalidName(String name) {
        return name == null || name.isBlank()
                || name.codePointCount(0, name.length()) > 100;
    }
}
