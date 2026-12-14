package com.example.insurancesystem.customer;

import com.example.insurancesystem.customer.dto.CustomerSummary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class CustomerRepository {
    private final JdbcTemplate jdbcTemplate;

    public CustomerRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<CustomerSummary> findSummaries(int limit, long offset) {
        String sql = "SELECT id, name FROM customer ORDER BY id ASC LIMIT ? OFFSET ?";
        return jdbcTemplate.query(sql, (rs, rowNum) -> new CustomerSummary(
                rs.getLong("id"),
                rs.getString("name")
        ), limit, offset);
    }

    public Optional<Customer> findById(Long id) {
        String sql = """
                SELECT id, name, birth_date, gender, license_issued_date
                FROM customer
                WHERE id = ?
                """;

        List<Customer> customers = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new Customer(
                        rs.getLong("id"),
                        rs.getString("name"),
                        rs.getObject("birth_date", LocalDate.class),
                        Gender.valueOf(rs.getString("gender")),
                        rs.getObject("license_issued_date", LocalDate.class)
                ),
                id
        );

        return customers.stream().findFirst();
    }
}
