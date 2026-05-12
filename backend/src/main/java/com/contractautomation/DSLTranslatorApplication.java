package com.contractautomation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main Spring Boot application for the DSL to Solidity Translator.
 * 
 * This application provides a deterministic, rule-based translation service
 * that converts Domain-Specific Language (DSL) contracts into equivalent
 * Solidity smart contracts without using AI or LLM services.
 */
@SpringBootApplication
public class DSLTranslatorApplication {

    public static void main(String[] args) {
        SpringApplication.run(DSLTranslatorApplication.class, args);
    }
}
