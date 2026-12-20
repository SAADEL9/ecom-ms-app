package com.saad.creditservice.dto;

public record CreditStats(long pending, long accepted, long refused, long total,
                          Double averageDecisionSeconds) {}