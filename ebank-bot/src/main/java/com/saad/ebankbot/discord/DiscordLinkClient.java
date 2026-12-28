package com.saad.ebankbot.discord;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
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
    private final String tokenUrl;
    private final String clientId;
    private final String clientSecret;
    private final ObjectMapper mapper = new ObjectMapper();

    private volatile String cachedToken;
    private volatile Instant tokenExpiresAt = Instant.EPOCH;

    public DiscordLinkClient(RestClient.Builder builder,
                             @Value("${bot.gateway-url:http://localhost:9999}") String gatewayUrl,
                             @Value("${bot.keycloak-token-url:http://localhost:8180/realms/ebank-app-realm/protocol/openid-connect/token}") String tokenUrl,
                             @Value("${bot.client-id:ebank-bot}") String clientId,
                             @Value("${bot.client-secret}") String clientSecret) {
        this.http = builder.build();
        this.gatewayUrl = gatewayUrl;
        this.tokenUrl = tokenUrl;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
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
            invalidateToken();
            return call.apply(botToken());
        }
    }

    private String botToken() {
        if (cachedToken != null && Instant.now().isBefore(tokenExpiresAt)) {
            return cachedToken;
        }
        synchronized (this) {
            if (cachedToken != null && Instant.now().isBefore(tokenExpiresAt)) {
                return cachedToken;
            }
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "client_credentials");
            form.add("client_id", clientId);
            form.add("client_secret", clientSecret);
            try {
                String response = http.post()
                        .uri(tokenUrl)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .body(form)
                        .retrieve()
                        .body(String.class);
                JsonNode json = mapper.readTree(response == null ? "{}" : response);
                String token = json.path("access_token").asText("");
                if (token.isBlank()) {
                    throw new DiscordLinkException(502, "Bot authentication failed");
                }
                long expiresIn = json.path("expires_in").asLong(60);
                cachedToken = token;
                tokenExpiresAt = Instant.now().plusSeconds(Math.max(1, expiresIn - 30));
                return token;
            } catch (RestClientResponseException e) {
                throw new DiscordLinkException(502, "Bot authentication failed");
            } catch (RestClientException e) {
                throw new DiscordLinkException(503, "Authentication service unavailable");
            }
        }
    }

    private void invalidateToken() {
        synchronized (this) {
            cachedToken = null;
            tokenExpiresAt = Instant.EPOCH;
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
