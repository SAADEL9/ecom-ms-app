package com.saad.releveservice.dto;

public record JobTriggerResponse(
        long executionId,
        String month,
        String status) {
}
