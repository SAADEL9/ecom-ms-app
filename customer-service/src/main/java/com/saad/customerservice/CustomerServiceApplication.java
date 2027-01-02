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
			seedCustomer(customerService, "Client Un", "client1@ebank.test",
					"bf5a5512-f992-46bb-8288-73a0960597d2");
			seedCustomer(customerService, "Client Deux", "client2@ebank.test",
					"91a14946-9489-4dea-af0e-1945820e2454");
		};
	}

	private static void seedCustomer(CustomerService customerService, String name, String email, String keycloakSub) {
		if (customerService.findByKeycloakSub(keycloakSub).isEmpty()) {
			customerService.createCustomer(Customer.builder()
					.name(name)
					.email(email)
					.keycloakSub(keycloakSub)
					.build());
		}
	}
}
