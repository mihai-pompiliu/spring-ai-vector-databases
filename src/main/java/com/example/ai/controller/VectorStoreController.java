package com.example.ai.controller;

import com.example.ai.service.VectorStoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller demonstrating all VectorStore operations.
 *
 * Works with any vector store backend (SimpleVectorStore, ChromaDB, PgVector, Qdrant)
 * based on the active Spring profile.
 */
@RestController
@RequestMapping("/api/vectors")
@RequiredArgsConstructor
public class VectorStoreController {

    private final VectorStoreService vectorStoreService;

    // ==================== LOAD SAMPLE DATA ====================

    /**
     * POST /api/vectors/load-samples
     * Loads pre-defined sample documents about vector databases into the store.
     */
    @PostMapping("/load-samples")
    public Map<String, Object> loadSamples() {
        List<Document> docs = vectorStoreService.loadSampleDocuments();
        return Map.of(
                "message", "Sample documents loaded successfully",
                "count", docs.size(),
                "documentIds", docs.stream().map(Document::getId).toList()
        );
    }

    // ==================== ADD DOCUMENTS ====================

    /**
     * POST /api/vectors/documents
     * Add a single document with optional metadata.
     *
     * Request body: { "content": "...", "metadata": { "key": "value" } }
     */
    @PostMapping("/documents")
    public Map<String, Object> addDocument(@RequestBody AddDocumentRequest request) {
        Document doc = vectorStoreService.addDocument(
                request.content(),
                request.metadata() != null ? request.metadata() : Map.of()
        );
        return Map.of("message", "Document added", "id", doc.getId());
    }

    record AddDocumentRequest(String content, Map<String, Object> metadata) {}

    // ==================== SEARCH ====================

    /**
     * GET /api/vectors/search?query=...&topK=4
     * Basic similarity search.
     */
    @GetMapping("/search")
    public List<DocumentResponse> search(
            @RequestParam String query,
            @RequestParam(defaultValue = "4") int topK) {
        return vectorStoreService.search(query, topK).stream()
                .map(DocumentResponse::from)
                .toList();
    }

    /**
     * GET /api/vectors/search/threshold?query=...&topK=4&threshold=0.7
     * Search with minimum similarity threshold.
     */
    @GetMapping("/search/threshold")
    public List<DocumentResponse> searchWithThreshold(
            @RequestParam String query,
            @RequestParam(defaultValue = "4") int topK,
            @RequestParam(defaultValue = "0.7") double threshold) {
        return vectorStoreService.searchWithThreshold(query, topK, threshold).stream()
                .map(DocumentResponse::from)
                .toList();
    }

    /**
     * GET /api/vectors/search/filter?query=...&topK=4&filter=category == 'database'
     * Search with metadata filter expression.
     */
    @GetMapping("/search/filter")
    public List<DocumentResponse> searchWithFilter(
            @RequestParam String query,
            @RequestParam(defaultValue = "4") int topK,
            @RequestParam String filter) {
        return vectorStoreService.searchWithFilter(query, topK, filter).stream()
                .map(DocumentResponse::from)
                .toList();
    }

    /**
     * GET /api/vectors/search/programmatic?query=...&category=database&minYear=2024
     * Search with type-safe programmatic filter.
     */
    @GetMapping("/search/programmatic")
    public List<DocumentResponse> searchWithProgrammaticFilter(
            @RequestParam String query,
            @RequestParam String category,
            @RequestParam(defaultValue = "2020") int minYear) {
        return vectorStoreService.searchWithProgrammaticFilter(query, category, minYear).stream()
                .map(DocumentResponse::from)
                .toList();
    }

    // ==================== DELETE ====================

    /**
     * DELETE /api/vectors/documents
     * Delete documents by their IDs.
     */
    @DeleteMapping("/documents")
    public Map<String, String> deleteByIds(@RequestBody List<String> ids) {
        vectorStoreService.deleteByIds(ids);
        return Map.of("message", "Deleted " + ids.size() + " documents");
    }

    /**
     * DELETE /api/vectors/documents/filter?filter=category == 'database'
     * Delete documents matching a filter expression.
     */
    @DeleteMapping("/documents/filter")
    public Map<String, String> deleteByFilter(@RequestParam String filter) {
        vectorStoreService.deleteByFilter(filter);
        return Map.of("message", "Deleted documents matching: " + filter);
    }

    // ==================== RESPONSE DTO ====================

    record DocumentResponse(String id, String content, Map<String, Object> metadata, Double score) {
        static DocumentResponse from(Document doc) {
            return new DocumentResponse(
                    doc.getId(),
                    doc.getText(),
                    doc.getMetadata(),
                    doc.getScore()
            );
        }
    }
}
