package com.saad.ebankbot.discord;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

/** Persists Discord user id -> linked Keycloak identity in a properties file. */
@Component
public class DiscordLinkStore {

    public record LinkedAccount(String customerId, String username, List<String> roles) {
    }

    private final Path file;
    private final Properties properties = new Properties();
    private final Map<String, LinkedAccount> links = new ConcurrentHashMap<>();

    public DiscordLinkStore(@Value("${bot.links-file:./discord-links.properties}") String path) {
        this.file = Path.of(path);
        load();
    }

    public LinkedAccount get(String discordId) {
        return links.get(discordId);
    }

    public synchronized void put(String discordId, LinkedAccount account) {
        links.put(discordId, account);
        persist();
    }

    public synchronized void remove(String discordId) {
        if (links.remove(discordId) != null) {
            persist();
        }
    }

    private void load() {
        if (!Files.exists(file)) {
            return;
        }
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        for (String discordId : properties.stringPropertyNames()) {
            String[] parts = properties.getProperty(discordId).split("\\|", 3);
            if (parts.length == 3) {
                List<String> roles = parts[2].isBlank() ? List.of() : List.of(parts[2].split(","));
                links.put(discordId, new LinkedAccount(parts[0], parts[1], roles));
            }
        }
    }

    private void persist() {
        properties.clear();
        links.forEach((id, a) -> properties.setProperty(id,
                a.customerId() + "|" + a.username() + "|" + String.join(",", a.roles())));
        try (OutputStream out = Files.newOutputStream(file)) {
            properties.store(out, "Discord -> Keycloak account links");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
