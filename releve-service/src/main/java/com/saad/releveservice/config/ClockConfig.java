package com.saad.releveservice.config;

import com.saad.releveservice.service.StatementMonths;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.system(StatementMonths.ZONE);
    }
}
