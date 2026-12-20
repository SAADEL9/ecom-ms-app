package com.saad.creditservice.dto;

import jakarta.validation.constraints.NotNull;

public record DecisionDto(@NotNull Boolean accepted, String reason) {}