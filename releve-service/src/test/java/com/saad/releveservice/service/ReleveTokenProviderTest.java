package com.saad.releveservice.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ReleveTokenProviderTest {

    @Test
    void requestsClientCredentialsTokenAndCachesItUntilInvalidated() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        String tokenUrl = "http://keycloak/realms/ebank-app-realm/protocol/openid-connect/token";
        server.expect(requestTo(tokenUrl))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("grant_type=client_credentials")))
                .andExpect(content().string(containsString("client_id=releve-service")))
                .andExpect(content().string(containsString("client_secret=secret")))
                .andRespond(withSuccess("{\"access_token\":\"service-token\",\"expires_in\":60}",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo(tokenUrl))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"access_token\":\"refreshed-token\",\"expires_in\":60}",
                        MediaType.APPLICATION_JSON));

        ReleveTokenProvider provider =
                new ReleveTokenProvider(builder, tokenUrl, "releve-service", "secret");

        assertEquals("service-token", provider.token());
        assertEquals("service-token", provider.token());
        provider.invalidate();
        assertEquals("refreshed-token", provider.token());
        server.verify();
    }
}
