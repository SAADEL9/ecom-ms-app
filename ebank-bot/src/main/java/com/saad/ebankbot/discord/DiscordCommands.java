package com.saad.ebankbot.discord;

import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DiscordCommands {

    @Bean
    CommandData linkCommand() {
        return Commands.slash("link", "Link your Discord account to your E-Bank client account")
                .addOption(OptionType.STRING, "code", "The linking code shown in the E-Bank Angular app", true);
    }
}
