package com.saad.creditservice.controller;

import com.saad.creditservice.dto.CreditNotificationResponse;
import com.saad.creditservice.service.CreditNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class CreditNotificationController {

    private final CreditNotificationService service;

    @GetMapping
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditNotificationResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.forCustomer(jwt.getSubject()).stream().map(CreditNotificationResponse::from).toList();
    }
}
