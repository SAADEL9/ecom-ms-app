package com.saad.creditservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record DiscordLinkRequest(
        @NotBlank String code,
        @NotBlank @Pattern(regexp = "\\d{1,32}", message = "discordUserId must be a numeric Discord id")
        String discordUserId) {}
