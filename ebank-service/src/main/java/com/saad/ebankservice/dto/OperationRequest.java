package com.saad.ebankservice.dto;

import com.saad.ebankservice.entities.OperationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OperationRequest(
        @NotBlank String accountId,
        @NotNull OperationType type,
        @Positive double amount) {
}
