package com.saad.ebankbot.discord;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.DefaultToolDefinition;
import org.springframework.ai.tool.definition.ToolDefinition;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class DiscordToolsTest {

    private static final String SCHEMA = """
            {"type":"object","properties":{
              "customerId":{"type":"string","description":"Keycloak sub"},
              "amount":{"type":"number"},
              "durationMonths":{"type":"integer"}
            },"required":["customerId","amount","durationMonths"]}
            """;

    private static final List<String> ALL_TOOL_NAMES = List.of(
            "createCreditRequest", "myCreditRequests", "getCreditRequest",
            "allCreditRequests", "decideCreditRequest", "creditStats",
            "getAllCustomers", "findCustomerById", "saveCustomer",
            "getAllBankAccounts", "getBankAccountById", "save");

    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, FakeCallback> callbacks = new LinkedHashMap<>();

    DiscordToolsTest() {
        for (String name : ALL_TOOL_NAMES) {
            callbacks.put(name, new FakeCallback(name, SCHEMA));
        }
    }

    private DiscordTools discordTools() {
        ToolCallbackProvider provider = () -> callbacks.values().toArray(new ToolCallback[0]);
        return new DiscordTools(provider);
    }

    @Test
    void onlyClientScopedCreditToolsAreExposed() {
        List<ToolCallback> tools = discordTools().forCustomer("sub-1");

        Set<String> names = tools.stream()
                .map(t -> t.getToolDefinition().name())
                .collect(Collectors.toSet());
        assertEquals(Set.of("createCreditRequest", "myCreditRequests", "getCreditRequest"), names);
        assertTrue(tools.stream().noneMatch(t -> t.getToolDefinition().name().contains("allCredit")));
        assertTrue(tools.stream().noneMatch(t -> t.getToolDefinition().name().contains("decide")));
        assertTrue(tools.stream().noneMatch(t -> t.getToolDefinition().name().contains("stats")));
        assertEquals(3, tools.size());
    }

    @Test
    void customerIdIsRemovedFromTheAdvertisedSchema() {
        for (ToolCallback tool : discordTools().forCustomer("sub-1")) {
            JsonNode schema = mapper.readTree(tool.getToolDefinition().inputSchema());
            assertNull(schema.get("properties").get("customerId"));
            assertNotNull(schema.get("properties").get("amount"));
            List<String> required = new java.util.ArrayList<>();
            schema.get("required").forEach(n -> required.add(n.asText()));
            assertFalse(required.contains("customerId"));
            assertTrue(required.contains("amount"));
        }
    }

    @Test
    void customerIdIsAlwaysInjectedInCodeEvenIfModelSendsAnotherOne() {
        List<ToolCallback> tools = discordTools().forCustomer("sub-1");
        ToolCallback create = tools.stream()
                .filter(t -> t.getToolDefinition().name().equals("createCreditRequest"))
                .findFirst().orElseThrow();

        create.call("{\"customerId\":\"victim-sub\",\"amount\":500,\"durationMonths\":12}");

        JsonNode sent = mapper.readTree(callbacks.get("createCreditRequest").lastInput.get());
        assertEquals("sub-1", sent.get("customerId").asText());
        assertEquals(500, sent.get("amount").asInt());
        assertEquals(12, sent.get("durationMonths").asInt());

        create.call("{\"amount\":100,\"durationMonths\":6}");
        JsonNode sentWithoutId = mapper.readTree(callbacks.get("createCreditRequest").lastInput.get());
        assertEquals("sub-1", sentWithoutId.get("customerId").asText());
    }

    @Test
    void blankCustomerOrNonObjectInputIsRejected() {
        assertTrue(discordTools().forCustomer(" ").isEmpty());
        assertTrue(discordTools().forCustomer(null).isEmpty());

        ToolCallback callback = discordTools().forCustomer("sub-1").getFirst();
        assertThrows(IllegalArgumentException.class, () -> callback.call("[1,2,3]"));
    }

    @Test
    void toolMetadataIsDelegated() {
        ToolCallback callback = discordTools().forCustomer("sub-1").getFirst();
        assertNotNull(callback.getToolMetadata());
    }

    private static final class FakeCallback implements ToolCallback {
        private final String name;
        private final String schema;
        final AtomicReference<String> lastInput = new AtomicReference<>();

        FakeCallback(String name, String schema) {
            this.name = name;
            this.schema = schema;
        }

        @Override
        public ToolDefinition getToolDefinition() {
            return DefaultToolDefinition.builder()
                    .name(name)
                    .description("fake " + name)
                    .inputSchema(schema)
                    .build();
        }

        @Override
        public String call(String toolInput) {
            lastInput.set(toolInput);
            return "ok";
        }

        @Override
        public String call(String toolInput, ToolContext toolContext) {
            return call(toolInput);
        }
    }
}
