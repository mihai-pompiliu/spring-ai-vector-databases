package com.example.ai.service;

import com.example.ai.config.LoggingAdvisorConfig.CustomLoggerAdvisor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

/**
 * Service demonstrating Retrieval Augmented Generation (RAG) using Spring AI.
 *
 * RAG Flow:
 * 1. User asks a question
 * 2. The question is embedded and searched against the vector store
 * 3. Relevant documents are retrieved as context
 * 4. The LLM generates an answer using the retrieved context
 *
 * The QuestionAnswerAdvisor handles steps 2-3 automatically.
 * The CustomLoggerAdvisor logs before/after each LLM call.
 */
@Service
@Slf4j
public class RagService {

    private final ChatClient chatClient;

    public RagService(ChatClient.Builder chatClientBuilder,
                      VectorStore vectorStore,
                      CustomLoggerAdvisor loggerAdvisor) {
        this.chatClient = chatClientBuilder
                .defaultAdvisors(
                        loggerAdvisor,
                        QuestionAnswerAdvisor.builder(vectorStore)
                                .searchRequest(SearchRequest.builder()
                                        .topK(3)
                                        .similarityThreshold(0.3)
                                        .build())
                                .build()
                )
                .defaultSystem("You are a helpful AI assistant specializing in vector databases and Spring AI. "
                        + "Answer questions based on the provided context. If the context doesn't contain "
                        + "relevant information, say so honestly rather than making up an answer.")
                .build();
    }

    /**
     * Ask a question using RAG - retrieves relevant documents from vector store
     * and uses them as context for the LLM response.
     */
    public String askWithRag(String question) {
        log.info("RAG query: {}", question);
        return chatClient.prompt()
                .user(question)
                .call()
                .content();
    }

    /**
     * Ask a question with a custom system prompt for specialized use cases.
     */
    public String askWithCustomPrompt(String question, String systemPrompt) {
        log.info("RAG query with custom prompt: {}", question);
        return chatClient.prompt()
                .system(systemPrompt)
                .user(question)
                .call()
                .content();
    }
}
