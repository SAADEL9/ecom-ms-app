package com.saad.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

@Service
public class EbankAiAgent {

    private static final String SYSTEM_PROMPT = """
            Vous êtes un assistant qui se charge de répondre aux questions de l'utilisateur
            à propos des clients, des comptes bancaires et des demandes de crédit, en fonction du contexte fourni.
            Pour les outils de crédit, utilisez uniquement le customer id fourni dans le contexte de session.
            Si aucun contexte n'est fourni, répondez JE NE SAIS PAS.
            """;

    private ChatClient chatClient;

    public EbankAiAgent(ChatClient.Builder chatClient,
                        ChatMemory chatMemory, ToolCallbackProvider tools) {
        this.chatClient = chatClient
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultTools(tools)
                .build();
    }

    public String chat(Prompt prompt, String conversationId) {
        return chat(prompt, conversationId, "Aucun compte Keycloak n'est lié à cette session.");
    }

    public String chat(Prompt prompt, String conversationId, String userContext) {
        return chatClient.prompt(prompt)
                .system(SYSTEM_PROMPT + "\nContexte de session:\n" + userContext)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call().content();
    }
}
