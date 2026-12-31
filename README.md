# Kyra — Local AI Personal Assistant

Kyra is a locally running AI personal assistant built with Java, Spring Boot, Ollama and SQLite.

The project aims to create a personal AI assistant with persistent memory, local inference and, eventually, the ability to interact with the user's development environment through controlled tools.

**Status:** Active development

## Overview

Kyra uses locally hosted language models through Ollama and exposes a REST API through a Spring Boot backend.

Conversation history and messages are stored in a local SQLite database, allowing conversations to persist across application restarts.

The conversation system includes context management with configurable history limits and incremental conversation summarization. This allows Kyra to maintain relevant information from longer conversations without continuously sending the entire conversation history to the language model.

The project also includes a structured long-term memory system designed to extract, normalize, store, retrieve and manage user-related information independently of individual conversations.

The memory layer maintains a history of changes, allowing previous memory states to be inspected.

Memory retrieval uses a hybrid approach combining three signals:

- **Lexical relevance:** normalized word matching between the user's message and stored memories.
- **Semantic similarity:** cosine similarity between locally generated text embeddings.
- **Intent classification:** rule-based identification of the type of information being requested.

When semantic embeddings are available, retrieval uses a weighted scoring mechanism combining lexical relevance (30%), semantic similarity (50%) and intent matching (20%).

If semantic embedding generation is unavailable, the system automatically falls back to lexical relevance (60%) and intent matching (40%).

Global user preferences are always preserved, while contextual memories are ranked by relevance and limited to five per message.

Memory embeddings are generated locally through Ollama using the `embeddinggemma` model. Existing memories without embeddings can be processed through a dedicated backfill endpoint.

The project prioritizes local execution, modular architecture, persistent context and user control over external dependencies.

## Current Features

### AI and Conversation

- Local AI inference using Ollama.
- Integration with the Qwen 3.5 4B model.
- REST API for conversational interactions.
- Persistent conversation history using SQLite.
- Conversation context maintained across messages.
- Configurable recent conversation history selection.
- Configurable conversation context size limits.
- Incremental conversation summarization.
- Improved continuity across longer conversations.
- Relevant long-term memories integrated into conversation context.
- Configurable assistant personality through a system prompt.
- Command-line interface for interacting with Kyra.
- Conversation management through the CLI (`/new` and `/exit`).

### Memory Management

- Persistent long-term memory storage.
- REST API for memory management.
- Memory categorization.
- Automatic memory extraction through a dedicated extraction service.
- Memory content normalization.
- Duplicate detection and prevention.
- Memory creation, retrieval and management.
- Memory history tracking.
- Historical memory inspection through REST endpoints.
- Persistent storage of memory changes.
- Rule-based memory intent classification.
- Lexical memory relevance scoring.
- Local semantic embeddings using Ollama and `embeddinggemma`.
- Embedding persistence alongside stored memories.
- Cosine similarity calculation for semantic comparison.
- Hybrid memory retrieval combining lexical, semantic and intent-based scoring.
- Automatic fallback to lexical and intent-based retrieval when semantic embeddings are unavailable.
- Support for memories without embeddings.
- Automatic embedding generation for new and updated memories when Ollama is available.
- Graceful memory persistence when embedding generation fails.
- Embedding backfill for previously stored memories.
- Memory category matching for PROJECT, GOAL, PREFERENCE, EDUCATION, HABIT and INTEREST.
- Global user preferences are always included in the AI context.
- Contextual memories are ranked by combined relevance and limited to five per message.
- Unit and integration tests for memory components.

### Backend Infrastructure

- Spring Boot application architecture.
- Spring Data JPA and Hibernate integration.
- SQLite persistent database.
- Automatic database table generation through Hibernate/JPA.
- Basic input validation.
- Separation of controllers, services, repositories and entities.
- Shared HTTP client configuration for local Ollama communication.
- Automated testing using JUnit and Mockito.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 25 | Backend development |
| Spring Boot 4.2.1 | Application framework |
| Spring Web | REST API |
| Spring Data JPA | Database access |
| Hibernate | ORM |
| SQLite | Local persistent storage |
| Ollama | Local model inference and embeddings |
| Qwen 3.5 4B | Conversational language model |
| embeddinggemma | Semantic embedding model |
| Maven | Dependency and build management |
| JUnit 5 | Automated testing |
| Mockito | Mocking and unit testing |
| IntelliJ IDEA | Development environment |

## Architecture

```text
                         User
                           |
             +-------------+-------------+
             |                           |
             v                           v
       CLI Interface                 REST API
             |                           |
             v                           v
       KyraApiClient                ChatController
                                         |
                                         v
                                 ConversationService
                                         |
              +--------------------------+----------------------+
              |                          |                      |
              v                          v                      v
       Conversation             MemoryRetrievalService    OllamaService
       Context Services                  |                      |
              |                          |                      v
              v                 +--------+---------+       Ollama Runtime
       Conversation             |        |         |             |
       Summary Service          v        v         v             |
              |             Memory   Memory    Memory            |
              v             Service  Intent    Embedding         |
         SQLite DB                    Classifier Service         |
                                               |                 |
                                               v                 v
                                        OllamaEmbeddingService  Qwen 3.5 4B
                                               |
                                               v
                                        embeddinggemma
                                               |
                                               v
                                        MemorySimilarityService
                                               |
                                               v
                                           SQLite DB
```

