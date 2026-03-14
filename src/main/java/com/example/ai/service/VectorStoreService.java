package com.example.ai.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Service demonstrating all core VectorStore operations:
 * - Adding documents (with metadata)
 * - Similarity search (basic, with topK, with threshold)
 * - Metadata filtering
 * - Deleting documents (by ID, by filter)
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class VectorStoreService {

    private final VectorStore vectorStore;

    // ==================== ADD DOCUMENTS ====================

    /**
     * Add a single document with metadata to the vector store.
     */
    public Document addDocument(String content, Map<String, Object> metadata) {
        Document doc = new Document(content, metadata);
        vectorStore.add(List.of(doc));
        log.info("Added document [id={}] to vector store", doc.getId());
        return doc;
    }

    /**
     * Add multiple documents to the vector store in batch.
     */
    public List<Document> addDocuments(List<Document> documents) {
        vectorStore.add(documents);
        log.info("Added {} documents to vector store", documents.size());
        return documents;
    }

    /**
     * Load sample tech documents for demonstration purposes.
     */
    public List<Document> loadSampleDocuments() {
        List<Document> documents = List.of(
                new Document(
                        "Spring AI provides a unified API for integrating AI models with Spring applications. "
                                + "It supports chat models, embedding models, and vector stores for building RAG applications.",
                        Map.of("category", "framework", "topic", "spring-ai", "year", 2024)
                ),
                new Document(
                        "Vector databases store data as high-dimensional vectors (embeddings). They enable "
                                + "similarity search by computing distances between vectors using metrics like cosine similarity, "
                                + "Euclidean distance, or dot product.",
                        Map.of("category", "database", "topic", "vector-db", "year", 2024)
                ),
                new Document(
                        "ChromaDB is an open-source embedding database designed for AI applications. "
                                + "It supports metadata filtering, multi-tenancy, and provides both local and cloud deployment options.",
                        Map.of("category", "database", "topic", "chromadb", "year", 2023)
                ),
                new Document(
                        "PostgreSQL with pgvector extension enables vector similarity search directly in your "
                                + "relational database. It supports IVFFlat and HNSW indexing strategies for efficient nearest neighbor search.",
                        Map.of("category", "database", "topic", "pgvector", "year", 2023)
                ),
                new Document(
                        "Qdrant is a high-performance vector database written in Rust. It offers advanced filtering, "
                                + "payload indexing, and supports both gRPC and REST APIs for vector similarity search.",
                        Map.of("category", "database", "topic", "qdrant", "year", 2023)
                ),
                new Document(
                        "Retrieval Augmented Generation (RAG) enhances LLM responses by retrieving relevant context "
                                + "from a knowledge base before generating answers. This reduces hallucinations and provides "
                                + "up-to-date, domain-specific responses.",
                        Map.of("category", "technique", "topic", "rag", "year", 2024)
                ),
                new Document(
                        "Embedding models convert text into dense numerical vectors that capture semantic meaning. "
                                + "Similar texts produce vectors that are close together in the vector space. Popular models "
                                + "include OpenAI's text-embedding-ada-002 and open-source models like mxbai-embed-large.",
                        Map.of("category", "model", "topic", "embeddings", "year", 2024)
                ),
                new Document(
                        "HNSW (Hierarchical Navigable Small World) is a graph-based algorithm for approximate "
                                + "nearest neighbor search. It provides excellent query performance with reasonable memory usage "
                                + "and is widely used in production vector databases.",
                        Map.of("category", "algorithm", "topic", "hnsw", "year", 2022)
                ),
                new Document(
                        "Cosine similarity measures the cosine of the angle between two vectors. A value of 1 means "
                                + "identical direction (most similar), 0 means orthogonal (unrelated), and -1 means opposite. "
                                + "It is the most commonly used similarity metric in NLP and vector search.",
                        Map.of("category", "algorithm", "topic", "cosine-similarity", "year", 2020)
                ),
                new Document(
                        "Metadata filtering in vector databases allows combining semantic similarity search with "
                                + "traditional attribute-based filtering. For example, searching for similar documents "
                                + "but only within a specific category or date range.",
                        Map.of("category", "technique", "topic", "metadata-filtering", "year", 2024)
                )
        );

        vectorStore.add(documents);
        log.info("Loaded {} sample documents into vector store", documents.size());
        return documents;
    }

    // ==================== SEARCH ====================

    /**
     * Basic similarity search - find documents similar to the query.
     */
    public List<Document> search(String query) {
        log.info("Similarity search: query='{}'", query);
        return vectorStore.similaritySearch(query);
    }

    /**
     * Search with topK - control how many results to return.
     */
    public List<Document> search(String query, int topK) {
        log.info("Similarity search: query='{}', topK={}", query, topK);
        return vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(query)
                        .topK(topK)
                        .build()
        );
    }

    /**
     * Search with similarity threshold - only return results above a minimum score.
     */
    public List<Document> searchWithThreshold(String query, int topK, double similarityThreshold) {
        log.info("Similarity search: query='{}', topK={}, threshold={}", query, topK, similarityThreshold);
        return vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(query)
                        .topK(topK)
                        .similarityThreshold(similarityThreshold)
                        .build()
        );
    }

    /**
     * Search with metadata filter using string expression (SQL-like syntax).
     * Examples: "category == 'database'", "year >= 2024", "topic in ['rag', 'embeddings']"
     */
    public List<Document> searchWithFilter(String query, int topK, String filterExpression) {
        log.info("Filtered search: query='{}', topK={}, filter='{}'", query, topK, filterExpression);
        return vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(query)
                        .topK(topK)
                        .filterExpression(filterExpression)
                        .build()
        );
    }

    /**
     * Search with programmatic filter using FilterExpressionBuilder (type-safe).
     */
    public List<Document> searchWithProgrammaticFilter(String query, String category, int minYear) {
        FilterExpressionBuilder b = new FilterExpressionBuilder();

        var filter = b.and(
                b.eq("category", category),
                b.gte("year", minYear)
        ).build();

        log.info("Programmatic filtered search: query='{}', category='{}', minYear={}", query, category, minYear);
        return vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(query)
                        .topK(5)
                        .filterExpression(filter)
                        .build()
        );
    }

    // ==================== DELETE ====================

    /**
     * Delete documents by their IDs.
     */
    public void deleteByIds(List<String> ids) {
        vectorStore.delete(ids);
        log.info("Deleted {} documents by ID", ids.size());
    }

    /**
     * Delete documents by filter expression.
     * Example: "category == 'database'" deletes all documents with category=database.
     */
    public void deleteByFilter(String filterExpression) {
        vectorStore.delete(filterExpression);
        log.info("Deleted documents matching filter: {}", filterExpression);
    }
}
