package com.saad.creditservice.service;

import com.saad.creditservice.dto.CreditRequestResponse;
import com.saad.creditservice.dto.CreditStats;
import com.saad.creditservice.entities.Channel;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** MCP tools exposed to the Discord AI bot. Identity is resolved by the bot from its Discord-Keycloak link. */
@Service
@RequiredArgsConstructor
public class CreditMcpTools {

    private final CreditService service;

    @McpTool(description = "Create a credit request for a customer. Returns the created request with its reference.")
    public CreditRequestResponse createCreditRequest(
            @McpToolParam(description = "Keycloak customer id (sub) of the linked user") String customerId,
            @McpToolParam(description = "Requested amount, at least 1") BigDecimal amount,
            @McpToolParam(description = "Duration in months, 1 to 360") int durationMonths) {
        return CreditRequestResponse.from(service.create(customerId, amount, durationMonths, Channel.DISCORD));
    }

    @McpTool(description = "List all credit requests belonging to a customer, newest first.")
    public List<CreditRequestResponse> myCreditRequests(
            @McpToolParam(description = "Keycloak customer id (sub) of the linked user") String customerId) {
        return service.mine(customerId).stream().map(CreditRequestResponse::from).toList();
    }

    @McpTool(description = "Get a credit request by its reference, only if it belongs to the customer.")
    public CreditRequestResponse getCreditRequest(
            @McpToolParam(description = "Credit request reference, e.g. CR-20261222-ABC123") String reference,
            @McpToolParam(description = "Keycloak customer id (sub) of the linked user") String customerId) {
        return CreditRequestResponse.from(service.getForUser(reference, customerId, false));
    }

    @McpTool(description = "ADVISOR ONLY: list all credit requests, newest first.")
    public List<CreditRequestResponse> allCreditRequests() {
        return service.all().stream().map(CreditRequestResponse::from).toList();
    }

    @McpTool(description = "ADVISOR ONLY: accept or refuse a pending credit request. A reason is required when refusing.")
    public CreditRequestResponse decideCreditRequest(
            @McpToolParam(description = "Credit request reference") String reference,
            @McpToolParam(description = "true to accept, false to refuse") boolean accepted,
            @McpToolParam(description = "Refusal reason, mandatory when accepted is false", required = false) String reason,
            @McpToolParam(description = "Keycloak advisor id (sub) of the linked advisor") String advisorId) {
        return CreditRequestResponse.from(service.decide(reference, accepted, reason, advisorId));
    }

    @McpTool(description = "ADVISOR ONLY: credit request statistics for creation dates within [from, to], ISO dates optional.")
    public CreditStats creditStats(
            @McpToolParam(description = "Start date ISO yyyy-MM-dd, optional", required = false) String from,
            @McpToolParam(description = "End date ISO yyyy-MM-dd, optional", required = false) String to) {
        return service.stats(parseDate(from), parseDate(to));
    }

    private LocalDate parseDate(String value) {
        return value == null || value.isBlank() ? null : LocalDate.parse(value);
    }
}
