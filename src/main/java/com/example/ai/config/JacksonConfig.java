package com.example.ai.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Provides a Jackson 2.x ObjectMapper bean required by Spring AI's ChromaDB auto-configuration.
 * Spring Boot 4.0 ships with Jackson 3.x, but Spring AI 2.0.0-M2 still expects the 2.x ObjectMapper.
 */
@Configuration
public class JacksonConfig {

    @Bean
    @ConditionalOnMissingBean(ObjectMapper.class)
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}
