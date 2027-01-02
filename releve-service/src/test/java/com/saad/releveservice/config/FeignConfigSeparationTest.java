package com.saad.releveservice.config;

import com.saad.releveservice.feign.CustomerClient;
import com.saad.releveservice.feign.EbankClient;
import com.saad.releveservice.service.ReleveTokenProvider;
import feign.RequestTemplate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FeignConfigSeparationTest {

    @AfterEach
    void clearRequestAttributes() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void ebankClientUsesOnlyServiceClientCredentialsToken() {
        ReleveTokenProvider tokens = mock(ReleveTokenProvider.class);
        when(tokens.token()).thenReturn("service-token");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer user-jwt");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        RequestTemplate template = new RequestTemplate();
        new EbankFeignConfig().serviceTokenInterceptor(tokens).apply(template);

        assertEquals("Bearer service-token", template.headers().get("Authorization").iterator().next());
        assertEquals(1, template.headers().get("Authorization").size());
    }

    @Test
    void customerClientForwardsUserJwtAndNeverAddsServiceToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer user-jwt");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        RequestTemplate template = new RequestTemplate();
        new CustomerFeignConfig().userJwtInterceptor().apply(template);

        assertEquals("Bearer user-jwt", template.headers().get("Authorization").iterator().next());
    }

    @Test
    void customerClientOmitsAuthorizationWithoutCurrentRequest() {
        RequestTemplate template = new RequestTemplate();
        new CustomerFeignConfig().userJwtInterceptor().apply(template);

        assertTrue(template.headers().isEmpty());
    }

    @Test
    void eachFeignClientHasItsOwnSeparateConfiguration() {
        FeignClient ebank = EbankClient.class.getAnnotation(FeignClient.class);
        FeignClient customer = CustomerClient.class.getAnnotation(FeignClient.class);

        assertArrayEquals(new Class<?>[]{EbankFeignConfig.class}, ebank.configuration());
        assertArrayEquals(new Class<?>[]{CustomerFeignConfig.class}, customer.configuration());
        assertNotEquals(ebank.configuration()[0], customer.configuration()[0]);
    }
}
