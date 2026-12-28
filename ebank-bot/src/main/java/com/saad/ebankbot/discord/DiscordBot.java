package com.saad.ebankbot.discord;

import com.zgamelogic.discord.annotations.DiscordController;
import com.zgamelogic.discord.annotations.DiscordMapping;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@DiscordController
public class DiscordBot {

    private static final Logger log = LoggerFactory.getLogger(DiscordBot.class);

    private final DiscordChatService chatService;
    private final DiscordLinkClient linkClient;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    public DiscordBot(DiscordChatService chatService, DiscordLinkClient linkClient) {
        this.chatService = chatService;
        this.linkClient = linkClient;
    }

    @DiscordMapping
    private void perform(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) return;
        String query = event.getMessage().getContentRaw().trim();
        if (query.isEmpty() || query.equals("/link") || query.startsWith("/link ")) return;

        String discordUserId = event.getAuthor().getId();
        executor.submit(() -> {
            try {
                event.getChannel().sendMessage(chatService.handleMessage(discordUserId, query)).queue();
            } catch (Exception e) {
                log.error("Discord message handling failed for {}", discordUserId, e);
                event.getChannel().sendMessage("Something went wrong. Please try again later.").queue();
            }
        });
    }

    @DiscordMapping(Id = "link")
    private void link(SlashCommandInteractionEvent event) {
        String discordUserId = event.getUser().getId();
        String code = event.getOption("code") == null ? "" : event.getOption("code").getAsString();
        event.deferReply(true).queue(hook -> executor.submit(() -> {
            try {
                linkClient.link(code, discordUserId);
                chatService.onLinked(discordUserId);
                hook.sendMessage("Your Discord account is now linked to your E-Bank client account.").queue();
            } catch (DiscordLinkClient.DiscordLinkException e) {
                hook.sendMessage(e.getMessage()).queue();
            } catch (Exception e) {
                log.error("Discord /link failed for {}", discordUserId, e);
                hook.sendMessage("Linking failed. Please try again later.").queue();
            }
        }));
    }
}
