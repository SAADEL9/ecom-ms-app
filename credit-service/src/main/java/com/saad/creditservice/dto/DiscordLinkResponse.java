package com.saad.creditservice.dto;

import java.time.Instant;

public record DiscordLinkResponse(String customerId, String discordUserId, Instant linkedAt) {}
