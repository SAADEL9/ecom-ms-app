package com.saad.creditservice.dto;

import java.time.Instant;

public record DiscordLinkCodeResponse(String code, Instant expiresAt) {}
