# 🎓 Skillnex – AI-Powered Learning & Proctored Examination Platform

[![React](https://img.shields.io/badge/Frontend-React%20%7C%20Vite-61DAFB?logo=react&logoColor=black)](https://reactjs.org/)
[![Spring Boot](https://img.shields.io/badge/Backend-Spring%20Boot%203.5-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/Database-PostgreSQL%20%2F%20H2-4169E1?logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Google Gemini](https://img.shields.io/badge/AI-Google%20Gemini%202.0%20Flash-8E75B2?logo=google&logoColor=white)](https://ai.google.dev/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

**Skillnex** is an intelligent, full-stack EdTech and digital assessment platform that unites personalized AI-driven study workflows, automated curriculum management, interactive 24/7 doubt resolution, and an online examination engine with anti-cheating proctoring.

---

## 📌 Table of Contents
1. [Problem Statement](#-problem-statement)
2. [Our Solution](#-our-solution)
3. [Key Features](#-key-features)
4. [System Architecture](#-system-architecture)
5. [End-to-End Workflow Diagrams](#-end-to-end-workflow-diagrams)
6. [Technology Stack](#-technology-stack)
7. [Database Schema (15 Tables)](#-database-schema-15-tables)
8. [API Reference](#-api-reference)
9. [Role-Based Access Control (RBAC)](#-role-based-access-control-rbac)
10. [Local Development & Setup Guide](#-local-development--setup-guide)
11. [Configuration & Environment Variables](#-configuration--environment-variables)
12. [Render Deployment](#-render-deployment)
13. [Project Structure](#-project-structure)

---

## 🚨 Problem Statement

Modern educational environments and online learning platforms face critical challenges:

* **One-Size-Fits-All Content:** Students have varied learning paces. Traditional static textbooks lack dynamic explanations, simplified summaries, or targeted examples adapted to individual grade levels.
* **Delayed Doubt Resolution:** Outside classroom hours, students often stall on complex problems with no immediate assistance or step-by-step guidance available.
* **Remote Assessment Integrity Risks:** Online tests and remote assessments suffer from high rates of unauthorized tab-switching, unauthorized assistance, and identity verification loopholes.
* **Fragmented Learning Administration:** Colleges and learning teams struggle with disconnected tools for managing enrollments, curriculum planning, question banks, and student performance tracking.

---

## 💡 Our Solution

**Skillnex** delivers a unified, intelligent college-level learning platform for students, teachers, and administrators:

* 🤖 **AI Study Workspace (Gemini 2.5 Flash):** Generates curriculum-aligned structured notes (comprehensive explanations, summaries, key takeaways, and practice examples) on demand with customizable grade-level context.
* 💬 **24/7 Interactive Doubt Solver:** An AI tutor capable of dissecting multi-step academic questions instantly, with optional teacher review and escalation.
* 🛡️ **Intelligent Proctored Exams:** An online test engine featuring real-time violation logging (fullscreen exit detection, tab switches, and webcam anomaly tracking) with automated grading and instant result analytics.
* 🏛️ **College Learning Management:** A single-college workspace for administrators, teachers, classes, curriculum, assessments, and students.
* 🎨 **Modern EdTech Design System:** Smooth glassmorphic UI with responsive dual Light and Dark modes designed for low glare during night study.

---

## ✨ Key Features

### 1. 📚 Smart Learning & Curriculum Browser
* Hierarchical organization: **College ➔ Classes ➔ Subjects ➔ Topics**.
* Interactive topic syllabus with live completion tracking and visual progress bars.
* Topic-level quizzes to reinforce comprehension before advancing.

### 2. ⚡ AI Study Note Generation
* Generates rich markdown study material using **Google Gemini 2.5 Flash**.
* Supports multiple generation modes: `Comprehensive Explanation`, `Quick Summary`, `Key Bullet Points`, and `Practice Examples`.
* Grade-tailored outputs ensuring age-appropriate depth and readability.

### 3. 📝 Assessment & Proctoring Engine
* Timed exam execution with dynamic question palette and instantaneous response saving.
* **Live Anti-Cheating Logs:** Tracks fullscreen escapes, browser tab changes, and camera anomalies directly to `proctoring_logs`.
* Automatic score calculation, performance breakdown, correct answer review, and pass/fail certification.

### 4. 🙋 AI Doubt Assistant
* Instant academic Q&A with clear markdown explanations and step-by-step derivations.
* Filterable doubt repository allowing students to track unresolved vs. answered queries.

### 5. 🏢 College Administration Hub
* Central administration workspace for managing classes, assigning subject educators, and enrolling students.
* Live overview of active classes, student counts, and college learning performance metrics.

---

## 🏗️ System Architecture

```mermaid
flowchart TD
    subgraph Client["Frontend Client (React + Vite)"]
        UI["Modern Glassmorphic UI\n(Dual Light/Dark Mode)"]
        State["Auth Context & Theme Provider"]
        Axios["API Client (JWT Bearer Token)"]
        UI --> State --> Axios
    end

    subgraph Backend["Spring Boot 3.5 Backend Service"]
        Sec["Spring Security & JWT Filter"]
        Ctrl["REST API Controllers\n(Auth, Subjects, Exams, AI, Admin)"]
        Svc["Service Layer\n(Business Logic & Validation)"]
        Repo["Spring Data JPA Repositories"]
        
        Sec --> Ctrl --> Svc --> Repo
    end

    subgraph External["External Integrations"]
        Gemini["Google Gemini AI API\n(gemini-2.5-flash)"]
        DB[(PostgreSQL / H2 Database\nFlyway-managed schema)]
    end

    Axios -->|HTTP / REST + JWT| Sec
    Svc -->|Prompt Engineering| Gemini
    Repo -->|JDBC / Hibernate| DB
```

---

## 🔄 End-to-End Workflow Diagrams

### 1. AI Note Generation Workflow
```mermaid
sequenceDiagram
    autonumber
    actor Student as Student / Teacher
    participant UI as React UI (Workspace)
    participant API as Spring Boot (AI Controller)
    participant AI as Gemini 2.5 Flash
    participant DB as Database (ai_notes)

    Student->>UI: Select Topic & Click "Generate Notes"
    UI->>API: POST /api/ai/notes/generate (topicId, gradeLevel, noteType)
    API->>AI: Send Structured Prompt with Curriculum Context
    AI-->>API: Streamed / Formatted Markdown Content
    API->>DB: INSERT into ai_notes (topic_id, content, generated_by)
    API-->>UI: Return Note Response
    UI-->>Student: Render Formatted Glassmorphic Study Notes
```

### 2. Proctored Exam & Violation Tracking Workflow
```mermaid
sequenceDiagram
    autonumber
    actor Student as Student
    participant TestUI as React Exam Runner
    participant API as Spring Boot (Exam Controller)
    participant DB as Database (Attempts & Logs)

    Student->>TestUI: Start Scheduled Exam
    TestUI->>API: POST /api/exams/{id}/start
    API->>DB: Create exam_attempts (status = 'in_progress')
    API-->>TestUI: Return Questions & Duration
    
    rect rgb(240, 243, 255)
        Note over TestUI,DB: Live Integrity Monitoring
        TestUI->>TestUI: Detect Window Blur / Tab Switch / Fullscreen Exit
        TestUI->>API: POST /api/proctor/log (examAttemptId, violationType, warningCount)
        API->>DB: INSERT into proctoring_logs
    end

    Student->>TestUI: Submit Exam
    TestUI->>API: POST /api/exams/attempts/{attemptId}/submit (answers)
    API->>DB: Evaluate Score, Calculate % & Update status='completed'
    API-->>TestUI: Return Instant Score & Review Analytics
```

---

## 🛠️ Technology Stack

| Layer | Technology | Description |
|---|---|---|
| **Frontend Framework** | **React 18 / 19** with **Vite** | Modern, lightning-fast Single Page Application (SPA) |
| **Styling & Design** | **Vanilla CSS + Glassmorphism** | Indigo/Sky/Teal SaaS design system, responsive Light/Dark modes, minimal geometric dot grid |
| **Icons & Feedback** | **Lucide React** & **React Hot Toast** | Crisp vector iconography and reactive user notifications |
| **Backend Framework** | **Spring Boot 3.5.16** (Java 25 LTS) | High-performance enterprise REST API backend |
| **Security & Auth** | **Spring Security** + **JWT (JJWT)** | Stateless authentication with Bearer Token role enforcement |
| **Database & ORM** | **PostgreSQL / H2** | Spring Data JPA, Hibernate ORM, and Flyway migrations |
| **Artificial Intelligence** | **Google Gemini 2.5 Flash API** | Fast curriculum note synthesis and academic doubt answering |
| **Build Tools** | **Maven** (Backend) & **npm / Vite** (Frontend) | Standardized build and packaging systems |

---

## 🗄️ Database Schema (15 Tables)

The production schema is defined by the versioned Flyway migrations in [`backend/src/main/resources/db/migration/`](backend/src/main/resources/db/migration/). Flyway applies migrations before Hibernate validates the schema.

```
├── 1. users               (User profiles, password hashes, RBAC roles)
├── 2. classes             (Grade levels, cohorts, and academic years)
├── 3. subjects            (Courses mapped to classes and assigned teachers)
├── 4. topics              (Syllabus topics / chapters in ordered sequence)
├── 5. enrollments         (Student-to-Class mappings with uniqueness constraints)
├── 6. ai_notes            (AI-generated study material & markdown notes)
├── 7. quizzes             (Topic-level practice assessments)
├── 8. exams               (Formal scheduled / proctored examinations)
├── 9. questions           (Multiple-choice quiz items with answer keys)
├── 10. exam_attempts      (Student submissions, scored results, and timings)
├── 11. proctoring_logs    (Cheating violation records: tab switch, face detection)
├── 12. doubts             (Student questions, AI step-by-step answers, teacher answers)
├── 13. notifications      (System alerts, exam notices, and reminders)
├── 14. progress_tracking  (Student course completion metrics & analytics)
└── 15. subject_materials  (Uploaded subject materials and extracted PDF text)
```

### Entity relationship diagram

The diagram shows the foreign-key relationships in the Flyway-managed schema.

```mermaid
erDiagram
    USERS {
        bigint id PK
        string email UK
        string role
        string full_name
    }
    CLASSES {
        bigint id PK
        string name
        string grade_level
    }
    SUBJECTS {
        bigint id PK
        bigint class_id FK
        bigint teacher_id FK
        string name
    }
    TOPICS {
        bigint id PK
        bigint subject_id FK
        string title
    }
    ENROLLMENTS {
        bigint id PK
        bigint student_id FK
        bigint class_id FK
    }
    AI_NOTES {
        bigint id PK
        bigint topic_id FK
        bigint generated_by FK
    }
    QUIZZES {
        bigint id PK
        bigint topic_id FK
        bigint created_by FK
    }
    EXAMS {
        bigint id PK
        bigint subject_id FK
        bigint created_by FK
    }
    QUESTIONS {
        bigint id PK
        bigint quiz_id FK
        bigint exam_id FK
        bigint subject_id FK
    }
    EXAM_ATTEMPTS {
        bigint id PK
        bigint exam_id FK
        bigint student_id FK
    }
    PROCTORING_LOGS {
        bigint id PK
        bigint exam_attempt_id FK
        bigint student_id FK
    }
    DOUBTS {
        bigint id PK
        bigint student_id FK
        bigint subject_id FK
    }
    NOTIFICATIONS {
        bigint id PK
        bigint user_id FK
    }
    PROGRESS_TRACKING {
        bigint id PK
        bigint student_id FK
        bigint subject_id FK
    }
    SUBJECT_MATERIALS {
        bigint id PK
        bigint subject_id FK
        bigint topic_id FK
        bigint uploaded_by FK
    }

    CLASSES o|--o{ SUBJECTS : contains
    USERS o|--o{ SUBJECTS : teaches
    SUBJECTS o|--o{ TOPICS : contains
    USERS ||--o{ ENROLLMENTS : enrolls
    CLASSES ||--o{ ENROLLMENTS : has
    TOPICS o|--o{ AI_NOTES : informs
    USERS o|--o{ AI_NOTES : generates
    TOPICS o|--o{ QUIZZES : has
    USERS o|--o{ QUIZZES : creates
    SUBJECTS o|--o{ EXAMS : assesses
    USERS o|--o{ EXAMS : creates
    QUIZZES o|--o{ QUESTIONS : contains
    EXAMS o|--o{ QUESTIONS : contains
    SUBJECTS o|--o{ QUESTIONS : categorizes
    EXAMS o|--o{ EXAM_ATTEMPTS : receives
    USERS o|--o{ EXAM_ATTEMPTS : attempts
    EXAM_ATTEMPTS o|--o{ PROCTORING_LOGS : records
    USERS o|--o{ PROCTORING_LOGS : triggers
    USERS o|--o{ DOUBTS : asks
    SUBJECTS o|--o{ DOUBTS : concerns
    USERS ||--o{ NOTIFICATIONS : receives
    USERS ||--o{ PROGRESS_TRACKING : tracks
    SUBJECTS ||--o{ PROGRESS_TRACKING : measures
    SUBJECTS ||--o{ SUBJECT_MATERIALS : includes
    TOPICS o|--o{ SUBJECT_MATERIALS : relates
    USERS ||--o{ SUBJECT_MATERIALS : uploads
```

---

## 🔌 API Reference

OpenAPI JSON is available at `http://localhost:8080/v3/api-docs`. Swagger UI is available at `http://localhost:8080/swagger-ui.html` in development and is disabled in the production profile.

### 1. Authentication
* `POST /api/auth/register` — Register a student account.
* `POST /api/auth/login` — Authenticate and receive a signed JWT Bearer token.
* `GET /api/auth/me` — Retrieve the currently authenticated user's profile.

### 2. Subjects & Curriculum
* `GET /api/subjects` — List subjects.
* `GET /api/subjects/{id}` — Get subject details.
* `POST /api/subjects` — Create a new subject *(Teacher / Admin)*.
* `GET /api/subjects/{id}/topics` — List topics for a subject.
* `POST /api/subjects/{id}/topics` — Add a topic to a subject.

### 3. AI Learning Services
* `POST /api/ai/notes/generate` — Generate curriculum-aligned notes using Gemini AI.
* `POST /api/ai/notes/simplify`, `/api/ai/notes/expand`, `/api/ai/notes/summarize` — Transform supplied learning content.
* `POST /api/ai/notes/questions` — Generate practice questions.
* `POST /api/ai/assistant/chat` — Contextual AI academic assistant chat.

### 4. Assessments & Proctoring
* `GET /api/exams` — List exams (supports Spring `page`, `size`, and `sort` parameters).
* `POST /api/exams` — Create a new exam *(Teacher / Admin)*.
* `GET /api/exams/{id}/questions` — List an exam's questions.
* `POST /api/exams/{id}/start` — Begin an exam attempt.
* `POST /api/exams/attempts/{attemptId}/submit` — Submit answers for auto-grading.
* `GET /api/exams/attempts/{attemptId}/result` — Get an attempt's result.
* `GET /api/exams/attempts/student/{studentId}` — List a student's attempts.
* `POST /api/proctor/log` and `POST /api/proctor/terminate` — Record violations or terminate an attempt.
* `GET /api/proctor/logs/{attemptId}` — List an attempt's proctoring logs.

### 5. Doubts & Inquiries
* `GET /api/doubts` — List doubts.
* `POST /api/doubts` — Submit a question.
* `GET /api/doubts/student/{studentId}` — List a student's doubts.
* `PUT /api/doubts/{id}/answer` — Provide a teacher-verified answer *(Teacher)*.
* `PUT /api/doubts/{id}/ai-solve` — Request an AI solution.

### 6. Learning Administration
* `GET /api/classes` — List classes in the learning platform.
* `POST /api/classes` — Create a class cohort *(Admin)*.
* `POST /api/classes/enroll` — Enroll a student into a class *(Admin; `studentId` and `classId` in the body)*.
* `GET /api/users` — List users (supports `role`, `page`, `size`, and `sort` parameters; Admin).
* `GET /api/notifications/{userId}` — List a user's notifications (supports pagination).
* `GET /api/progress/student/{studentId}` — Retrieve a student's progress.

---

## 👥 Role-Based Access Control (RBAC)

| Role | Study & AI Notes | Take Exams | Ask Doubts | Create Exams / Subjects | Manage Classes & Students | System Settings |
|---|:---:|:---:|:---:|:---:|:---:|:---:|
| **`student`** | ✅ | ✅ | ✅ | ❌ | ❌ | ❌ |
| **`teacher`** | ✅ | ❌ | ✅ (Answer) | ✅ | ❌ | ❌ |
| **`admin`** | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |

---

## 🚀 Local Development & Setup Guide

### Prerequisites
* **Java Development Kit (JDK):** Java 25
* **Apache Maven:** 3.9 or later
* **Node.js:** 22 or later (`npm` v9+)
* **Docker Compose:** Recommended for a local PostgreSQL-backed run

---

### Run the complete stack with Docker Compose
```bash
git clone https://github.com/Parths01/Skillnex.git
cd Skillnex
cp .env.example .env
# Replace DB_PASSWORD and JWT_SECRET in .env with unique local values.
docker compose up --build
```
The frontend is at `http://localhost`, the API at `http://localhost:8080`, and the health endpoint at `http://localhost:8080/actuator/health`. PostgreSQL is exposed on port `5432`; Flyway applies the schema migration on backend startup.

### Run backend and frontend without Docker

On Windows, install the JDK, Maven and Node.js versions listed above, then double-click `start.bat`. It installs frontend dependencies on the first run and opens a window for each service. Double-click `stop.bat` to close both services. The launcher uses a temporary local JWT signing secret unless you set `JWT_SECRET` in the environment or the project’s `.env` file.

To start the services manually, follow these steps.

1. Start the backend with the default `dev` profile (H2 in-memory database):
   ```bash
   export JWT_SECRET="$(openssl rand -base64 32)"
   cd backend
   mvn spring-boot:run
   ```
   Set `GEMINI_API_KEY` in the shell if AI features are needed. The development initializer creates demo data; its sample credentials must never be used in production.
2. In a separate terminal, install and start the frontend:
   ```bash
   cd frontend
   npm ci
   npm run dev
   ```
   The frontend is at `http://localhost:5173` and calls the API at `http://localhost:8080`.

---

## ⚙️ Configuration & Environment Variables

| Variable | Default Value | Description |
|---|---|---|
| `PORT` | `8080` (Render: `10000`) | Port for the Spring Boot backend |
| `SPRING_PROFILES_ACTIVE` | `dev` | `dev` uses H2; `prod` uses PostgreSQL, Flyway, and schema validation |
| `DB_HOST`, `DB_PORT`, `DB_NAME` | *(unset)* | PostgreSQL endpoint and database name in `prod` |
| `DB_USERNAME`, `DB_PASSWORD` | *(unset)* | PostgreSQL credentials in `prod` |
| `JWT_SECRET` | *(required)* | Secret for signing JWT tokens; generate a unique secret for each environment |
| `JWT_EXPIRATION` | `86400000` *(24 hours)* | Token expiration in milliseconds |
| `GEMINI_API_KEY` | *(empty)* | Google Gemini API key; AI features require a valid key |
| `GEMINI_MODEL` | `gemini-2.5-flash` | Gemini model variant |
| `CORS_ALLOWED_ORIGINS` | Localhost origins | Comma-separated allowed browser origins; set the production frontend origin |
| `VITE_API_BASE_URL` | `http://localhost:8080` | Frontend API base URL, embedded at build time |

---

## 🚀 Render Deployment

**Free portfolio hosting:** see [zero-cost deployment](docs/FREE-HOSTING.md) and `render.free.yaml`. The original `render.yaml` uses paid plans; do not use it for a zero-cost deployment.

The root [`render.yaml`](render.yaml) Blueprint defines a managed PostgreSQL database, a Docker-based Spring Boot API, and a static React frontend. GitHub Actions validates changes; Render deploys the services from the branch selected in the Blueprint.

### Deploy from a clean Render setup

1. Push the reviewed branch containing `render.yaml` to the repository. In the Render Dashboard, choose **New + → Blueprint**, connect the repository, and select that branch.
2. Review the proposed database and services, then apply the Blueprint. It creates `skillnex-db`, `skillnex-backend`, and `skillnex-frontend`; the backend health-check path is `/actuator/health`.
3. When prompted, provide `GEMINI_API_KEY`. The Blueprint generates `JWT_SECRET` and links the backend database variables to the managed database. Do not copy database credentials into source files.
4. Wait for the database to become available, then confirm the backend service deploys successfully and its `/actuator/health` check is green. Confirm the frontend service finishes its build and uses the deployed backend URL.
5. In the backend service settings, confirm `CORS_ALLOWED_ORIGINS` is the exact frontend origin. The Blueprint value is `https://skillnex-frontend.onrender.com`. If using a custom domain, update this origin and the frontend `VITE_API_BASE_URL`, then redeploy both affected services.
6. Open each service's **Environment** settings and verify the following variable names are present. The Blueprint supplies fixed values, generated secrets, or database-linked values where configured; `GEMINI_API_KEY` is the user-provided secret.

Render environment variable names:

- `SPRING_PROFILES_ACTIVE`
- `PORT`
- `DB_HOST`
- `DB_PORT`
- `DB_NAME`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET`
- `JWT_EXPIRATION`
- `GEMINI_API_KEY`
- `GEMINI_MODEL`
- `CORS_ALLOWED_ORIGINS`
- `VITE_API_BASE_URL`

### Client IP behind Render's proxy

Public requests reach the backend through Render's edge proxy, which forwards
the originating client address in `X-Forwarded-For` (the header can contain a
proxy chain). The production profile enables
`server.forward-headers-strategy=framework`, so Spring processes forwarded
headers before the rate limiter reads `request.getRemoteAddr()`. Do not read
the raw `X-Forwarded-For` header directly: clients can supply untrusted header
values. `RateLimitFilterTest` verifies the forwarded client address is used.

### Post-deployment smoke checklist

Before inviting users, provision a teacher account through a trusted administrative process; public signup is limited to student accounts. Use non-production test accounts for these checks.

- [ ] Open the backend `/actuator/health` endpoint and confirm it returns HTTP 200 with `"status":"UP"`.
- [ ] Sign up with a unique student email and a password that meets the 8-character minimum.
- [ ] Log in with the new account, confirm the dashboard loads, then sign out and back in.
- [ ] Log in using the provisioned teacher account, create and publish an exam with questions, and confirm it appears in the student exam list.
- [ ] Log in as the student, start the exam, answer and submit it, then confirm the result page displays the expected score and review.
- [ ] Reload the result page and confirm the saved result remains available.

Production schema changes must be delivered as new Flyway migrations; Hibernate is configured to validate, not mutate, the production schema. Configure database backups and retention in Render before handling real user data.

---

## 📁 Project Structure

```
Skillnex/
├── backend/                             # Spring Boot 3.5 Java Backend
│   ├── src/main/java/com/learnova/
│   │   ├── config/                      # Security & CORS configuration
│   │   ├── controller/                  # REST Controllers (Auth, AI, Exam, Subject, Admin)
│   │   ├── dto/                         # Data Transfer Objects & Requests
│   │   ├── model/                       # JPA Entity Models (15 Entities)
│   │   ├── repository/                  # Spring Data Repositories
│   │   ├── security/                    # JWT Provider & Auth Filters
│   │   ├── service/                     # Business Logic (AI, Exam, User services)
│   │   └── LearnovaApplication.java     # Spring Boot Entry Point
│   ├── src/main/resources/
│   │   ├── application*.properties      # Profile-specific settings
│   │   └── db/migration/                # Flyway schema migrations
│   └── pom.xml                          # Maven dependencies
│
├── frontend/                            # React + Vite Frontend Client
│   ├── src/
│   │   ├── components/layout/           # Navbar, Sidebar, Shell layouts
│   │   ├── context/                     # AuthContext & ThemeContext (Light/Dark)
│   │   ├── pages/                       # Landing, Dashboard, Subject, Exams, Doubts, Admin
│   │   ├── services/                    # Axios API service integrations
│   │   ├── App.jsx                      # Route definitions
│   │   ├── index.css                    # Glassmorphism & EdTech Design Tokens
│   │   └── main.jsx                     # Application bootstrap
│   ├── package.json                     # Frontend dependencies & scripts
│   └── vite.config.js                   # Vite configuration & proxy
│
├── docker-compose.yml                   # Local PostgreSQL + API + frontend
├── render.yaml                          # Render + PostgreSQL Blueprint
│
├── start.bat                            # Start the backend and frontend on Windows
├── stop.bat                             # Stop both services on Windows
└── README.md                            # Complete Project Documentation
```

---

## 📄 License
This project is open-source and available under the [MIT License](LICENSE).
