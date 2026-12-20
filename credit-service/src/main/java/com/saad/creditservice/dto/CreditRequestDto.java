package com.saad.creditservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreditRequestDto(
        @NotNull @DecimalMin(value = "1.00", message = "amount must be positive") BigDecimal amount,
        @Min(1) @Max(360) int durationMonths) {}