# Kyra — Local AI Personal Assistant

Kyra is a locally running AI personal assistant built with Java, Spring Boot, Ollama and SQLite.

The project aims to create a personal AI assistant with persistent conversational memory, local inference and, eventually, the ability to interact with the user's development environment through controlled tools.

**Status:** Early development

## Overview

Kyra uses a locally hosted language model through Ollama and exposes a REST API through a Spring Boot backend.

Conversation history is stored in a local SQLite database, allowing conversations to persist across application restarts.

The project prioritizes local execution, modular architecture and user control over external dependencies.

## Current Features

- Local AI inference using Ollama.
- Integration with the Qwen 3.5 4B model.
- REST API for conversational interactions.
- Conversation context maintained across messages.
- Persistent conversation history using SQLite.
- Automatic database table generation through Hibernate/JPA.
- Basic input validation.
- Configurable assistant personality through a system prompt.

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
| IntelliJ IDEA | Development environment |

## Architecture

```text
User
  |
  v
REST API
  |
  v
ChatController
  |
  v
ConversationService
  |
  +----------------------+
  |                      |
  v                      v
Repositories          OllamaService
  |                      |
  v                      v
SQLite Database       Ollama Runtime
                         |
                         v
                     Qwen 3.5 4B
```

### Main Components

- **ChatController:** Receives chat requests through the REST API.
- **ConversationService:** Manages conversations, message history and persistence.
- **OllamaService:** Communicates with the local Ollama API.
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
│   │   ├── java/org/example