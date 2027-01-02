package com.saad.releveservice.repository;

import com.saad.releveservice.entities.Statement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StatementRepository extends JpaRepository<Statement, Long> {

    boolean existsByAccountIdAndMonth(String accountId, String month);

    List<Statement> findByCustomerIdOrderByMonthDescAccountIdAsc(long customerId);
}
