package com.saad.ebankbot.discord;

import com.saad.ebankbot.agents.EbankAiAgent;
import com.zgamelogic.discord.annotations.DiscordController;
import com.zgamelogic.discord.annotations.DiscordMapping;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import org.springframework.ai.chat.prompt.Prompt;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@DiscordController
public class DiscordBot {

    private final EbankAiAgent ebankAiAgent;
    private final KeycloakLinkService linkService;
    private final DiscordLinkStore linkStore;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    public DiscordBot(EbankAiAgent ebankAiAgent, KeycloakLinkService linkService, DiscordLinkStore linkStore) {
        this.ebankAiAgent = ebankAiAgent;
        this.linkService = linkService;
        this.linkStore = linkStore;
    }

    @DiscordMapping
    private void perform(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) return;
        String query = event.getMessage().getContentRaw().trim();
        if (query.equals("!link")) {
            link(event);
            return;
        }
        if (query.equals("!unlink")) {
            linkStore.remove(event.getAuthor().getId());
            event.getChannel().sendMessage("Discord account unlinked.").queue();
            return;
        }
        executor.submit(() -> {
            try {
                DiscordLinkStore.LinkedAccount account = linkStore.get(event.getAuthor().getId());
                String context = account == null
                        ? "This Discord user has no linked Keycloak account. For any credit request or credit status question, ask them to run the !link command first."
                        : "The current Discord user is linked to Keycloak customer id \"" + account.customerId()
                        + "\" (username " + account.username() + ", roles " + account.roles() + "). "
                        + "Always pass this customer id to credit tools and never invent another one. "
                        + "Only use advisor-only credit tools if CONSEILLER is in the user's roles.";
                String response = ebankAiAgent.chat(new Prompt(query), event.getChannel().getId(), context);
                event.getChannel().sendMessage(response).queue();
            } catch (Exception e) {
                event.getChannel().sendMessage("Error: " + e.getMessage()).queue();
            }
        });
    }

    private void link(MessageReceivedEvent event) {
        String discordId = event.getAuthor().getId();
        executor.submit(() -> {
            try {
                KeycloakLinkService.DeviceAuth auth = linkService.startDeviceFlow();
                event.getChannel().sendMessage("To link your Keycloak account, open " + auth.verificationUri()
                        + " and enter code " + auth.userCode() + ". I will confirm here once you are logged in.").queue();
                DiscordLinkStore.LinkedAccount account = linkService.awaitLink(auth);
                linkStore.put(discordId, account);
                event.getChannel().sendMessage("Linked Discord account to Keycloak user " + account.username()
                        + " (id " + account.customerId() + ").").queue();
            } catch (Exception e) {
                event.getChannel().sendMessage("Keycloak link failed: " + e.getMessage()).queue();
            }
        });
    }
}
