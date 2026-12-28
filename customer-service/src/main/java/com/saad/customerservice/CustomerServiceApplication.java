package com.saad.customerservice;

import com.saad.customerservice.entities.Customer;
import com.saad.customerservice.service.CustomerService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class CustomerServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(CustomerServiceApplication.class, args);
	}

	@Bean
	ApplicationRunner seedDemoCustomers(CustomerService customerService) {
		return (ApplicationArguments args) -> {
			customerService.createCustomer(Customer.builder()
					.name("Client Un")
					.email("client1@ebank.test")
					.keycloakSub("bf5a5512-f992-46bb-8288-73a0960597d2")
					.build());
			customerService.createCustomer(Customer.builder()
					.name("Client Deux")
					.email("client2@ebank.test")
					.keycloakSub("91a14946-9489-4dea-af0e-1945820e2454")
					.build());
		};
	}
}
