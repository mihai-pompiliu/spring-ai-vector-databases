# Spring AI Vector Databases - Complete Reference Guide

A comprehensive, hands-on project demonstrating **Vector Database** concepts using **Spring AI 2.0** with three production-grade vector stores: **ChromaDB**, **PgVector** (PostgreSQL), and **Qdrant**. Uses Docker Model Runner for local LLM inference with open-source models.

---

## Table of Contents

- [Architecture Overview](#architecture-overview)
- [Prerequisites](#prerequisites)
- [Setup & Configuration](#setup--configuration)
- [Running the Application](#running-the-application)
- [API Reference & Example Workflows](#api-reference--example-workflows)
- [Vector Database Profiles](#vector-database-profiles)
- [Logger Advisor (Observability)](#logger-advisor-observability)
- [Key Concepts - Vector Databases](#key-concepts---vector-databases)
- [Troubleshooting](#troubleshooting)
- [Project Structure](#project-structure)

---

## Architecture Overview

```
                          ┌───────────────────────┐
                          │   Docker Model Runner  │
                          │  (OpenAI-compatible)   │
                          │                        │
                          │  Chat: llama3.2        │
                          │  Embed: mxbai-embed    │
                          └──────────┬────────────┘
                                     │
                          ┌──────────▼────────────┐
                          │    Spring AI App       │
                          │                        │
                          │  ┌─────────────────┐   │
                          │  │ CustomLogger     │   │
                          │  │ Advisor          │   │
                          │  └────────┬────────┘   │
                          │           │            │
                          │  ┌────────▼────────┐   │
                          │  │ QuestionAnswer   │   │
                          │  │ Advisor (RAG)    │   │
                          │  └────────┬────────┘   │
                          │           │            │
                          └───────────┼────────────┘
                                      │
                    ┌─────────────────┼─────────────────┐
                    │                 │                   │
           ┌────────▼──────┐ ┌───────▼───────┐ ┌────────▼──────┐
           │   ChromaDB    │ │   PgVector    │ │    Qdrant     │
           │   Port 8000   │ │   Port 5432   │ │   Port 6334   │
           └───────────────┘ └───────────────┘ └───────────────┘
```

**Flow:**
1. User sends a query via REST API
2. The embedding model converts text to vectors (1024 dimensions)
3. Vector store performs similarity search to find relevant documents
4. For RAG: retrieved documents become context for the LLM to generate answers
5. CustomLoggerAdvisor logs before/after every LLM call for observability

---

## Prerequisites

| Requirement | Version | Purpose |
|---|---|---|
| Java | 21+ | Runtime |
| Maven | 3.9+ | Build tool (wrapper included) |
| Docker Desktop | Latest | Run vector databases + Model Runner |
| Docker Model Runner | Enabled | Local LLM inference |

### Enable Docker Model Runner

Docker Model Runner exposes an OpenAI-compatible API at `http://localhost:12434`.

```bash
# Pull required models
docker model pull ai/llama3.2:latest           # Chat model
docker model pull ai/mxbai-embed-large:latest   # Embedding model (1024 dims)

# Verify models are available
curl http://localhost:12434/engines/v1/models
```

---

## Setup & Configuration

### 1. Start Vector Databases

The databases are defined in `/Users/naresh/db-workspace/docker-compose.yml`:

```bash
cd /Users/naresh/db-workspace

# Start all three vector databases
docker compose up -d chromadb qdrant postgres

# Verify they're running
docker ps --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}"
```

| Database | Container | Port | Auth |
|---|---|---|---|
| ChromaDB | `chromadb` | 8000 | Token: `naresh` |
| PostgreSQL (pgvector) | `postgres_db` | 5432 | User: `app_user`, Pass: `naresh` |
| Qdrant | `qdrant_db` | 6333 (REST), 6334 (gRPC) | API Key: `naresh` |

> **Important**: PostgreSQL must use the `pgvector/pgvector:pg17` image (not plain `postgres`) to support the pgvector extension.

### 2. Configuration (application.yml)

The app uses **Spring Profiles** to switch between vector store backends:

```yaml
# Common config - Docker Model Runner
spring.ai.openai:
  base-url: http://localhost:12434/engines    # Docker Model Runner
  api-key: no-key-needed                       # No auth required locally
  chat.options.model: ai/llama3.2:latest       # Open-source chat model
  embedding.options.model: docker.io/ai/mxbai-embed-large:latest  # 1024-dim embeddings
```

Each profile (`chroma`, `pgvector`, `qdrant`) configures its specific vector store and excludes the others via `spring.autoconfigure.exclude`.

### 3. Key Configuration Properties

#### ChromaDB
```yaml
spring.ai.vectorstore.chroma:
  client.host: http://localhost
  client.port: 8000
  client.key-token: naresh          # Token auth
  collection-name: spring-ai-docs
  initialize-schema: true           # Auto-create collection
```

#### PgVector
```yaml
spring.datasource:
  url: jdbc:postgresql://localhost:5432/myapp_db
  username: app_user
  password: naresh

spring.ai.vectorstore.pgvector:
  index-type: HNSW                  # HNSW | IVFFlat | NONE
  distance-type: COSINE_DISTANCE    # COSINE_DISTANCE | EUCLIDEAN_DISTANCE
  dimensions: 1024                  # Must match embedding model output
  initialize-schema: true           # Auto-create table + extension
```

#### Qdrant
```yaml
spring.ai.vectorstore.qdrant:
  host: localhost
  port: 6334                        # gRPC port
  api-key: naresh
  collection-name: spring-ai-docs
  initialize-schema: true           # Auto-create collection
```

---

## Running the Application

### Profile Selection

```bash
# Default (SimpleVectorStore - in-memory, no external DB needed)
./mvnw spring-boot:run

# ChromaDB
./mvnw spring-boot:run -Dspring-boot.run.profiles=chroma

# PgVector (PostgreSQL)
./mvnw spring-boot:run -Dspring-boot.run.profiles=pgvector

# Qdrant
./mvnw spring-boot:run -Dspring-boot.run.profiles=qdrant
```

The app starts on `http://localhost:8080`.

---

## API Reference & Example Workflows

### 1. Load Sample Documents

Loads 10 pre-defined documents about vector databases, algorithms, and Spring AI:

```bash
curl -X POST http://localhost:8080/api/vectors/load-samples
```

**Response:**
```json
{
  "message": "Sample documents loaded successfully",
  "count": 10,
  "documentIds": ["uuid1", "uuid2", "..."]
}
```

### 2. Add Custom Document

```bash
curl -X POST http://localhost:8080/api/vectors/documents \
  -H "Content-Type: application/json" \
  -d '{
    "content": "Weaviate is a cloud-native vector database with built-in ML modules.",
    "metadata": {"category": "database", "topic": "weaviate", "year": 2024}
  }'
```

### 3. Similarity Search (Basic)

```bash
# Find documents similar to the query
curl "http://localhost:8080/api/vectors/search?query=what+is+a+vector+database&topK=3"
```

**Response:**
```json
[
  {
    "id": "...",
    "content": "Vector databases store data as high-dimensional vectors...",
    "metadata": {"category": "database", "topic": "vector-db", "year": 2024},
    "score": 0.845
  }
]
```

### 4. Search with Similarity Threshold

Only return results with similarity score >= threshold:

```bash
curl "http://localhost:8080/api/vectors/search/threshold?query=cosine+similarity&topK=3&threshold=0.7"
```

### 5. Search with Metadata Filter (String Expression)

SQL-like filter syntax:

```bash
# Filter by category
curl "http://localhost:8080/api/vectors/search/filter?query=search&topK=5&filter=category+==+'database'"

# Filter by year range
curl "http://localhost:8080/api/vectors/search/filter?query=search&topK=5&filter=year+>=+2024"

# Combined filters
curl "http://localhost:8080/api/vectors/search/filter?query=search&topK=5&filter=category+==+'database'+AND+year+>=+2023"
```

### 6. Search with Programmatic Filter (Type-Safe)

```bash
curl "http://localhost:8080/api/vectors/search/programmatic?query=search&category=algorithm&minYear=2020"
```

### 7. RAG (Retrieval Augmented Generation)

Ask a question - the system automatically retrieves relevant documents and uses them as context for the LLM:

```bash
curl "http://localhost:8080/api/rag/ask?question=What+is+HNSW+and+how+does+it+work?"
```

**Response:**
```json
{
  "question": "What is HNSW and how does it work?",
  "answer": "HNSW (Hierarchical Navigable Small World) is a graph-based algorithm for approximate nearest neighbor search. It provides excellent query performance with reasonable memory usage..."
}
```

### 8. RAG with Custom System Prompt

```bash
curl -X POST http://localhost:8080/api/rag/ask \
  -H "Content-Type: application/json" \
  -d '{
    "question": "Compare ChromaDB and Qdrant",
    "systemPrompt": "You are a database architect. Provide a concise technical comparison in bullet points."
  }'
```

### 9. Delete Documents

```bash
# Delete by IDs
curl -X DELETE http://localhost:8080/api/vectors/documents \
  -H "Content-Type: application/json" \
  -d '["doc-id-1", "doc-id-2"]'

# Delete by filter expression
curl -X DELETE "http://localhost:8080/api/vectors/documents/filter?filter=category+==+'database'"
```

---

## Vector Database Profiles

### Default - SimpleVectorStore (In-Memory)

- **No external database needed** - perfect for getting started
- Stores vectors in memory using Java's built-in data structures
- Data is lost when the application stops
- Good for: development, testing, learning

### ChromaDB

- **Open-source embedding database** designed specifically for AI
- Supports token authentication, metadata filtering, multi-tenancy
- REST API on port 8000
- Schema auto-initialization creates collections on startup
- Good for: AI-first applications, rapid prototyping

### PgVector (PostgreSQL + pgvector extension)

- **Vector search inside your relational database** - no separate infrastructure
- Supports HNSW and IVFFlat indexing for efficient ANN search
- Uses cosine distance by default (configurable)
- Schema auto-initialization creates the `vector_store` table + extensions
- Good for: teams already using PostgreSQL, hybrid relational + vector queries

### Qdrant

- **High-performance vector database** written in Rust
- gRPC API (port 6334) for fast communication
- Advanced payload filtering and indexing
- Good for: production workloads requiring high throughput

---

## Logger Advisor (Observability)

The project includes a **CustomLoggerAdvisor** (`LoggingAdvisorConfig.java`) that implements Spring AI's `CallAdvisor` interface to provide detailed logging around every LLM call.

### What It Logs

**Before LLM Call:**
- User message content
- System prompt (if present)
- Advisor context keys (shows which advisors are in the chain)

**After LLM Call:**
- Response content (truncated to 500 chars)
- Response time in milliseconds
- Token usage (prompt tokens, completion tokens, total)

### Sample Log Output

```
INFO  ========== LLM CALL START ==========
INFO  >> [USER] What is HNSW?
INFO  >> [SYSTEM] You are a helpful AI assistant specializing in vector databases...
INFO  >> Context Keys: [qa_retrieved_documents]
INFO  << LLM Response (2345ms): HNSW (Hierarchical Navigable Small World) is a graph-based...
INFO  << Token Usage - Prompt: 512, Completion: 256, Total: 768
INFO  ========== LLM CALL END (2345ms) ==========
```

### How It Works

The advisor is registered in the `RagService` ChatClient builder:

```java
this.chatClient = chatClientBuilder
    .defaultAdvisors(
        loggerAdvisor,                           // Logs before/after
        QuestionAnswerAdvisor.builder(vectorStore) // RAG retrieval
            .searchRequest(SearchRequest.builder()
                .topK(3)
                .similarityThreshold(0.3)
                .build())
            .build()
    )
    .build();
```

The advisor chain executes in order: Logger -> RAG Retrieval -> LLM Call -> Logger (response).

### Spring AI's Built-in SimpleLoggerAdvisor

Spring AI 2.0 also ships with `org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor` for quick logging. The custom advisor in this project provides more detailed, structured output.

---

## Key Concepts - Vector Databases

### What is a Vector Database?

A vector database stores data as **high-dimensional numerical vectors** (embeddings) and enables **similarity search** - finding items that are semantically similar rather than exact matches.

### How It Works

```
Text: "Spring AI is great"
         │
         ▼
   Embedding Model (mxbai-embed-large)
         │
         ▼
Vector: [0.12, -0.45, 0.78, ..., 0.33]  (1024 dimensions)
         │
         ▼
   Stored in Vector Database
```

### Core Spring AI Interfaces

| Interface | Purpose |
|---|---|
| `VectorStore` | Read/write: `add()`, `delete()`, `similaritySearch()` |
| `VectorStoreRetriever` | Read-only: `similaritySearch()` only |
| `EmbeddingModel` | Converts text to vectors |
| `SearchRequest` | Configures search: query, topK, threshold, filters |
| `Document` | Holds text content + metadata + embedding |

### SearchRequest Parameters

| Parameter | Default | Description |
|---|---|---|
| `query` | (required) | The search text |
| `topK` | 4 | Max number of results |
| `similarityThreshold` | 0.0 | Minimum similarity score (0-1) |
| `filterExpression` | null | Metadata filter (string or Expression) |

### Similarity Metrics

| Metric | Range | Used By |
|---|---|---|
| **Cosine Similarity** | [-1, 1] | ChromaDB, PgVector, Qdrant |
| **Euclidean Distance** | [0, +inf] | PgVector |
| **Dot Product** | [-inf, +inf] | Qdrant |

### Metadata Filtering

Filter documents by metadata attributes alongside vector similarity:

```java
// String expression (SQL-like)
"category == 'database' AND year >= 2024"
"topic in ['rag', 'embeddings']"
"year IS NOT NULL"

// Programmatic (type-safe)
FilterExpressionBuilder b = new FilterExpressionBuilder();
b.and(b.eq("category", "database"), b.gte("year", 2024)).build();
```

### RAG (Retrieval Augmented Generation)

RAG enhances LLM responses by retrieving relevant context before generation:

```
User Question ──► Embed ──► Vector Search ──► Top-K Documents
                                                      │
                                                      ▼
                               LLM ◄── System Prompt + Context + Question
                                │
                                ▼
                         Grounded Answer
```

Benefits: reduces hallucinations, provides domain-specific answers, uses up-to-date data.

### HNSW vs IVFFlat Indexing

| | HNSW | IVFFlat |
|---|---|---|
| **Speed** | Faster queries | Slower queries |
| **Memory** | Higher | Lower |
| **Build Time** | Slower | Faster |
| **Accuracy** | Higher recall | Lower recall |
| **Best For** | Production workloads | Large datasets, memory-constrained |

---

## Troubleshooting

### 1. "Cannot determine embedded database driver class"
**Cause**: PgVector auto-config is loading without a datasource.
**Fix**: Ensure you're running with the correct profile. The `default`, `chroma`, and `qdrant` profiles exclude DataSource auto-config.

### 2. "Bean 'vectorStore' already defined"
**Cause**: Multiple vector store auto-configurations creating beans.
**Fix**: Each profile excludes the other vector store auto-configurations via `spring.autoconfigure.exclude`.

### 3. "ObjectMapper bean not found" (ChromaDB)
**Cause**: Spring Boot 4.0 uses Jackson 3.x but Spring AI 2.0.0-M2's Chroma expects Jackson 2.x.
**Fix**: The `JacksonConfig.java` provides a Jackson 2.x ObjectMapper bean as a bridge.

### 4. ChromaDB authentication error
**Cause**: Token mismatch between app config and Docker container.
**Fix**: Ensure `spring.ai.vectorstore.chroma.client.key-token` matches `CHROMA_SERVER_AUTH_CREDENTIALS` in docker-compose.

### 5. PgVector "extension does not exist"
**Cause**: Using plain `postgres` Docker image instead of `pgvector/pgvector`.
**Fix**: Update docker-compose to use `pgvector/pgvector:pg17` image.

### 6. Embedding dimensions mismatch
**Cause**: PgVector dimensions config doesn't match the embedding model output.
**Fix**: `mxbai-embed-large` produces **1024** dimensions. Set `spring.ai.vectorstore.pgvector.dimensions=1024`.

### 7. Docker Model Runner not responding
**Cause**: Docker Model Runner not enabled or models not pulled.
**Fix**:
```bash
# Check if running
curl http://localhost:12434/engines/v1/models

# Pull models if needed
docker model pull ai/llama3.2:latest
docker model pull ai/mxbai-embed-large:latest
```

### 8. Slow first request
**Cause**: LLM model needs to load into memory on first call.
**Fix**: Normal behavior. Subsequent requests will be faster.

---

## Project Structure

```
src/main/java/com/example/ai/
├── SpringAiVectorDatabasesApplication.java     # Main entry point
├── config/
│   ├── SimpleVectorStoreConfig.java             # In-memory VectorStore (default profile)
│   ├── LoggingAdvisorConfig.java                # Custom CallAdvisor for LLM observability
│   └── JacksonConfig.java                       # Jackson 2.x bridge for Spring Boot 4.0
├── service/
│   ├── VectorStoreService.java                  # All VectorStore CRUD & search operations
│   └── RagService.java                          # RAG with QuestionAnswerAdvisor + logging
└── controller/
    ├── VectorStoreController.java               # REST endpoints for vector operations
    └── RagController.java                       # REST endpoints for RAG queries

src/main/resources/
└── application.yml                              # Multi-profile configuration
```

### Dependencies

| Dependency | Purpose |
|---|---|
| `spring-ai-starter-model-openai` | OpenAI-compatible chat & embedding models |
| `spring-ai-advisors-vector-store` | QuestionAnswerAdvisor for RAG |
| `spring-ai-starter-vector-store-chroma` | ChromaDB vector store |
| `spring-ai-starter-vector-store-pgvector` | PostgreSQL pgvector store |
| `spring-ai-starter-vector-store-qdrant` | Qdrant vector store |

### Tech Stack

| Component | Version |
|---|---|
| Spring Boot | 4.0.3 |
| Spring AI | 2.0.0-M2 |
| Java | 21 |
| Chat Model | Llama 3.2 (via Docker Model Runner) |
| Embedding Model | mxbai-embed-large (1024 dims) |
