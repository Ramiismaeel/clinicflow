package com.clinicflow.booking;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class BookingConfig {

    @Bean
    SlotCalculator slotCalculator(Clock clock) {
        return new SlotCalculator(clock, SlotRules.DEFAULT);
    }
}
