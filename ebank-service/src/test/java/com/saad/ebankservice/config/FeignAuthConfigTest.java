package com.saad.ebankservice.config;

import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeignAuthConfigTest {

    @AfterEach
    void clearRequestAttributes() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void copiesAuthorizationHeaderToDownstreamRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer advisor-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        RequestTemplate template = new RequestTemplate();
        new FeignAuthConfig().bearerTokenInterceptor().apply(template);

        assertEquals("Bearer advisor-token", template.headers().get("Authorization").iterator().next());
    }

    @Test
    void omitsHeaderWhenThereIsNoCurrentRequest() {
        RequestTemplate template = new RequestTemplate();
        new FeignAuthConfig().bearerTokenInterceptor().apply(template);

        assertTrue(template.headers().isEmpty());
    }
}
