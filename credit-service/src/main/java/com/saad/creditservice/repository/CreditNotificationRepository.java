package com.saad.creditservice.repository;

import com.saad.creditservice.entities.CreditNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CreditNotificationRepository extends JpaRepository<CreditNotification, Long> {

    boolean existsByEventId(String eventId);

    List<CreditNotification> findByCustomerIdOrderByDecidedAtDesc(String customerId);
}
