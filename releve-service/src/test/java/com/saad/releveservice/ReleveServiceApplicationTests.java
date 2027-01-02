package com.saad.releveservice;

import com.saad.releveservice.feign.CustomerClient;
import com.saad.releveservice.feign.EbankClient;
import feign.RequestInterceptor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:releve-context-test-db;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.batch.jdbc.initialize-schema=always",
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false",
        "spring.cloud.config.enabled=false"
})
class ReleveServiceApplicationTests {

    @Autowired
    private ApplicationContext context;

    @Test
    void contextLoadsWithFeignClientsButNoGlobalRequestInterceptor() {
        assertNotNull(context.getBean(EbankClient.class));
        assertNotNull(context.getBean(CustomerClient.class));
        assertTrue(context.getBeansOfType(RequestInterceptor.class).isEmpty());
    }
}
