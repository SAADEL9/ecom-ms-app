package com.saad.ebankbot.discord;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Calls the credit-service linking API through the gateway using the bot's own
 * client-credentials token. The Discord id always comes from the caller (a JDA event).
 */
@Service
public class DiscordLinkClient {

    public static class DiscordLinkException extends RuntimeException {
        private final int status;

        public DiscordLinkException(int status, String message) {
            super(message);
            this.status = status;
        }

        public int getStatus() {
            return status;
        }
    }

    private final RestClient http;
    private final String gatewayUrl;
    private final BotTokenProvider tokens;

    public DiscordLinkClient(RestClient.Builder builder,
                             @Value("${bot.gateway-url:http://localhost:9999}") String gatewayUrl,
                             BotTokenProvider tokens) {
        this.http = builder.build();
        this.gatewayUrl = gatewayUrl;
        this.tokens = tokens;
    }

    /** Returns the linked Keycloak sub for this Discord user, or empty on 404. */
    public Optional<String> findCustomerId(String discordUserId) {
        try {
            Map<?, ?> body = withBotToken(token -> http.get()
                    .uri(gatewayUrl + "/api/discord/link/{discordUserId}", discordUserId)
                    .header("Authorization", "Bearer " + token)
                    .retrieve()
                    .body(Map.class));
            Object customerId = body == null ? null : body.get("customerId");
            return customerId == null ? Optional.empty() : Optional.of(customerId.toString());
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 404) {
                return Optional.empty();
            }
            throw new DiscordLinkException(e.getStatusCode().value(),
                    "Link lookup failed (HTTP " + e.getStatusCode().value() + ")");
        } catch (RestClientException e) {
            throw new DiscordLinkException(503, "Link lookup unavailable");
        }
    }

    public void link(String code, String discordUserId) {
        Map<String, String> body = Map.of(
                "code", code == null ? "" : code.trim(),
                "discordUserId", discordUserId);
        try {
            withBotToken(token -> http.post()
                    .uri(gatewayUrl + "/api/discord/link")
                    .header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class));
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            throw new DiscordLinkException(status, linkErrorMessage(status));
        } catch (RestClientException e) {
            throw new DiscordLinkException(503, "Linking is unavailable right now. Please try again later.");
        }
    }

    private <T> T withBotToken(Function<String, T> call) {
        String token = botToken();
        try {
            return call.apply(token);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() != 401) {
                throw e;
            }
            tokens.invalidate();
            return call.apply(botToken());
        }
    }

    private String botToken() {
        try {
            return tokens.token();
        } catch (BotTokenProvider.BotAuthException e) {
            throw new DiscordLinkException(e.getStatus(), e.getMessage());
        }
    }

    private static String linkErrorMessage(int status) {
        return switch (status) {
            case 400 -> "Invalid link code.";
            case 409 -> "This code was already used, or one of the accounts is already linked.";
            case 410 -> "This link code has expired. Generate a new one in the E-Bank app.";
            case 429 -> "Too many failed attempts. Please wait a few minutes and try again.";
            default -> "Linking failed (HTTP " + status + ").";
        };
    }
}
