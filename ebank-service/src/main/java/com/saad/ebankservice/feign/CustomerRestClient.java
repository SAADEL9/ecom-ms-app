package com.saad.ebankservice.feign;

import com.saad.ebankservice.model.Customer;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name="customer-service")

public interface CustomerRestClient {
    @GetMapping("/customers/{id}")
    @CircuitBreaker(name = "customerservice",fallbackMethod = "getDefaultCustomer")
    Customer getCustomerById(@PathVariable Long id);
    default Customer getDefaultCustomer(Long id , Exception e )
    {
        return new Customer(id,"not available ","not available");
    }

    @GetMapping("/customers/me")
    @CircuitBreaker(name = "customerservice", fallbackMethod = "getDefaultCurrentCustomer")
    Customer getCurrentCustomer();
    default Customer getDefaultCurrentCustomer(Exception e) {
        return null;
    }
}
