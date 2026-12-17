package com.clinicflow.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class TimeConfig {

    /** UTC: only the instant matters. Local dates always use the tenant's timezone (ADR-003). */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
