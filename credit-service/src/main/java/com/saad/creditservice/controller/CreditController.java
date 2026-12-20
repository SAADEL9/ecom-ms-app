package com.saad.creditservice.controller;

import com.saad.creditservice.dto.*;
import com.saad.creditservice.entities.Channel;
import com.saad.creditservice.service.CreditService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/credits")
@RequiredArgsConstructor
public class CreditController {

    private final CreditService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    public CreditRequestResponse create(@Valid @RequestBody CreditRequestDto dto,
                                        @AuthenticationPrincipal Jwt jwt) {
        return CreditRequestResponse.from(
                service.create(jwt.getSubject(), dto.amount(), dto.durationMonths(), Channel.ANGULAR));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditRequestResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.mine(jwt.getSubject()).stream().map(CreditRequestResponse::from).toList();
    }

    @GetMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<CreditRequestResponse> all() {
        return service.all().stream().map(CreditRequestResponse::from).toList();
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('CONSEILLER')")
    public CreditStats stats(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.stats(from, to);
    }

    @GetMapping("/{reference}")
    public CreditRequestResponse get(@PathVariable String reference,
                                     @AuthenticationPrincipal Jwt jwt, Authentication auth) {
        boolean advisor = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CONSEILLER"));
        return CreditRequestResponse.from(service.getForUser(reference, jwt.getSubject(), advisor));
    }

    @PutMapping("/{reference}/decision")
    @PreAuthorize("hasRole('CONSEILLER')")
    public CreditRequestResponse decide(@PathVariable String reference,
                                        @Valid @RequestBody DecisionDto dto,
                                        @AuthenticationPrincipal Jwt jwt) {
        return CreditRequestResponse.from(
                service.decide(reference, dto.accepted(), dto.reason(), jwt.getSubject()));
    }
}