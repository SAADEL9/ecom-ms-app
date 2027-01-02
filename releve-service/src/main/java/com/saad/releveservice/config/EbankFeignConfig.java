package com.saad.releveservice.config;

import com.saad.releveservice.service.ReleveTokenProvider;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;

/**
 * Feign configuration for ebank-service only: authenticates with the releve-service
 * client-credentials token. Intentionally not annotated with @Configuration so it is
 * not picked up by the main component scan and applied to other Feign clients.
 */
public class EbankFeignConfig {

    @Bean
    RequestInterceptor serviceTokenInterceptor(ReleveTokenProvider tokens) {
        return template -> template.header(HttpHeaders.AUTHORIZATION, "Bearer " + tokens.token());
    }
}
