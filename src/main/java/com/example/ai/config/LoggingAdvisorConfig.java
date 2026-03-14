package com.example.ai.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures a custom logging advisor that logs before and after each LLM call.
 * This provides observability into what prompts are sent and what responses come back.
 *
 * Spring AI 2.0 also provides a built-in SimpleLoggerAdvisor, but this custom one
 * demonstrates how to build your own advisor with detailed logging.
 */
@Configuration
public class LoggingAdvisorConfig {

    @Bean
    public CustomLoggerAdvisor customLoggerAdvisor() {
        return new CustomLoggerAdvisor();
    }

    /**
     * A custom CallAdvisor that logs request/response details for every LLM interaction.
     * Implements the Spring AI 2.0 CallAdvisor interface.
     */
    public static class CustomLoggerAdvisor implements CallAdvisor {

        private static final Logger log = LoggerFactory.getLogger(CustomLoggerAdvisor.class);

        @Override
        public String getName() {
            return "CustomLoggerAdvisor";
        }

        @Override
        public int getOrder() {
            return 0; // Execute first in the advisor chain
        }

        @Override
        public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {

            // --- BEFORE LLM CALL ---
            log.info("========== LLM CALL START ==========");

            var prompt = request.prompt();
            if (prompt != null && prompt.getInstructions() != null) {
                prompt.getInstructions().forEach(msg ->
                        log.info(">> [{}] {}", msg.getMessageType(),
                                msg.getText() != null && msg.getText().length() > 300
                                        ? msg.getText().substring(0, 300) + "..."
                                        : msg.getText())
                );
            }

            log.info(">> Context Keys: {}", request.context().keySet());

            // Execute the chain (calls the LLM)
            long startTime = System.currentTimeMillis();
            ChatClientResponse response = chain.nextCall(request);
            long duration = System.currentTimeMillis() - startTime;

            // --- AFTER LLM CALL ---
            String responseContent = "No response content";
            if (response.chatResponse() != null && response.chatResponse().getResult() != null) {
                responseContent = response.chatResponse().getResult().getOutput().getText();
            }

            log.info("<< LLM Response ({}ms): {}", duration,
                    responseContent != null && responseContent.length() > 500
                            ? responseContent.substring(0, 500) + "..."
                            : responseContent);

            if (response.chatResponse() != null && response.chatResponse().getMetadata() != null) {
                var usage = response.chatResponse().getMetadata().getUsage();
                if (usage != null) {
                    log.info("<< Token Usage - Prompt: {}, Completion: {}, Total: {}",
                            usage.getPromptTokens(),
                            usage.getCompletionTokens(),
                            usage.getTotalTokens());
                }
            }

            log.info("========== LLM CALL END ({}ms) ==========", duration);

            return response;
        }
    }
}
