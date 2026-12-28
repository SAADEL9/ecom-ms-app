package com.saad.ebankbot.discord;

import com.saad.ebankbot.agents.EbankAiAgent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.DefaultToolDefinition;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DiscordChatServiceTest {

    private static final String SCHEMA = """
            {"type":"object","properties":{"customerId":{"type":"string"},"amount":{"type":"number"}},"required":["customerId"]}
            """;

    private final ObjectMapper mapper = new ObjectMapper();
    private final DiscordLinkClient linkClient = mock(DiscordLinkClient.class);
    private final EbankAiAgent agent = mock(EbankAiAgent.class);
    private final ChatMemory chatMemory = mock(ChatMemory.class);
    private final List<CapturedCallback> callbacks = List.of(
            new CapturedCallback("createCreditRequest"),
            new CapturedCallback("myCreditRequests"),
            new CapturedCallback("getCreditRequest"),
            new CapturedCallback("allCreditRequests"),
            new CapturedCallback("decideCreditRequest"),
            new CapturedCallback("creditStats"),
            new CapturedCallback("getAllBankAccounts"));
    private final DiscordTools discordTools = new DiscordTools(
            (ToolCallbackProvider) () -> callbacks.toArray(new ToolCallback[0]));
    private final DiscordChatService service = new DiscordChatService(linkClient, discordTools, agent, chatMemory);

    @Test
    void unlinkedUserGetsLinkInstructionsAndNoToolsOrAgentCall() {
        when(linkClient.findCustomerId("u1")).thenReturn(Optional.empty());

        String reply = service.handleMessage("u1", "my credits?");

        assertEquals(DiscordChatService.LINK_INSTRUCTIONS, reply);
        verifyNoInteractions(agent);
    }

    @Test
    void failedLookupGetsLinkInstructionsAndNoToolsOrAgentCall() {
        when(linkClient.findCustomerId("u1")).thenThrow(new DiscordLinkClient.DiscordLinkException(503, "down"));

        String reply = service.handleMessage("u1", "my credits?");

        assertEquals(DiscordChatService.LINK_INSTRUCTIONS, reply);
        verifyNoInteractions(agent);
    }

    @Test
    void linkedUserGetsOnlyAllowedToolsBoundToTheirCustomerId() {
        when(linkClient.findCustomerId("u1")).thenReturn(Optional.of("sub-1"));
        when(agent.chat(any(Prompt.class), anyString(), anyString(), anyList())).thenReturn("answer");

        assertEquals("answer", service.handleMessage("u1", "hello"));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ToolCallback>> toolsCaptor = ArgumentCaptor.forClass(List.class);
        verify(agent).chat(any(Prompt.class), eq("discord:u1:sub-1"),
                eq("Linked Keycloak customer id: sub-1"), toolsCaptor.capture());
        List<ToolCallback> exposed = toolsCaptor.getValue();
        assertEquals(3, exposed.size());
        assertTrue(exposed.stream().allMatch(t -> List.of("createCreditRequest", "myCreditRequests", "getCreditRequest")
                .contains(t.getToolDefinition().name())));

        ToolCallback create = exposed.stream()
                .filter(t -> t.getToolDefinition().name().equals("createCreditRequest"))
                .findFirst().orElseThrow();
        create.call("{\"customerId\":\"other-customer\",\"amount\":10}");
        var sent = mapper.readTree(callbacks.getFirst().lastInput);
        assertEquals("sub-1", sent.get("customerId").asText());
    }

    @Test
    void conversationMemoryIsSeparatedPerDiscordUser() {
        when(linkClient.findCustomerId("u1")).thenReturn(Optional.of("sub-1"));
        when(linkClient.findCustomerId("u2")).thenReturn(Optional.of("sub-2"));
        when(agent.chat(any(Prompt.class), anyString(), anyString(), anyList())).thenReturn("ok");

        service.handleMessage("u1", "question 1");
        service.handleMessage("u2", "question 2");

        verify(agent).chat(any(Prompt.class), eq("discord:u1:sub-1"), anyString(), anyList());
        verify(agent).chat(any(Prompt.class), eq("discord:u2:sub-2"), anyString(), anyList());
    }

    @Test
    void memoryIsClearedWhenLinkedAccountChanges() {
        when(linkClient.findCustomerId("u1"))
                .thenReturn(Optional.of("sub-1"))
                .thenReturn(Optional.of("sub-2"));
        when(agent.chat(any(Prompt.class), anyString(), anyString(), anyList())).thenReturn("ok");

        service.handleMessage("u1", "first");
        service.handleMessage("u1", "second");

        verify(chatMemory).clear("discord:u1:sub-1");
        verify(agent).chat(any(Prompt.class), eq("discord:u1:sub-2"), anyString(), anyList());
    }

    @Test
    void memoryIsClearedOnUnlinkAndAfterLink() {
        when(linkClient.findCustomerId("u1"))
                .thenReturn(Optional.of("sub-1"))
                .thenReturn(Optional.empty());
        when(agent.chat(any(Prompt.class), anyString(), anyString(), anyList())).thenReturn("ok");

        service.handleMessage("u1", "first");
        String reply = service.handleMessage("u1", "after unlink");

        assertEquals(DiscordChatService.LINK_INSTRUCTIONS, reply);
        verify(chatMemory).clear("discord:u1:sub-1");
        verify(agent, times(1)).chat(any(Prompt.class), anyString(), anyString(), anyList());
    }

    @Test
    void linkSuccessClearsPreviousConversation() {
        when(linkClient.findCustomerId("u1")).thenReturn(Optional.of("sub-1"));
        when(agent.chat(any(Prompt.class), anyString(), anyString(), anyList())).thenReturn("ok");

        service.handleMessage("u1", "first");
        service.onLinked("u1");

        verify(chatMemory).clear("discord:u1:sub-1");
    }

    private static final class CapturedCallback implements ToolCallback {
        private final String name;
        String lastInput;

        CapturedCallback(String name) {
            this.name = name;
        }

        @Override
        public org.springframework.ai.tool.definition.ToolDefinition getToolDefinition() {
            return DefaultToolDefinition.builder()
                    .name(name)
                    .description("fake " + name)
                    .inputSchema(SCHEMA)
                    .build();
        }

        @Override
        public String call(String toolInput) {
            this.lastInput = toolInput;
            return "ok";
        }
    }
}
