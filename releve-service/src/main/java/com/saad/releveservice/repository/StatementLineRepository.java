package com.saad.releveservice.repository;

import com.saad.releveservice.entities.StatementLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StatementLineRepository extends JpaRepository<StatementLine, Long> {

    List<StatementLine> findByStatement_IdOrderByOperationDateAscIdAsc(Long statementId);
}
