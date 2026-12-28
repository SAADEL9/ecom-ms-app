package com.saad.creditservice.service;

import com.saad.creditservice.dto.CreditStats;
import com.saad.creditservice.entities.Channel;
import com.saad.creditservice.entities.CreditRequest;
import com.saad.creditservice.entities.CreditStatus;
import com.saad.creditservice.events.CreditDecisionEvent;
import com.saad.creditservice.repository.CreditRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CreditService {

    private final CreditRequestRepository repo;
    private final ApplicationEventPublisher events;

    @Transactional
    public CreditRequest create(String customerId, BigDecimal amount, int durationMonths, Channel channel) {
        if (customerId == null || customerId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "customerId is required");
        }
        if (amount == null || amount.compareTo(BigDecimal.ONE) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "amount must be at least 1.00");
        }
        if (durationMonths < 1 || durationMonths > 360) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "durationMonths must be between 1 and 360");
        }
        CreditRequest c = new CreditRequest();
        c.setReference(newReference());
        c.setCustomerId(customerId);
        c.setAmount(amount);
        c.setDurationMonths(durationMonths);
        c.setChannel(channel);
        c.setStatus(CreditStatus.EN_ATTENTE);
        return repo.save(c);
    }

    public List<CreditRequest> mine(String customerId) {
        return repo.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    public List<CreditRequest> all() {
        return repo.findAll().stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .toList();
    }

    public CreditRequest getForUser(String reference, String userId, boolean advisor) {
        CreditRequest c = find(reference);
        if (!advisor && !c.getCustomerId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not your request");
        }
        return c;
    }

    @Transactional
    public CreditRequest decide(String reference, boolean accepted, String reason, String advisorId) {
        CreditRequest c = find(reference);
        if (c.getStatus() != CreditStatus.EN_ATTENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Request already processed");
        }
        if (!accepted && (reason == null || reason.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A reason is required to refuse");
        }
        c.setStatus(accepted ? CreditStatus.ACCEPTEE : CreditStatus.REFUSEE);
        c.setDecisionReason(reason);
        c.setDecidedAt(Instant.now());
        c.setDecidedBy(advisorId);
        CreditRequest saved = repo.save(c);
        events.publishEvent(new CreditDecisionEvent(UUID.randomUUID().toString(), saved.getReference(),
                saved.getCustomerId(), saved.getStatus(), saved.getDecisionReason(), saved.getDecidedAt()));
        return saved;
    }

    /** Stats on requests whose deposit date is within [from, to] (both inclusive, both optional). */
    public CreditStats stats(LocalDate from, LocalDate to) {
        ZoneId zone = ZoneId.systemDefault();
        Instant start = from != null ? from.atStartOfDay(zone).toInstant() : Instant.EPOCH;
        Instant end = to != null ? to.plusDays(1).atStartOfDay(zone).toInstant()
                : Instant.now().plus(Duration.ofDays(1));

        List<CreditRequest> list = repo.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end);

        long pending = list.stream().filter(c -> c.getStatus() == CreditStatus.EN_ATTENTE).count();
        long accepted = list.stream().filter(c -> c.getStatus() == CreditStatus.ACCEPTEE).count();
        long refused = list.stream().filter(c -> c.getStatus() == CreditStatus.REFUSEE).count();

        Double avg = list.stream()
                .filter(c -> c.getDecidedAt() != null)
                .mapToLong(c -> Duration.between(c.getCreatedAt(), c.getDecidedAt()).toSeconds())
                .average()
                .stream().boxed().findFirst().orElse(null);

        return new CreditStats(pending, accepted, refused, list.size(), avg);
    }

    private CreditRequest find(String reference) {
        return repo.findByReference(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Request not found"));
    }

    private String newReference() {
        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String ref;
        do {
            ref = "CR-" + date + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        } while (repo.existsByReference(ref));
        return ref;
    }
}