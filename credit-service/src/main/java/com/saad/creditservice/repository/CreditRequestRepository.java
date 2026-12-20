package com.saad.creditservice.repository;

import com.saad.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {
    Optional<CreditRequest> findByReference(String reference);
    boolean existsByReference(String reference);
    List<CreditRequest> findByCustomerIdOrderByCreatedAtDesc(String customerId);
    List<CreditRequest> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
}