### Main Components

**AI and Chat**

- **KyraCli:** Provides a command-line interface for interacting with the assistant.
- **KyraApiClient:** Handles HTTP communication between the CLI and backend.
- **ChatController:** Receives chat requests through the REST API.
- **ConversationService:** Manages conversations, message history, persistence and integration with memory retrieval.
- **ConversationContextService:** Selects recent conversation messages while respecting configurable context limits.
- **ConversationSummaryService:** Maintains incremental summaries of older conversation messages.
- **OllamaService:** Communicates with the local Ollama API and handles model responses and conversation summarization.
- **OllamaClientConfig:** Provides shared HTTP client configuration for Ollama communication.

**Memory**

- **MemoryController:** Exposes REST endpoints for memory management and embedding backfill.
- **MemoryService:** Handles memory creation, retrieval, updates and memory history.
- **MemoryExtractionService:** Extracts candidate memories from information provided by the user.
- **MemoryNormalizer:** Normalizes memory content before processing and helps identify similar memories.
- **MemoryRetrievalService:** Calculates hybrid relevance scores and retrieves contextual memories while preserving global preferences.
- **MemoryIntentClassifier:** Identifies information retrieval intent using rule-based keyword classification.
- **MemoryEmbeddingService:** Generates and parses memory embeddings through the local embedding model.
- **MemoryEmbeddingBackfillService:** Generates embeddings for previously stored memories that do not have them.
- **MemorySimilarityService:** Calculates cosine similarity between embedding vectors.
- **MemoryRepository:** Provides database access for persistent memories.
- **MemoryHistory:** Represents historical changes to stored memories.
- **MemoryHistoryRepository:** Provides database access for memory history.
- **Memory:** Represents persistent information stored independently of individual conversations.

**Core**

- **Repositories:** Provide database access through Spring Data JPA.
- **Conversation and Message:** Represent conversations and their associated messages.
- **System Prompt:** Defines Kyra's identity, communication style and behavioral rules.

## Project Structure

```text
kyra-agent/
├── documentation/
│   └── model-evaluation.md
├── src/
│   ├── main/
│   │   ├── java/org/example/kyraagent/
│   │   │   ├── ai/
│   │   │   │   ├── ChatMessage.java
│   │   │   │   ├── OllamaClientConfig.java
│   │   │   │   ├── OllamaEmbeddingService.java
│   │   │   │   └── OllamaService.java
│   │   │   ├── chat/
│   │   │   │   ├── ChatController.java
│   │   │   │   ├── ChatRequest.java
│   │   │   │   ├── ChatResponse.java
│   │   │   │   ├── ChatExceptionHandler.java
│   │   │   │   ├── Conversation.java
│   │   │   │   ├── ConversationContextService.java
│   │   │   │   ├── ConversationService.java
│   │   │   │   ├── ConversationSummaryService.java
│   │   │   │   └── Message.java
│   │   │   ├── cli/
│   │   │   │   ├── KyraApiClient.java
│   │   │   │   └── KyraCli.java
│   │   │   ├── memory/
│   │   │   │   ├── Memory.java
│   │   │   │   ├── MemoryController.java
│   │   │   │   ├── MemoryEmbeddingBackfillService.java
│   │   │   │   ├── MemoryEmbeddingService.java
│   │   │   │   ├── MemoryExtractionService.java
│   │   │   │   ├── MemoryHistory.java
│   │   │   │   ├── MemoryHistoryRepository.java
│   │   │   │   ├── MemoryIntentClassifier.java
│   │   │   │   ├── MemoryNormalizer.java
│   │   │   │   ├── MemoryRepository.java
│   │   │   │   ├── MemoryRetrievalService.java
│   │   │   │   ├── MemoryService.java
│   │   │   │   └── MemorySimilarityService.java
│   │   │   ├── repository/
│   │   │   │   ├── ConversationRepository.java
│   │   │   │   └── MessageRepository.java
│   │   │   └── KyraAgentApplication.java
│   │   └── resources/
│   │       ├── prompts/
│   │       │   └── kyra-system-prompt.txt
│   │       └── application.properties
│   └── test/
│       └── java/org/example/kyraagent/
│           ├── ai/
│           │   └── OllamaEmbeddingServiceTest.java
│           ├── chat/
│           │   ├── ConversationContextServiceTest.java
│           │   └── ConversationSummaryServiceTest.java
│           └── memory/
│               ├── MemoryControllerTest.java
│               ├── MemoryEmbeddingBackfillServiceTest.java
│               ├── MemoryEmbeddingServiceTest.java
│               ├── MemoryExtractionServiceTest.java
│               ├── MemoryIntentClassifierTest.java
│               ├── MemoryNormalizerTest.java
│               ├── MemoryRetrievalServiceTest.java
│               ├── MemoryServiceTest.java
│               └── MemorySimilarityServiceTest.java
├── .gitignore
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

*Note: The project structure above highlights the main components. Additional classes and test files may exist.*

## API Endpoints

### Chat

**POST** `/api/chat`

Processes a user message and returns the assistant's response.

Example request:

```json
{
  "message": "Hello, Kyra!",
  "conversationId": null
}
```

### Memory Management

**POST** `/api/memories`

Creates a persistent memory.

Example request:

```json
{
  "category": "PREFERENCE",
  "content": "Prefers responses in European Portuguese."
}
```

**GET** `/api/memories`

Retrieves all stored memories.

**GET** `/api/memories/{id}/history`

Retrieves the historical changes associated with a specific memory.

**POST** `/api/memories/backfill-embeddings`

Generates embeddings for stored memories that do not yet have them.

Example response:

```json
{
  "processed": 13,
  "message": "Missing embeddings generated successfully."
}
```

The `processed` field indicates how many memories received embeddings during the operation.

## Configuration

Relevant configuration properties are defined in `application.properties`.

### Conversation Context

```properties
kyra.conversation.max-history-messages=20
kyra.conversation.max-history-characters=12000
kyra.conversation.summary-min-messages=4
```

- `max-history-messages`: Maximum number of recent messages selected for the conversation context.
- `max-history-characters`: Maximum character budget for recent conversation history.
- `summary-min-messages`: Minimum number of messages required before conversation summarization is triggered.

### Ollama Models

```properties
ollama.base-url=http://localhost:11434
ollama.embedding-model=embeddinggemma:latest
```

The conversational model is configured separately in the application properties.

The embedding model must be available locally through Ollama.

## Running the Project

### Requirements

- Java 25
- Maven (or the included Maven Wrapper)
- Ollama
- Qwen 3.5 4B model
- embeddinggemma model

### 1. Download the models

```powershell
ollama pull qwen3.5:4b
ollama pull embeddinggemma
```

### 2. Start Ollama

Ensure Ollama is running locally and that both models are available.

Check installed models:

```powershell
ollama list
```

### 3. Start the Spring Boot backend

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

### 4. Start the CLI

Build the runtime classpath:

```powershell
.\mvnw.cmd -q dependency:build-classpath "-Dmdep.outputFile=classpath.txt"
```

Launch the CLI:

```powershell
$cp = Get-Content classpath.txt -Raw

