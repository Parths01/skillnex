# 🎓 Skillnex – AI-Powered Learning & Proctored Examination Platform

[![React](https://img.shields.io/badge/Frontend-React%20%7C%20Vite-61DAFB?logo=react&logoColor=black)](https://reactjs.org/)
[![Spring Boot](https://img.shields.io/badge/Backend-Spring%20Boot%204.0-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/Database-PostgreSQL%20%2F%20H2-4169E1?logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Google Gemini](https://img.shields.io/badge/AI-Google%20Gemini%20API-8E75B2?logo=google&logoColor=white)](https://ai.google.dev/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

**Skillnex** is an intelligent, full-stack EdTech and digital assessment platform that unites personalized AI-driven study workflows, automated curriculum management, study-focused academic support, and a timed assessment engine with browser-event warnings. Skillnex is for users aged 18+. See [Skillnex Project Policy and Agent Instructions](AGENTS.md).

---

## 📌 Table of Contents
1. [Problem Statement](#-problem-statement)
2. [Our Solution](#-our-solution)
3. [Key Features](#-key-features)
4. [System Architecture](#-system-architecture)
5. [End-to-End Workflow Diagrams](#-end-to-end-workflow-diagrams)
6. [Technology Stack](#-technology-stack)
7. [Database Schema](#-database-schema)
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

* 🤖 **AI Study Workspace (Gemini Helium):** Generates curriculum-aligned structured notes (comprehensive explanations, summaries, key takeaways, and practice examples) on demand with customizable grade-level context.
* 💬 **Academic Doubt Solver:** A study-focused assistant for academic questions, subject to provider availability, with teacher review and escalation.
* 🛡️ **Timed Assessments:** An exam engine with server-enforced deadlines, browser focus/tab warnings, automated grading and persisted result review.
* 🏛️ **College Learning Management:** A single-college workspace for administrators, teachers, classes, curriculum, assessments, and students.
* 🎨 **Modern EdTech Design System:** Forest-green and cream Studio UI with responsive dual Light and Dark modes designed for low glare during night study.

---

## Unified Study Library and RAG

The authenticated Study Library (`/curriculum`) offers 611 original grade 1–12 study chapter records across 19 subjects, with notes, key concepts and practice questions. Browse by grade and subject or search by topic. Overlapping concepts are grouped into a neutral learning progression; students see chapter titles rather than board labels.

The student Profile page saves School (grades 1–10), Junior College (grades 11–12), Undergraduate, Postgraduate or Other course plus the appropriate grade/course and optional study year. Study Library and AI default to the saved academic level; explicit chapter choices remain available for revision. The library also has 33 original undergraduate/postgraduate computer-science starter chapters (21 UG, 12 PG), with 66 practice explanations, for BCA, BSc CS, MCA and MSc CS—browse by stage and course. This is not a complete university syllabus.

The backend indexes curated curriculum records and uses bounded, lexical relevance retrieval to ground AI study explanations and doubt answers in real chapter material, with chapter citations. It does not require a vector database or paid embedding service. If Gemini is unavailable, a policy-approved relevant curated excerpt can be displayed as a clearly labeled local retrieval result. Study-only restrictions, adult access and active-exam safeguards still apply. See [corpus and coverage documentation](docs/curriculum/README.md) and [project policy](AGENTS.md).

**Personal learning progress:** Students can mark chapters complete, record self-assessed practice and revisit recommended topics. The application prioritizes recorded self-assessment below 60% without treating it as verified mastery or assuming unattempted material is weak. This data stays distinct from exam results.

**Saved study answers:** Safe, successfully generated public curriculum explanations may be reused for normalized exact or confidently equivalent questions with compatible education level and chapter context. Cached results are labeled and include genuine chapter citations; no fresh Gemini call is needed on a hit. The PostgreSQL cache expires after 30 days and holds up to 5,000 entries, never stores raw private prompts or user identities, and still enforces exam and academic policy checks. Authenticated learners can rate actual saved study answers; repeated credible negative votes temporarily hold reuse and an explicitly labeled curated excerpt is served instead. Feedback is not independent fact checking.

## Local development credentials

Synthetic development accounts are seeded only outside the production profile. Set a unique `SKILLNEX_DEV_SEED_PASSWORD` in the local environment before initializing the database if you need to sign in as a seeded admin or teacher. Without an explicitly supplied password, fixture credentials are generated and not logged. The real-browser CI suite injects a fresh random fixture password automatically. No production user or credential is seeded. Existing local databases must have their fixture accounts reset or be reinitialized through the developer’s normal safe workflow if changing the fixture password.

## Teacher workspace

The Studio teacher dashboard uses real scoped counts and links to assigned classes and rosters, subjects and topics, assessments, analytics and learner doubts. Teachers see only authorized class and subject records; first class assignment and enrollment remain administrator-controlled. Private staff notes and bounded local PDF extraction are not transmitted to the free AI provider. AI study material and assessment suggestions are drafts requiring human review. New exams and quizzes must be explicitly published after authoring valid questions; published answer keys are protected and existing learner deadlines/results are preserved. Analytics distinguishes scored submissions from other attempt states and only shows reported browser-focus events, not identity or cheating determinations. Class-routed teacher replies persist and produce private in-app learner notifications.

### Classroom workflows

| Workspace | Teacher | Student |
|---|---|---|
| Class materials | `/teacher/materials`: review a saved private note or readable extracted PDF text; explicitly confirm the exact content/audience before publishing | `/student/materials`: read active published copies only for currently enrolled classes |
| Homework | `/assignments`: draft for an owned subject and assigned class, set instructions, a future deadline and maximum marks; publish, review and manually grade | `/assignments`: read published homework and submit one final text response before the server deadline; view own grade and feedback |
| Announcements | `/announcements`: publish or withdraw your class notice; optional date-only deadline | `/announcements`: read authorized class notices, including upcoming/due-today/past-due dates in IST |
| Teaching planner | `/planner`: maintain private dated plans with optional assigned topic, title, preparation notes and manual status | Not a student-facing schedule or attendance record |
| Question bank | `/question-bank`: standalone MCQ practice bank with subject, topic, teacher-rated difficulty, exact marks, text search and bounded pagination | Existing practice questions remain separate from exam/quiz answer keys |
| Performance insights | `/analytics`: score distribution, recorded topic completion gaps, latest low-score follow-up cues, scheduled assessment coverage and elapsed stored attempt deadlines for current class enrollments | Private independent-study activity and self-assessment are not shared with teachers |

Publishing materials creates a reviewed text snapshot. Editing the private original does not silently change a published copy; replacement requires fresh review and confirmation, and withdrawal removes learner access without deleting the private source. Publication does not expose the original PDF file or create a public link. Homework submissions are text-only, immutable after submission, idempotent on identical transport retries, and graded manually with bounded marks and private feedback. Published homework cannot be edited; late or replacement submissions are rejected. Announcements are an in-app feed, not SMS, email, scheduled notifications or automatic assignment reminders. Their date labels are informational. Planner completion is teacher-entered, not measured attendance. Practice metadata is optional: existing questions without tags remain uncategorized/unrated rather than being assigned invented values. All current bank questions use the multiple-choice format.

### Administration and learner insights

The admin workspace (`/admin-classes`, `/all-users`, `/platform-analytics`, `/audit-logs`, `/system`) uses paginated directories and bounded operational views. The class directory lists actual enrollment, subject and active-teacher counts, plus class-specific roster and subject assignment pages. The paginated class-directory roster records exclude unnecessary contact details, private work and individual learning profiles. User directory search, role and status filters use minimized account summaries, with email only in the admin account directory; credentials and password hashes are never included. Existing admin controls retain responsibility for class creation, first subject assignment/enrollment and active-account management.

Teacher class insights are derived from real valid scored submissions and recorded topic/assessment data for currently enrolled learners; missing records are not evidence of weakness or nonattendance. A low latest score (below 40%) is a review cue, not a diagnosis, and an exam opening time is not its due date. No fabricated analytics, independent study disclosure or AI-generated performance diagnoses. This workspace is not an institution-certified LMS or a guaranteed retention/backup service.

## ✨ Key Features

### 1. 📚 Smart Learning & Curriculum Browser
* Hierarchical organization: **College ➔ Classes ➔ Subjects ➔ Topics**.
* Interactive topic syllabus with live completion tracking and visual progress bars.
* Topic-level quizzes to reinforce comprehension before advancing.

### 2. ⚡ AI Study Note Generation
* Generates rich markdown study material using **Google Gemini Helium**.
* Supports multiple generation modes: `Comprehensive Explanation`, `Quick Summary`, `Key Bullet Points`, and `Practice Examples`.
* Grade-tailored outputs ensuring age-appropriate depth and readability.

### 3. 📝 Assessment & Proctoring Engine
* Timed exam execution with dynamic question palette and instantaneous response saving.
* **Live Anti-Cheating Logs:** Records actual browser focus/tab events directly to `proctoring_logs`.
* Automatic score calculation, performance breakdown, correct answer review, and pass/fail certification.

### 4. 🙋 AI Doubt Assistant
* Instant academic Q&A with clear markdown explanations and step-by-step derivations.
* Filterable doubt repository allowing students to track unresolved vs. answered queries.

### 5. 🏢 College Administration Hub
* Central administration workspace for managing classes, assigning subject educators, and enrolling students.
* Operational class directory, authorized learner rosters, account status and actual platform activity with pagination.
* Reviewed class publications, text homework, in-app announcements and private teaching plans connect classroom and learner workflows.

---

## 🏗️ System Architecture

```mermaid
flowchart TD
    subgraph Client["Frontend Client (React + Vite)"]
        UI["Studio learning UI\n(Dual Light/Dark Mode)"]
        State["Auth Context & Theme Provider"]
        Axios["API Client (JWT Bearer Token)"]
        UI --> State --> Axios
    end

    subgraph Backend["Spring Boot 4.0 Backend Service"]
        Sec["Spring Security & JWT Filter"]
        Ctrl["REST API Controllers\n(Auth, Subjects, Exams, AI, Admin)"]
        Svc["Service Layer\n(Business Logic & Validation)"]
        Repo["Spring Data JPA Repositories"]
        
        Sec --> Ctrl --> Svc --> Repo
    end

    subgraph External["External Integrations"]
        Gemini["Google Gemini AI API\n(gemini-helium)"]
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
    participant AI as Gemini Helium
    participant DB as Database (ai_notes)

    Student->>UI: Select Topic & Click "Generate Notes"
    UI->>API: POST /api/ai/notes/generate (topicId, gradeLevel, noteType)
    API->>AI: Send Structured Prompt with Curriculum Context
    AI-->>API: Streamed / Formatted Markdown Content
    API->>DB: INSERT into ai_notes (topic_id, content, generated_by)
    API-->>UI: Return Note Response
    UI-->>Student: Render Formatted Study Notes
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
| **Styling & Design** | **Vanilla CSS + Studio design** | Forest green and cream design system, responsive Light/Dark modes, minimal geometric dot grid |
| **Icons & Feedback** | **Lucide React** & **React Hot Toast** | Crisp vector iconography and reactive user notifications |
| **Backend Framework** | **Spring Boot 4.0.11** (Java 25 LTS) | High-performance enterprise REST API backend |
| **Security & Auth** | **Spring Security** + **JWT (JJWT)** | Stateless authentication with Bearer Token role enforcement |
| **Database & ORM** | **PostgreSQL / H2** | Spring Data JPA, Hibernate ORM, and Flyway migrations |
| **Artificial Intelligence** | **Google Gemini Helium API** | Fast curriculum note synthesis and academic doubt answering |
| **Build Tools** | **Maven** (Backend) & **npm / Vite** (Frontend) | Standardized build and packaging systems |

---

## 🗄️ Database Schema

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
├── 11. proctoring_logs    (Browser focus and tab warning records)
├── 12. doubts             (Student questions, AI step-by-step answers, teacher answers)
├── 13. notifications      (System alerts, exam notices, and reminders)
├── 14. progress_tracking  (Student course completion metrics & analytics)
└── 15. subject_materials  (Uploaded subject materials and extracted PDF text)
```

### Versioned extensions

The core schema above omits newer extensions: `platform_activity` (V3), `topic_completions` (V4), `learner_education_profiles` (V6), `academic_response_cache` (V7), `curriculum_progress` (V8), and `academic_answer_feedback` (V9). Exam integrity changes are in V5.

The latest classroom additions use additive migrations:

| Migration | Schema extension |
|---|---|
| V10 — material publication | `material_publications`: reviewed text snapshot, audience, digest, and publication time, linked to a private staff source |
| V11 — homework | `assignments`, `assignment_submissions`: draft/published state, UTC deadline, maximum marks, unique assignment/student submission and manual review fields |
| V12 — announcements | `class_announcements`: class scope, author, publication/withdrawal time, optional date and unique author/request key |
| V13 — planner and practice metadata | `teaching_plans` (teacher and class scope, optional topic, date, status, notes); existing `questions` gains nullable `practice_topic_id` and `practice_difficulty` |

Existing deployments must apply these migrations in order; do not edit applied versions. No historical question difficulty is inferred. The migration scripts are the source of truth for constraints and indexes; the following core diagram does not include all extensions.

### Entity relationship diagram

The diagram shows the core foreign-key relationships.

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
* `GET /api/auth/me/education` — Read the authenticated student's saved education profile.
* `PUT /api/auth/me/education` — Validate and update the authenticated student's own education level.
* `GET /api/curriculum` — List, search and filter study chapters by grade/subject.
* `GET /api/curriculum/{id}` — Retrieve a chapter with notes, concepts and practice questions; board/source metadata is not returned.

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
* `GET /api/classes` — List only classes assigned to the teacher or enrolled by the student; administrators list all classes.
* `POST /api/classes` — Create a class cohort *(Admin)*.
* `POST /api/classes/enroll` — Enroll a student into a class *(Admin; `studentId` and `classId` in the body)*.
* `GET /api/users` — Admin account directory (supports `role`, `status`, `query`, `page`, `size`, and allowlisted `sort`; minimized account summaries).
* `GET /api/users/summary` — Actual role/active-account counts (Admin).
* `GET /api/admin/classes` — Paginated, searchable class directory (Admin).
* `GET /api/admin/classes/{id}/roster` and `/api/admin/classes/{id}/subjects` — Paginated minimal roster and subject-assignment records (Admin).
* `GET /api/notifications/{userId}` — List a user's notifications (supports pagination).
* `GET /api/progress/student/{studentId}` — Retrieve a student's progress under existing resource authorization.

### 7. Classroom workflows

All access is authenticated and scoped on the server. List endpoints have bounded page sizes; no student can browse another class's private records through a direct URL.

* `GET /api/material-publications/teacher` — Private source list for the currently assigned uploading teacher.
* `GET /api/material-publications/teacher/{id}` — Preview source text, title and audience with current review digest; `PUT` at the same path explicitly publishes (`reviewDigest`, `confirmed`), and `DELETE` withdraws the published copy.
* `GET /api/material-publications/student` and `/api/material-publications/student/{id}` — Currently enrolled learner's authorized publication summaries and visible text details.
* `GET /api/assignments` and `/api/assignments/{id}` — Role-scoped homework list/detail; `POST /api/assignments`, `PUT /api/assignments/{id}`, `POST /api/assignments/{id}/publish` — Authorized teacher draft, edit and publish.
* `POST /api/assignments/{id}/submit` — Enrolled student final text submission; `GET /api/assignments/{id}/submissions` and `PUT /api/assignments/{id}/submissions/{submissionId}/grade` — Authorized teacher review/manual grade.
* `GET /api/class-announcements/classes` and `GET /api/class-announcements` — Role-scoped class options and feed; `POST /api/class-announcements` and `PUT /api/class-announcements/{id}/withdraw` — Teacher publication and withdrawal with request-key idempotency.
* `GET /api/teacher/plans?classId=...` — Private teacher plans in an assigned class; `POST /api/teacher/plans`, `PUT /api/teacher/plans/{id}`, `DELETE /api/teacher/plans/{id}` — Create, edit or remove those plans.
* `GET /api/questions/bank/{subjectId}` — Subject-scoped standalone practice bank, filters `topicId`, `difficulty`, `marks`, `search`, `page`, `size`. `topicId=-1` and `difficulty=unrated` select unknown metadata. All are MCQs.
* `GET /api/teacher/analytics` — Authorized teacher class performance and follow-up indicators.

---

## 👥 Role-Based Access Control (RBAC)

| Role | Study & academic AI | Classroom materials / homework / notices | Assessments | Class and account administration |
|---|---|---|---|---|
| **`student`** | Own learning and study-only AI | Read enrolled class publications/notices; submit own published homework and view own grade | Authorized exams and quizzes; own results | No |
| **`teacher`** | Study-only authoring and reviewed drafts | Publish for assigned classes, grade authorized submissions, maintain private plans | Manage owned subjects/assessments; class performance insights | Assigned class roster read only |
| **`admin`** | Policy-limited authorized features | Operational directory and safe metadata; no learner or teacher-only private workflow access | Administration and policy-limited staff access, not student attempts | Create classes/users, assign subjects and enroll students; paginated directory and telemetry |

The server enforces the current role, active account, subject ownership and enrollment; role menus are not an authorization boundary. Public registration is for adult students only.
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
| `GEMINI_MODEL` | `gemini-helium` | Gemini model variant |
| `CORS_ALLOWED_ORIGINS` | Localhost origins | Comma-separated allowed browser origins; set the production frontend origin |
| `VITE_API_BASE_URL` | `http://localhost:8080` | Frontend API base URL, embedded at build time |

---

## 🚀 Render Deployment

**Free portfolio hosting:** see [zero-cost deployment](docs/FREE-HOSTING.md) and `render.free.yaml`. The original `render.yaml` uses paid plans; do not use it for a zero-cost deployment.

The authorized portfolio configuration uses Render's free Docker API and free static frontend, with a separate persistent Neon Free PostgreSQL database. The original paid Blueprint is not an approved deployment route. Deploy the reviewed feature branch only after all CI and security gates pass; do not merge or deploy a different revision implicitly.

### Deploy from a clean Render setup

Follow [the free-hosting setup](docs/FREE-HOSTING.md) and select `render.free.yaml`. Verify the proposed services and database are free before creating anything. Configure the isolated database's TLS connection and a unique JWT secret through the provider dashboard. If enabling AI, use only the dedicated free Gemini key and configured model, respecting provider quotas and handling unavailable states; no billing, paid fallback or exposed frontend key.

Set exact frontend/API origins and health-check path `/actuator/health`. Provision the first adult admin through the secure bootstrap flow; remove bootstrap credentials after verifying login. Never seed demo users in production. Free hosting can sleep when inactive and has resource/request limits; do not use keep-alive traffic or promise commercial uptime.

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

- [ ] Review a synthetic private note or extracted PDF text, explicitly publish it to an assigned class, verify it appears only for enrolled learners, then withdraw it and verify access is removed.
- [ ] Create/edit a synthetic text-homework draft, publish, submit as an enrolled learner, verify duplicate/late submission and another-class restrictions, then grade as the assigned teacher and check private feedback.
- [ ] Publish and withdraw an announcement with a date, verify the in-app deadline label and enrollment restrictions; create/edit/delete a teacher's private lesson plan.
- [ ] Tag/filter standalone practice questions, verify unknown tags are shown honestly, and check teacher class insights and admin directory pagination with synthetic records.

Production schema changes must be delivered as new Flyway migrations; Hibernate validates rather than mutating the production schema. Verify migrations V10–V13 on the intended isolated PostgreSQL test environment and database startup, migration validation and schema integrity on the hosted instance. Do not use real personal data until the operator has independently reviewed privacy, retention, backups and recovery appropriate to the hosting plan.

**Release gate for the latest classroom additions:** integration, local/CI unit and browser tests, migration validation, security scanning and exact deployed revision/health checks remain to be verified before announcing the new classroom release. This document describes the implemented intended behavior; it is not a claim that the revision has already been deployed.

---

## 📁 Project Structure

```
Skillnex/
├── backend/                             # Spring Boot 4.0 Java Backend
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
│   │   ├── index.css                    # Studio & EdTech Design Tokens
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
