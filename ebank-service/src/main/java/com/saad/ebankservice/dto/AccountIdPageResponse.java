package com.saad.ebankservice.dto;

import java.util.List;

public record AccountIdPageResponse(
        List<String> accountIds,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}
