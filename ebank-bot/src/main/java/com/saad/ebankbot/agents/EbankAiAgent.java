package com.saad.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EbankAiAgent {

    private static final String LEGACY_SYSTEM_PROMPT = """
            Vous êtes un assistant qui se charge de répondre aux questions de l'utilisateur
            à propos des clients, des comptes bancaires et des demandes de crédit, en fonction du contexte fourni.
            Pour les outils de crédit, utilisez uniquement le customer id fourni dans le contexte de session.
            Si aucun contexte n'est fourni, répondez JE NE SAIS PAS.
            """;

    private static final String DISCORD_SYSTEM_PROMPT = """
            Vous êtes un assistant qui se charge de répondre aux questions de l'utilisateur
            à propos des clients, des comptes bancaires et des demandes de crédit, en fonction du contexte fourni.
            L'identité du client (customer id) est injectée automatiquement par le système dans les outils.
            Ne demandez jamais de customer id et ne tentez jamais d'agir pour un autre client.
            Si aucun outil n'est fourni pour la session, répondez que la demande nécessite un compte client lié.
            Si aucun contexte n'est fourni, répondez JE NE SAIS PAS.
            """;

    private final ChatClient chatClient;
    private final ToolCallbackProvider allTools;

    public EbankAiAgent(ChatClient.Builder chatClient, ChatMemory chatMemory, ToolCallbackProvider allTools) {
        this.chatClient = chatClient
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
        this.allTools = allTools;
    }

    /** Existing web endpoint behaviour: all MCP tools, no linked-customer context. */
    public String chat(Prompt prompt, String conversationId) {
        return chatClient.prompt(prompt)
                .system(LEGACY_SYSTEM_PROMPT)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .tools(allTools)
                .call().content();
    }

    /** Discord path: only the tool callbacks explicitly passed in are exposed. */
    public String chat(Prompt prompt, String conversationId, String userContext, List<ToolCallback> tools) {
        var spec = chatClient.prompt(prompt)
                .system(DISCORD_SYSTEM_PROMPT + "\nContexte de session:\n" + userContext)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId));
        if (tools != null && !tools.isEmpty()) {
            spec.tools(tools);
        }
        return spec.call().content();
    }
}
