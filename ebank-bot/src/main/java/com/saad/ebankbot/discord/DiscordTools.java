package com.saad.ebankbot.discord;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Only client-scoped credit tools are exposed to the Discord agent, and the linked
 * customer id is injected in code so the model can never choose another customer.
 */
@Component
public class DiscordTools {

    /** Explicit allowlist: advisor tools and unscoped customer/account tools are never exposed. */
    static final Set<String> CLIENT_TOOL_NAMES = Set.of(
            "createCreditRequest", "myCreditRequests", "getCreditRequest");

    private static final String CUSTOMER_ID = "customerId";

    private final ToolCallbackProvider mcpTools;
    private final ObjectMapper mapper = new ObjectMapper();

    public DiscordTools(ToolCallbackProvider mcpTools) {
        this.mcpTools = mcpTools;
    }

    public List<ToolCallback> forCustomer(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            return List.of();
        }
        return Arrays.stream(mcpTools.getToolCallbacks())
                .filter(callback -> CLIENT_TOOL_NAMES.contains(callback.getToolDefinition().name()))
                .<ToolCallback>map(callback -> new CustomerBoundToolCallback(callback, customerId, mapper))
                .toList();
    }

    static final class CustomerBoundToolCallback implements ToolCallback {

        private final ToolCallback delegate;
        private final String customerId;
        private final ObjectMapper mapper;
        private final ToolDefinition definition;

        CustomerBoundToolCallback(ToolCallback delegate, String customerId, ObjectMapper mapper) {
            this.delegate = delegate;
            this.customerId = customerId;
            this.mapper = mapper;
            ToolDefinition original = delegate.getToolDefinition();
            this.definition = ToolDefinition.builder()
                    .name(original.name())
                    .description(original.description())
                    .inputSchema(withoutCustomerId(original.inputSchema()))
                    .build();
        }

        @Override
        public ToolDefinition getToolDefinition() {
            return definition;
        }

        @Override
        public ToolMetadata getToolMetadata() {
            return delegate.getToolMetadata();
        }

        @Override
        public String call(String toolInput) {
            return call(toolInput, null);
        }

        @Override
        public String call(String toolInput, ToolContext toolContext) {
            ObjectNode arguments;
            try {
                JsonNode parsed = (toolInput == null || toolInput.isBlank())
                        ? mapper.createObjectNode()
                        : mapper.readTree(toolInput);
                if (!parsed.isObject()) {
                    throw new IllegalArgumentException("Tool input must be a JSON object");
                }
                arguments = (ObjectNode) parsed;
            } catch (IllegalArgumentException e) {
                throw e;
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid tool input", e);
            }
            arguments.put(CUSTOMER_ID, customerId);
            String boundInput = mapper.writeValueAsString(arguments);
            return toolContext == null
                    ? delegate.call(boundInput)
                    : delegate.call(boundInput, toolContext);
        }

        private String withoutCustomerId(String schema) {
            JsonNode root = mapper.readTree(schema);
            if (root instanceof ObjectNode object) {
                if (object.get("properties") instanceof ObjectNode properties) {
                    properties.remove(CUSTOMER_ID);
                }
                if (object.get("required") instanceof ArrayNode required) {
                    for (int i = required.size() - 1; i >= 0; i--) {
                        if (CUSTOMER_ID.equals(required.get(i).asText())) {
                            required.remove(i);
                        }
                    }
                }
            }
            return mapper.writeValueAsString(root);
        }
    }
}
