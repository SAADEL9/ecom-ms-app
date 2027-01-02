package com.saad.releveservice.feign.dto;

public record CustomerSummary(
        Long id,
        String name,
        String email,
        String keycloakSub) {
}
