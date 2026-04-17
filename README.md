# AI Q&A Application (com.aiqa)

A full-stack application that allows users to upload documents (PDF, audio, video), extract or transcribe their content, and chat with an LLM about the files. Users can generate AI summaries, access transcript views, and preserve a localized chat session scoped entirely to the context of a specific document.

## 🛠 Features

- **User Authentication**: Secure Registration and Login with JWT secured APIs.
- **File Upload & Extractor**: Drag and drop file upload. Integrates Apache Tika for extracting text from PDFs and OpenAI Whisper (if configured) for audio/video transcription.
- **Contextual Chat Sessions**: Interactive chat specifically scoped to an uploaded file, maintaining message history, and referencing media timestamps.
- **Flexible AI Integration**: Configure your choice of AI Providers directly via the app settings UI (**Ollama**, **OpenAI**, or **xAI**). No hardcoded or server-side API keys!
- **Containerized Infrastructure**: Fully dockerized backend, frontend, and PostgreSQL database for frictionless local setup.

---

## 💻 Technologies Used

### Backend
- **Spring Boot 3** (Java 17) - RESTful API, Core Application Framework
- **Spring Security & JWT** - Authentication and Authorization
- **Spring Data JPA & Hibernate** - Entity mapping and database interactions 
- **Flyway** - Database schema migrations
- **Apache Tika** - Document Parsing and Text Extraction
- **Maven** - Dependency & Build management

### Frontend
- **React 18** - UI Library
- **Vite** - Lightning-fast build tool and development server
- **Tailwind CSS** - Utility-first styling framework
- **Zustand** - Lightweight state management
- **TanStack Query (React Query)** - Asynchronous state management and data fetching
- **Vitest & React Testing Library** - Frontend Unit and Component testing 

### Infrastructure & Database
- **PostgreSQL 15** - Primary relational database
- **Docker & Docker Compose** - Containerization and Orchestration
- **Nginx** - Reverse Proxy and Static File serving (via Frontend Docker image)

---

## 🚀 Setup & Running Instructions

### Prerequisites
- **Java 17** (If running backend locally)
- **Node.js 20** (If running frontend locally)
- **Docker & Docker Compose** (Recommended for easiest setup)

### Method 1: Using Docker (Recommended)

This is the fastest way to get the entire stack—Backend, Frontend, and Database—running.

1. **Set up Environment Variables**:
   Copy the example environment file and secure your JWT Secret.
   ```bash
   cp .env.example .env
   ```
   *Edit `.env` and assign a secure, random string to `JWT_SECRET`.*

2. **Boot up the stack**:
   ```bash
   docker compose up -d --build
   ```

3. **Access the App**:
   - Frontend UI: `http://localhost:3000`
   - Backend API: `http://localhost:8080/api`

### Method 2: Local Development (Without Docker)

You will need a local instance of PostgreSQL running.

**1. Backend**
```bash
cd backend
# Make sure local Postgres defaults match or export these:
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/aiqa
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=secret
export JWT_SECRET=your-32-plus-byte-secret

mvn spring-boot:run
```

**2. Frontend**
```bash
cd frontend
npm ci
export VITE_API_URL=http://localhost:8080/api
npm run dev
```
The Frontend development server will start at `http://localhost:5173` (or the port defined by Vite).

---

## 🧠 Running with Ollama and other AI Tools

Our app uniquely supports switching your AI provider via the UI, keeping your API keys securely in your own browser/database session rather than hardcoded.

### Working with Ollama (Local privacy-first AI)
Ollama allows you to run models directly on your hardware without internet and without API keys.

1. **Download and Install Ollama**: https://ollama.com/download
2. **Pull & Run the Model**: 
   Open a terminal and run the LLaMA model (the default configured in `application.yml` is `llama3.2`):
   ```bash
   ollama run llama3.2
   ```
   *Leave this running in the background. Ollama starts an API server on `http://localhost:11434`.*
3. **Configure the App**:
   - Log into the AI-QA App.
   - Navigate to the **Settings** panel.
   - Select **Ollama** as the provider, and set the Model name to `llama3.2`.
   - Hit **Save**. You can now chat locally!

### Working with OpenAI / xAI
1. Obtain an API Key from the respective provider platform (e.g., `platform.openai.com`).
2. Log into the AI-QA App and navigate to **Settings**.
3. Select your provider, enter the Model Name (e.g., `gpt-4o-mini`, `gpt-3.5-turbo`), and paste in your secure API Key.
4. Hit **Save**. The app will use these credentials specifically for your chats relative to your user session.

---

## 📖 API Documentation

The backend exposes a standard REST API at `http://localhost:8080/api`. 
*(Note: Protected routes require `Authorization: Bearer <token>` in the header).*

| Method | Endpoint | Description | Auth Required? |
|--------|----------|-------------|------|
| **POST** | `/api/auth/register` | Register a new user and generate a JWT | No |
| **POST** | `/api/auth/login` | Authenticate an existing user and return a JWT | No |
| **GET** | `/api/ai-config` | Fetch the current user’s AI settings (Keys are masked) | Yes |
| **POST** | `/api/ai-config` | Configure AI provider, model, and API key | Yes |
| **POST** | `/api/ai-config/test` | Test connectivity with configured LLM Provider | Yes |
| **POST** | `/api/files/upload` | Multipart file upload endpoint | Yes |
| **GET** | `/api/files` | Retrieve list of files belonging to the signed-in user | Yes |
| **DELETE**| `/api/files/{id}` | Purge a file and its associated storage content | Yes |
| **GET** | `/api/files/{id}/summary`| Retrieve an AI-generated summary of the file | Yes |
| **POST** | `/api/chat/sessions` | Initialize a new chat session bound to a specific file | Yes |
| **GET** | `/api/chat/sessions` | List active chat sessions | Yes |
| **POST** | `/chat/sessions/{id}/messages`| Submit a prompt message to the LLM | Yes |

*Static playback media files are served at the `/uploads/**` prefix path.*

---

## 🧪 Testing Coverage

### Backend Testing (Java/Maven)
Backend tests enforce code quality with JaCoCo for coverage validation.
```bash
cd backend
mvn clean verify
```
- Access the HTML Coverage Report at `backend/target/site/jacoco/index.html`.
- **Note:** Standard Byte Buddy experimental mode for Mockito is enabled for JDK 24+.

### Frontend Testing (React/Vite)
Vitest and React Testing Library are utilized to test component rendering and mock logic behavior.
```bash
cd frontend
npm ci

# Run tests
npm test

# Run tests with Coverage report
npm run test:coverage
```

---

## 📜 CI/CD
This project is linked with a GitHub Actions `ci.yml` pipeline that handles automated testing and deployment triggers:
1. **backend-test**: Confirms Java compilation and verifies tests against a dedicated mock PostgreSQL matrix build.
2. **frontend-test**: Executes the `npm run test -- --coverage` validation steps.
3. **docker-build-push**: On commits to the `main` branch, dynamically bundles dockerized images to push onto DockerHub.
