package com.saad.customerservice.dto;

import jakarta.validation.constraints.NotBlank;

public record KeycloakLinkRequest(@NotBlank String keycloakSub) {
}
