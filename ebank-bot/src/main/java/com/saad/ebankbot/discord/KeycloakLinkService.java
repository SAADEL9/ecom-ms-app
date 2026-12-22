package com.saad.ebankbot.discord;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Links a Discord user to a Keycloak account using the OAuth 2.0 Device Authorization Grant.
 * Requires "OAuth 2.0 Device Authorization Grant Enabled" on the Keycloak client.
 */
@Service
public class KeycloakLinkService {

    public record DeviceAuth(String deviceCode, String userCode, String verificationUri, int intervalSeconds, int expiresInSeconds) {
    }

    private final RestClient client;
    private final String realm;
    private final String clientId;
    private final ObjectMapper mapper = new ObjectMapper();

    public KeycloakLinkService(@Value("${keycloak.url:http://localhost:8180}") String url,
                               @Value("${keycloak.realm:ebank-app-realm}") String realm,
                               @Value("${keycloak.client-id:ebank-angular}") String clientId) {
        this.client = RestClient.builder().baseUrl(url).build();
        this.realm = realm;
        this.clientId = clientId;
    }

    public DeviceAuth startDeviceFlow() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", clientId);
        form.add("scope", "openid profile email");
        Map<String, Object> body = client.post()
                .uri("/realms/{realm}/protocol/openid-connect/auth/device", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(Map.class);
        String verify = str(body.get("verification_uri_complete"));
        if (verify == null || verify.isBlank()) {
            verify = str(body.get("verification_uri"));
        }
        return new DeviceAuth(
                str(body.get("device_code")),
                str(body.get("user_code")),
                verify,
                intValue(body.get("interval"), 5),
                intValue(body.get("expires_in"), 300));
    }

    public DiscordLinkStore.LinkedAccount awaitLink(DeviceAuth auth) throws InterruptedException {
        long deadline = System.currentTimeMillis() + auth.expiresInSeconds() * 1000L;
        long waitMillis = auth.intervalSeconds() * 1000L;
        while (System.currentTimeMillis() < deadline) {
            Thread.sleep(waitMillis);
            Map<String, Object> body = pollToken(auth.deviceCode());
            String error = str(body.get("error"));
            if ("authorization_pending".equals(error)) {
                continue;
            }
            if ("slow_down".equals(error)) {
                waitMillis += 5000;
                continue;
            }
            if (body.get("access_token") != null) {
                return fromToken(str(body.get("access_token")));
            }
            throw new IllegalStateException(error == null ? "unexpected Keycloak response" : error);
        }
        throw new IllegalStateException("link code expired, run !link again");
    }

    private Map<String, Object> pollToken(String deviceCode) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "urn:ietf:params:oauth:grant-type:device_code");
        form.add("device_code", deviceCode);
        form.add("client_id", clientId);
        try {
            return client.post()
                    .uri("/realms/{realm}/protocol/openid-connect/token", realm)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
        } catch (RestClientResponseException e) {
            try {
                return mapper.readValue(e.getResponseBodyAsString(), Map.class);
            } catch (Exception parseFailure) {
                throw new IllegalStateException("Keycloak token endpoint returned HTTP " + e.getStatusCode().value());
            }
        }
    }

    @SuppressWarnings("unchecked")
    private DiscordLinkStore.LinkedAccount fromToken(String accessToken) {
        try {
            String[] parts = accessToken.split("\\.");
            byte[] payload = Base64.getUrlDecoder().decode(parts[1]);
            Map<String, Object> claims = mapper.readValue(new String(payload, StandardCharsets.UTF_8), Map.class);
            String customerId = str(claims.get("sub"));
            String username = str(claims.get("preferred_username"));
            List<String> roles = List.of();
            if (claims.get("realm_access") instanceof Map<?, ?> realmAccess
                    && realmAccess.get("roles") instanceof List<?> list) {
                roles = list.stream().map(String::valueOf).toList();
            }
            return new DiscordLinkStore.LinkedAccount(customerId, username == null ? customerId : username, roles);
        } catch (Exception e) {
            throw new IllegalStateException("could not read Keycloak token: " + e.getMessage());
        }
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static int intValue(Object value, int fallback) {
        return value instanceof Number n ? n.intValue() : fallback;
    }
}
