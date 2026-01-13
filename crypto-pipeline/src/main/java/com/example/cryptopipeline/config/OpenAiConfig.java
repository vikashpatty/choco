package com.example.cryptopipeline.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.openai.OpenAiChatClient;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring AI configuration for LLM integration.
 * Configures OpenAI chat client for market sentiment analysis.
 */
@Slf4j
@Configuration
public class OpenAiConfig {

    @Value("${spring.ai.openai.api-key}")
    private String openAiApiKey;

    @Value("${spring.ai.openai.chat.options.model:gpt-4-turbo}")
    private String model;

    @Value("${spring.ai.openai.chat.options.temperature:0.7}")
    private Double temperature;

    /**
     * Creates OpenAiApi bean for API communication.
     *
     * @return Configured OpenAiApi instance
     */
    @Bean
    public OpenAiApi openAiApi() {
        log.info("Creating OpenAiApi bean with model: {}", model);
        return new OpenAiApi(openAiApiKey);
    }

    /**
     * Creates OpenAiChatClient bean for chat completions.
     * Uses GPT-4 for superior reasoning about market data.
     *
     * @param openAiApi The OpenAiApi bean
     * @return Configured OpenAiChatClient
     */
    @Bean
    public OpenAiChatClient openAiChatClient(OpenAiApi openAiApi) {
        log.info("Creating OpenAiChatClient with temperature: {}", temperature);
        return new OpenAiChatClient(openAiApi);
    }
}
