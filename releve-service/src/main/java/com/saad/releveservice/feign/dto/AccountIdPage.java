package com.saad.releveservice.feign.dto;

import java.util.List;

public record AccountIdPage(
        List<String> accountIds,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}
