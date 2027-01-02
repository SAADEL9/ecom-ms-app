package com.saad.ebankservice.repository;

import com.saad.ebankservice.entities.AccountOperation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface AccountOperationRepository extends JpaRepository<AccountOperation, Long> {

    List<AccountOperation> findByAccountIdOrderByCreatedAtDesc(String accountId);

    @Query(value = "select distinct o.accountId from AccountOperation o " +
            "where o.createdAt >= :from and o.createdAt < :to order by o.accountId",
            countQuery = "select count(distinct o.accountId) from AccountOperation o " +
                    "where o.createdAt >= :from and o.createdAt < :to")
    Page<String> findAccountIdsWithOperations(@Param("from") Instant from,
                                              @Param("to") Instant to,
                                              Pageable pageable);

    List<AccountOperation> findByAccountIdAndCreatedAtGreaterThanEqualOrderByCreatedAtAscIdAsc(
            String accountId, Instant from);
}
