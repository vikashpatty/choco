package com.example.cryptopipeline;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Spring Boot application entry point for the Crypto Price Pipeline.
 * 
 * Enables:
 * - Auto-configuration of Spring Boot
 * - Component scanning for Kafka producer and configuration
 * - Scheduled task execution via @EnableScheduling
 */
@SpringBootApplication
@EnableScheduling
public class CryptoPipelineApplication {

    public static void main(String[] args) {
        SpringApplication.run(CryptoPipelineApplication.class, args);
    }
}
