package com.saad.ebankbot.discord;

import com.saad.ebankbot.agents.EbankAiAgent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolves the linked client from the database on every message, injects that customer
 * id into the tools, and keeps chat memory separated per Discord user.
 */
@Service
public class DiscordChatService {

    public static final String LINK_INSTRUCTIONS =
            "Your Discord account is not linked to an E-Bank client account. "
                    + "Open the E-Bank Angular app, sign in as a CLIENT, click \"Link Discord\" to get a code, "
                    + "then run /link code:<code> here.";

    private static final Logger log = LoggerFactory.getLogger(DiscordChatService.class);

    private final DiscordLinkClient linkClient;
    private final DiscordTools discordTools;
    private final EbankAiAgent ebankAiAgent;
    private final ChatMemory chatMemory;
    /** Only remembers which conversation to clear on change; never used as a link source of truth. */
    private final Map<String, String> memoryOwners = new ConcurrentHashMap<>();

    public DiscordChatService(DiscordLinkClient linkClient, DiscordTools discordTools,
                              EbankAiAgent ebankAiAgent, ChatMemory chatMemory) {
        this.linkClient = linkClient;
        this.discordTools = discordTools;
        this.ebankAiAgent = ebankAiAgent;
        this.chatMemory = chatMemory;
    }

    public String handleMessage(String discordUserId, String text) {
        Optional<String> linked;
        try {
            linked = linkClient.findCustomerId(discordUserId);
        } catch (RuntimeException e) {
            log.warn("Discord link lookup failed for {}", discordUserId, e);
            return LINK_INSTRUCTIONS;
        }
        if (linked.isEmpty()) {
            forgetConversation(discordUserId);
            return LINK_INSTRUCTIONS;
        }

        String customerId = linked.get();
        String previous = memoryOwners.put(discordUserId, customerId);
        if (previous != null && !previous.equals(customerId)) {
            chatMemory.clear(conversationId(discordUserId, previous));
        }

        List<ToolCallback> tools = discordTools.forCustomer(customerId);
        String conversationId = conversationId(discordUserId, customerId);
        return ebankAiAgent.chat(new Prompt(text), conversationId,
                "Linked Keycloak customer id: " + customerId, tools);
    }

    /** Called after a successful /link so old memory is dropped immediately. */
    public void onLinked(String discordUserId) {
        forgetConversation(discordUserId);
    }

    private void forgetConversation(String discordUserId) {
        String previous = memoryOwners.remove(discordUserId);
        if (previous != null) {
            chatMemory.clear(conversationId(discordUserId, previous));
        }
    }

    static String conversationId(String discordUserId, String customerId) {
        return "discord:" + discordUserId + ":" + customerId;
    }
}
