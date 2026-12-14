package com.example.insurancesystem.customer;

import com.example.insurancesystem.customer.dto.CustomerSummary;
import com.example.insurancesystem.global.exception.ErrorCode;
import com.example.insurancesystem.global.exception.InsuranceException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/customer")
public class CustomerController {
    private final CustomerRepository customerRepository;

    public CustomerController(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @GetMapping
    public ResponseEntity<List<CustomerSummary>> getCustomers(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "50") int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new InsuranceException(ErrorCode.INVALID_REQUEST_FORMAT);
        }
        List<CustomerSummary> customers = customerRepository.findSummaries(size + 1, (long) page * size);
        boolean hasNext = customers.size() > size;
        return ResponseEntity.ok()
                .header("X-Has-Next-Page", Boolean.toString(hasNext))
                .body(hasNext ? customers.subList(0, size) : customers);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Customer> getCustomerById(
            @PathVariable("id") long id
    ) {
        if (id <= 0) {
            throw new InsuranceException(ErrorCode.INVALID_CUSTOMER_ID);
        }
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new InsuranceException(ErrorCode.CUSTOMER_NOT_FOUND));
        return ResponseEntity.ok(customer);
    }
}
