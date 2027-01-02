package com.saad.releveservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class ReleveServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReleveServiceApplication.class, args);
    }
}
