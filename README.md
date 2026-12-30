# Kyra — Local AI Personal Assistant

Kyra is a locally running AI personal assistant built with Java, Spring Boot, Ollama and SQLite.

The project aims to create a personal AI assistant with persistent memory, local inference and, eventually, the ability to interact with the user's development environment through controlled tools.

**Status:** Early development

## Overview

Kyra uses a locally hosted language model through Ollama and exposes a REST API through a Spring Boot backend.

Conversation history and messages are stored in a local SQLite database, allowing conversations to persist across application restarts.

The project includes a structured long-term memory system, designed to extract, normalize, store, retrieve and manage user-related information independently of individual conversations.

The memory layer also maintains a history of changes, allowing previous memory states to be inspected.

Memory retrieval uses a hybrid approach combining lexical relevance scoring and rule-based intent classification. The system identifies the type of information requested, matches it against memory categories and ranks relevant memories using a weighted scoring mechanism.

Global user preferences are always preserved, while contextual memories are ranked and limited to five per message.

The project prioritizes local execution, modular architecture and user control over external dependencies.

## Current Features

### AI and Conversation

- Local AI inference using Ollama.
- Integration with the Qwen 3.5 4B model.
- REST API for conversational interactions.
- Conversation context maintained across messages.
- Persistent conversation history using SQLite.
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
- Memory relevance scoring based on normalized word matching.
- Rule-based memory intent classification.
- Hybrid memory retrieval combining lexical relevance (60%) and intent matching (40%).
- Memory category matching for PROJECT, GOAL, PREFERENCE, EDUCATION, HABIT and INTEREST.
- Context-aware memory retrieval.
- Global user preferences are always included in the AI context.
- Contextual memories are ranked by combined relevance and limited to five per message.
- Memory history tracking.
- Historical memory inspection through REST endpoints.
- Persistent storage of memory changes.
- Unit and integration tests for memory components.

### Backend Infrastructure

- Spring Boot application architecture.
- Spring Data JPA and Hibernate integration.
- SQLite persistent database.
- Automatic database table generation through Hibernate/JPA.
- Basic input validation.
- Separation of controllers, services, repositories and entities.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 25 | Backend development |
| Spring Boot 4.2.1 | Application framework |
| Spring Web | REST API |
| Spring Data JPA | Database access |
| Hibernate | ORM |
| SQLite | Local persistent storage |
| Ollama | Local model inference |
| Qwen 3.5 4B | Language model |
| Maven | Dependency and build management |
| JUnit / Mockito | Automated testing |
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
                   +----------------------+----------------------+
                   |                      |                      |
                   v                      v                      v
              Repositories           Memory Layer           OllamaService
                   |                      |                      |
                   v                      v                      v
                SQLite DB        MemoryRetrievalService    Ollama Runtime
                                          |                      |
                            +-------------+-------------+        v
                            |             |             |    Qwen 3.5 4B
                            v             v             v
                     MemoryService  MemoryNormalizer  MemoryIntent
                            |                         Classifier
                            |
                  +---------+---------+
                  |                   |
                  v                   v
          MemoryExtractionService  Memory History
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
- **OllamaService:** Communicates with the local Ollama API and handles model responses.

**Memory**

- **MemoryController:** Exposes REST endpoints for memory management.
- **MemoryService:** Handles memory creation, retrieval, updates and memory history.
- **MemoryExtractionService:** Extracts candidate memories from information provided by the user.
- **MemoryNormalizer:** Normalizes memory content before processing and helps identify similar memories.
- **MemoryRetrievalService:** Scores and retrieves memories according to their relevance to the current message, preserving global preferences and limiting contextual memories.
- **MemoryRepository:** Provides database access for persistent memories.
- **MemoryHistory:** Represents historical changes to stored memories.
- **MemoryHistoryRepository:** Provides database access for memory history.
- **Memory:** Represents persistent information stored independently of individual conversations.
- **MemoryIntentClassifier:** Identifies the user's information retrieval intent using rule-based keyword classification, mapping questions to memory categories.
- **MemoryRetrievalService:** Combines lexical relevance and intent-category matching to retrieve contextual memories, preserving global preferences and limiting contextual memories.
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
│   │   │   │   └── OllamaService.java
│   │   │   ├── chat/
│   │   │   │   ├── ChatController.java
│   │   │   │   ├── ChatRequest.java
│   │   │   │   ├── ChatResponse.java
│   │   │   │   ├── ChatExceptionHandler.java
│   │   │   │   ├── Conversation.java
│   │   │   │   ├── ConversationService.java
│   │   │   │   └── Message.java
│   │   │   ├── cli/
│   │   │   │   ├── KyraApiClient.java
│   │   │   │   └── KyraCli.java
│   │   │   ├── memory/
│   │   │   │   ├── Memory.java
│   │   │   │   ├── MemoryController.java
│   │   │   │   ├── MemoryExtractionService.java
│   │   │   │   ├── MemoryIntentClassifier.java
│   │   │   │   ├── MemoryHistory.java
│   │   │   │   ├── MemoryHistoryRepository.java
│   │   │   │   ├── MemoryNormalizer.java
│   │   │   │   ├── MemoryRepository.java
│   │   │   │   ├── MemoryRetrievalService.java
│   │   │   │   └── MemoryService.java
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
│           └── memory/
│               ├── MemoryControllerTest.java
│               ├── MemoryExtractionServiceTest.java
│               ├── MemoryNormalizerTest.java
│               ├── MemoryRetrievalServiceTest.java
│               ├── MemoryIntentClassifierTest.java
│               └── MemoryServiceTest.java
├── .gitignore
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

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

## Running the Project

### Requirements

- Java 25
- Maven (or the included Maven Wrapper)
- Ollama
- Qwen 3.5 4B model

### 1. Download the model

```bash
ollama pull qwen3.5:4b
```

### 2. Start Ollama

Ensure Ollama is running locally.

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
- [ ] Improve conversation context management.
- [ ] Implement semantic memory retrieval using local embeddings.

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
- Gradual implementation and testing.

## License

This project is currently under development. Licensing terms have not yet been defined.