package com.example.ai.controller;

import com.example.ai.service.RagService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller demonstrating RAG (Retrieval Augmented Generation).
 *
 * Flow: User question -> Vector search for context -> LLM generates answer with context.
 */
@RestController
@RequestMapping("/api/rag")
@RequiredArgsConstructor
public class RagController {

    private final RagService ragService;

    /**
     * GET /api/rag/ask?question=What is a vector database?
     * Ask a question - relevant documents are automatically retrieved from the
     * vector store and used as context for the LLM response.
     */
    @GetMapping("/ask")
    public Map<String, String> ask(@RequestParam String question) {
        String answer = ragService.askWithRag(question);
        return Map.of("question", question, "answer", answer);
    }

    /**
     * POST /api/rag/ask
     * Ask with a custom system prompt for specialized behavior.
     *
     * Request body: { "question": "...", "systemPrompt": "..." }
     */
    @PostMapping("/ask")
    public Map<String, String> askWithPrompt(@RequestBody AskRequest request) {
        String answer = request.systemPrompt() != null
                ? ragService.askWithCustomPrompt(request.question(), request.systemPrompt())
                : ragService.askWithRag(request.question());
        return Map.of("question", request.question(), "answer", answer);
    }

    record AskRequest(String question, String systemPrompt) {}
}
