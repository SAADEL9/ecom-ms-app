package com.saad.releveservice.feign;

import com.saad.releveservice.config.CustomerFeignConfig;
import com.saad.releveservice.feign.dto.CustomerSummary;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "customer-service", configuration = CustomerFeignConfig.class)
public interface CustomerClient {

    @GetMapping("/customers/me")
    CustomerSummary getCurrentCustomer();
}
