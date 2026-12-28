package com.saad.customerservice;

import com.saad.customerservice.entities.Customer;
import com.saad.customerservice.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class CustomerServiceApplicationTests {

	@Autowired
	private CustomerRepository customerRepository;

	@Test
	void contextLoads() {
	}

	@Test
	void seedsDemoClientsMatchingKeycloak() {
		Customer client1 = customerRepository
				.findByKeycloakSub("bf5a5512-f992-46bb-8288-73a0960597d2")
				.orElseThrow();
		Customer client2 = customerRepository
				.findByKeycloakSub("91a14946-9489-4dea-af0e-1945820e2454")
				.orElseThrow();

		assertEquals("Client Un", client1.getName());
		assertEquals("client1@ebank.test", client1.getEmail());
		assertEquals("Client Deux", client2.getName());
		assertEquals("client2@ebank.test", client2.getEmail());
	}

	@Test
	void databaseRejectsDuplicateKeycloakSub() {
		String sub = "duplicate-db-sub";
		customerRepository.saveAndFlush(Customer.builder()
				.name("First").email("first@test").keycloakSub(sub).build());

		assertThrows(DataIntegrityViolationException.class, () -> customerRepository.saveAndFlush(
				Customer.builder().name("Second").email("second@test").keycloakSub(sub).build()));
		assertTrue(customerRepository.findByKeycloakSub(sub).isPresent());
	}
}