& "$env:JAVA_HOME\bin\java.exe" `
    -cp "target\classes;$cp" `
    org.example.kyraagent.cli.KyraCli
```

Available commands:

- `/new` — Start a new conversation.
- `/exit` — Exit the CLI.

### 5. Run tests

Execute the automated test suite:

```powershell
.\mvnw.cmd test
```

The current automated test suite contains **94 passing tests**.

## Development Roadmap

### Backend and AI Integration

- [x] Spring Boot backend.
- [x] Local Ollama integration.
- [x] Conversation persistence.
- [x] Command-line interface.
- [x] Initial memory persistence layer.
- [x] Memory extraction service.
- [x] Memory normalization.
- [x] Memory history tracking.
- [x] REST API for memory management.
- [x] Automated memory component tests.
- [x] Integrate memory extraction into the conversation lifecycle.
- [x] Implement memory relevance and retrieval.
- [x] Integrate relevant long-term memories into conversation context.
- [x] Implement hybrid memory retrieval.
- [x] Implement recent conversation history selection.
- [x] Establish context size limits.
- [x] Preserve system instructions and relevant memories.
- [x] Improve continuity in long conversations through incremental summarization.
- [x] Add automated context management tests.
- [x] Implement semantic memory retrieval using local embeddings.
- [x] Implement cosine similarity for embedding comparison.
- [x] Implement embedding backfill for existing memories.
- [x] Implement graceful fallback when embedding generation fails.
- [x] Add automated tests for semantic retrieval and fallback behavior.

### Agent Capabilities

- [ ] Controlled tool execution.
- [ ] File system awareness.
- [ ] Development environment integration.
- [ ] User approval and permission management.

### User Interface

- [ ] Desktop application.
- [ ] Graphical conversational interface.
- [ ] Voice interaction.

### 3D Avatar

- [ ] Original 3D character.
- [ ] Real-time facial expressions.
- [ ] Lip synchronization.
- [ ] Integration with the conversational interface.

## Project Philosophy

Kyra is being developed as a local-first personal AI assistant.

The long-term objective is not simply to create another chatbot, but to build an assistant capable of maintaining useful context, understanding user preferences and performing controlled tasks.

Development prioritizes:

- Local data ownership.
- Persistent and structured memory.
- Modular software architecture.
- Controlled execution of tools.
- Transparency and user approval.
- Graceful handling of local model failures.
- Gradual implementation and automated testing.

## License

This project is currently under development. Licensing terms have not yet been defined.