package com.saad.releveservice.service;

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

/** Fetches and caches the releve-service Keycloak client-credentials token. */
@Service
public class ReleveTokenProvider {

    public static class ReleveAuthException extends RuntimeException {
        private final int status;

        public ReleveAuthException(int status, String message) {
            super(message);
            this.status = status;
        }

        public int getStatus() {
            return status;
        }
    }

    private final RestClient http;
    private final String tokenUrl;
    private final String clientId;
    private final String clientSecret;
    private final ObjectMapper mapper = new ObjectMapper();

    private volatile String cachedToken;
    private volatile Instant tokenExpiresAt = Instant.EPOCH;

    public ReleveTokenProvider(RestClient.Builder builder,
                               @Value("${releve.keycloak-token-url:http://localhost:8180/realms/ebank-app-realm/protocol/openid-connect/token}") String tokenUrl,
                               @Value("${releve.client-id:releve-service}") String clientId,
                               @Value("${releve.client-secret:}") String clientSecret) {
        this.http = builder.build();
        this.tokenUrl = tokenUrl;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public String token() {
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
                    throw new ReleveAuthException(502, "Statement service authentication failed");
                }
                long expiresIn = json.path("expires_in").asLong(60);
                cachedToken = token;
                tokenExpiresAt = Instant.now().plusSeconds(Math.max(1, expiresIn - 30));
                return token;
            } catch (RestClientResponseException e) {
                throw new ReleveAuthException(502, "Statement service authentication failed");
            } catch (RestClientException e) {
                throw new ReleveAuthException(503, "Authentication service unavailable");
            }
        }
    }

    public void invalidate() {
        synchronized (this) {
            cachedToken = null;
            tokenExpiresAt = Instant.EPOCH;
        }
    }
}
