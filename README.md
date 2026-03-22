# 🎓 Skillnex – AI-Powered Learning Platform

> A full-stack, AI-driven Learning Management System (LMS) built with **React.js + Spring Boot + Supabase + Claude AI**. Skillnex provides school management, AI-generated notes, a study assistant, online exams with AI proctoring, and a self-study platform — all in one.

---

## 📑 Table of Contents

1. [Project Overview](#1-project-overview)
2. [Tech Stack](#2-tech-stack)
3. [Project Structure](#3-project-structure)
4. [Database Schema](#4-database-schema)
5. [API Endpoints](#5-api-endpoints)
6. [Frontend Pages](#6-frontend-pages)
7. [AI Features](#7-ai-features)
8. [AI Proctoring System](#8-ai-proctoring-system)
9. [User Roles](#9-user-roles)
10. [Environment Setup](#10-environment-setup)
11. [Running the Project](#11-running-the-project)
12. [Build & Deployment](#12-build--deployment)

---

## 1. Project Overview

**Skillnex** (codebase name: Learnova) is an AI-powered learning platform targeting school students, self-study learners, teachers, and school administrators.

### Core Capabilities
| Feature | Description |
|---|---|
| **LMS** | Subject library, topic management, AI-generated notes |
| **School Management** | School registration, class/teacher/student management |
| **AI Study Assistant** | Real-time chat with Claude AI tutor |
| **AI Doubt Solving** | Submit any question → instant AI answer |
| **Online Exams** | Timed exams with question banks |
| **AI Proctored Exams** | Face detection + tab-switch monitoring |
| **Progress Tracking** | Per-subject completion tracking |
| **Notifications** | In-app alerts for exams, results, reminders |

### Build Phases
- **Phase 1** – Auth, School & User Management
- **Phase 2** – Subjects, Topics, Student Enrollment
- **Phase 3** – AI Notes & Study Assistant
- **Phase 4** – Online Exams & AI Proctoring
- **Phase 5** – Analytics, Progress & Notifications

---

## 2. Tech Stack

| Layer | Technology | Purpose |
|---|---|---|
| **Frontend** | React.js 19 + Vite | SPA, routing, UI components |
| **Styling** | Vanilla CSS (custom design system) | Dark-mode, glassmorphism, animations |
| **Backend** | Spring Boot 3.2 (Java 17) | REST APIs, business logic |
| **Database** | Supabase (PostgreSQL) | Data storage, real-time |
| **Auth** | Supabase Auth (JWT) | Login, signup, role-based access |
| **File Storage** | Supabase Storage | Notes, assignments, images |
| **AI** | Anthropic Claude API (`claude-3-5-sonnet`) | Notes, assistant, doubt solving |
| **Proctoring** | WebRTC + face-api.js | Camera, face detection |
| **HTTP Client** | Axios | Frontend → Backend requests |
| **Notifications** | react-hot-toast | UI alerts / toasts |
| **Icons** | lucide-react | UI icons |

---

## 3. Project Structure

```
Skillnex/
├── frontend/                          ← React + Vite App
│   ├── src/
│   │   ├── App.jsx                    ← Router + layout shell
│   │   ├── index.css                  ← Full design system CSS
│   │   ├── main.jsx                   ← Entry point
│   │   ├── context/
│   │   │   └── AuthContext.jsx        ← Supabase auth state + role
│   │   ├── services/
│   │   │   ├── supabaseClient.js      ← Supabase client init
│   │   │   └── apiService.js          ← Axios + API call functions
│   │   ├── components/
│   │   │   └── layout/
│   │   │       ├── Navbar.jsx         ← Top nav bar
│   │   │       ├── Sidebar.jsx        ← Role-aware side nav
│   │   │       └── ProtectedRoute.jsx ← Auth guard
│   │   └── pages/
│   │       ├── LandingPage.jsx        ← Public homepage
│   │       ├── LoginPage.jsx          ← Supabase login
│   │       ├── SignupPage.jsx         ← Signup + role selection
│   │       ├── DashboardPage.jsx      ← Role-based dashboard
│   │       ├── AssistantPage.jsx      ← AI chat interface
│   │       ├── DoubtsPage.jsx         ← Submit doubt + AI answer
│   │       ├── SubjectsPage.jsx       ← Browse subjects
│   │       └── SubjectPage.jsx        ← Topics + AI Notes viewer
│   ├── .env                           ← Frontend env vars
│   ├── package.json
│   └── vite.config.js
│
├── backend/                           ← Spring Boot App
│   ├── src/main/java/com/learnova/
│   │   ├── LearnovaApplication.java   ← Main entry point
│   │   ├── config/
│   │   │   ├── SecurityConfig.java    ← JWT + Spring Security
│   │   │   ├── CorsConfig.java        ← CORS setup
│   │   │   └── ClaudeApiConfig.java   ← Claude API credentials
│   │   ├── controller/                ← REST Controllers (10 total)
│   │   │   ├── AINotesController.java
│   │   │   ├── AIAssistantController.java
│   │   │   ├── DoubtController.java
│   │   │   ├── SubjectController.java
│   │   │   ├── SchoolController.java
│   │   │   ├── QuizController.java
│   │   │   ├── ExamController.java
│   │   │   ├── ProctoringController.java
│   │   │   ├── ProgressController.java
│   │   │   └── NotificationController.java
│   │   ├── service/                   ← Business logic (8 services)
│   │   │   ├── ClaudeService.java     ← Core Claude API integration
│   │   │   ├── AINotesService.java
│   │   │   ├── AIAssistantService.java
│   │   │   ├── DoubtService.java
│   │   │   ├── SchoolService.java
│   │   │   ├── SubjectService.java
│   │   │   ├── QuizService.java
│   │   │   ├── ExamService.java
│   │   │   ├── ProctoringService.java
│   │   │   ├── ProgressService.java
│   │   │   └── NotificationService.java
│   │   ├── repository/                ← JPA Repositories (9 total)
│   │   │   ├── UserRepository.java
│   │   │   ├── SchoolRepository.java
│   │   │   ├── SubjectRepository.java
│   │   │   ├── TopicRepository.java
│   │   │   ├── QuizRepository.java
│   │   │   ├── ExamRepository.java
│   │   │   ├── ExamAttemptRepository.java
│   │   │   ├── ProctoringLogRepository.java
│   │   │   └── DoubtRepository.java
│   │   ├── model/                     ← JPA Entities (10 total)
│   │   │   ├── User.java
│   │   │   ├── School.java
│   │   │   ├── Subject.java
│   │   │   ├── Topic.java
│   │   │   ├── Quiz.java
│   │   │   ├── Question.java
│   │   │   ├── Exam.java
│   │   │   ├── ExamAttempt.java
│   │   │   ├── ProctoringLog.java
│   │   │   └── Doubt.java
│   │   └── dto/                       ← Request/Response DTOs
│   │       ├── AINotesRequest.java
│   │       ├── AINotesResponse.java
│   │       ├── ChatRequest.java
│   │       ├── ChatResponse.java
│   │       ├── DoubtRequest.java
│   │       └── ProctoringLogRequest.java
│   ├── src/main/resources/
│   │   └── application.properties     ← App config
│   └── pom.xml
│
└── database/
    └── schema.sql                     ← Full PostgreSQL schema
```

---

## 4. Database Schema

All tables use `UUID` primary keys. Run `database/schema.sql` in your Supabase SQL editor.

### `users`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | auto-generated |
| email | VARCHAR(255) UNIQUE | |
| full_name | VARCHAR(255) | |
| role | VARCHAR(50) | `platform_admin`, `school_admin`, `teacher`, `student_school`, `student_self` |
| phone | VARCHAR(20) | optional |
| avatar_url | TEXT | optional |
| is_active | BOOLEAN | default `true` |
| created_at | TIMESTAMP | |
| updated_at | TIMESTAMP | |

### `schools`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| name | VARCHAR(255) | |
| address | TEXT | |
| email | VARCHAR(255) | |
| phone | VARCHAR(20) | |
| logo_url | TEXT | |
| admin_id | UUID → users | school admin |
| is_active | BOOLEAN | default `true` |
| created_at | TIMESTAMP | |

### `classes`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| school_id | UUID → schools | |
| name | VARCHAR(100) | e.g. "Class 10", "MCA Sem 1" |
| grade_level | VARCHAR(50) | |
| academic_year | VARCHAR(20) | |
| created_at | TIMESTAMP | |

### `subjects`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| name | VARCHAR(255) | |
| description | TEXT | |
| class_id | UUID → classes | |
| teacher_id | UUID → users | |
| thumbnail_url | TEXT | |
| created_at | TIMESTAMP | |

### `topics`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| subject_id | UUID → subjects | |
| title | VARCHAR(255) | |
| description | TEXT | |
| order_index | INTEGER | ordering within subject |
| created_at | TIMESTAMP | |

### `enrollments`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| student_id | UUID → users | |
| class_id | UUID → classes | |
| school_id | UUID → schools | |
| enrolled_at | TIMESTAMP | |
| UNIQUE | (student_id, class_id) | no duplicate enrollment |

### `ai_notes`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| topic_id | UUID → topics | |
| generated_by | UUID → users | |
| content | TEXT | AI-generated content |
| grade_level | VARCHAR(50) | |
| note_type | VARCHAR(50) | `summary`, `explanation`, `key_points`, `examples` |
| created_at | TIMESTAMP | |

### `quizzes`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| topic_id | UUID → topics | |
| title | VARCHAR(255) | |
| duration_minutes | INTEGER | |
| total_marks | INTEGER | |
| created_by | UUID → users | |
| is_active | BOOLEAN | |
| created_at | TIMESTAMP | |

### `questions`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| quiz_id | UUID → quizzes | |
| question_text | TEXT | |
| option_a | TEXT | |
| option_b | TEXT | |
| option_c | TEXT | |
| option_d | TEXT | |
| correct_option | CHAR(1) | A, B, C, or D |
| marks | INTEGER | default 1 |
| created_at | TIMESTAMP | |

### `exams`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| subject_id | UUID → subjects | |
| title | VARCHAR(255) | |
| description | TEXT | |
| duration_minutes | INTEGER | |
| total_marks | INTEGER | |
| scheduled_at | TIMESTAMP | |
| is_proctored | BOOLEAN | enables face detection |
| created_by | UUID → users | |
| status | VARCHAR(50) | `draft`, `scheduled`, `active`, `completed` |
| created_at | TIMESTAMP | |

### `exam_attempts`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| exam_id | UUID → exams | |
| student_id | UUID → users | |
| score | INTEGER | |
| started_at | TIMESTAMP | |
| completed_at | TIMESTAMP | |
| status | VARCHAR(50) | `in_progress`, `completed`, `terminated` |
| termination_reason | TEXT | if terminated by proctoring |
| created_at | TIMESTAMP | |

### `proctoring_logs`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| exam_attempt_id | UUID → exam_attempts | |
| student_id | UUID → users | |
| violation_type | VARCHAR(100) | `face_not_found`, `multiple_faces`, `tab_switch`, `fullscreen_exit` |
| violation_message | TEXT | |
| warning_count | INTEGER | |
| snapshot_url | TEXT | base64 or storage URL |
| logged_at | TIMESTAMP | |

### `doubts`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| student_id | UUID → users | |
| subject_id | UUID → subjects | optional |
| question | TEXT | |
| image_url | TEXT | optional image |
| ai_answer | TEXT | Claude-generated answer |
| teacher_answer | TEXT | optional manual answer |
| status | VARCHAR(50) | `open`, `answered` |
| created_at | TIMESTAMP | |

### `notifications`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| user_id | UUID → users | |
| title | VARCHAR(255) | |
| message | TEXT | |
| type | VARCHAR(50) | `exam`, `assignment`, `result`, `reminder` |
| is_read | BOOLEAN | default `false` |
| created_at | TIMESTAMP | |

### `progress_tracking`
| Column | Type | Notes |
|---|---|---|
| id | UUID PK | |
| student_id | UUID → users | |
| subject_id | UUID → subjects | |
| topics_completed | INTEGER | |
| total_topics | INTEGER | |
| completion_percentage | DECIMAL(5,2) | |
| last_studied_at | TIMESTAMP | |
| updated_at | TIMESTAMP | |

---

## 5. API Endpoints

> All protected endpoints require `Authorization: Bearer <supabase_jwt>`

### AI Notes — `/api/ai/notes`
| Method | Path | Body | Description |
|---|---|---|---|
| POST | `/generate` | `{topicName, gradeLevel, noteType, topicId}` | Generate AI notes |
| POST | `/simplify` | `{content, gradeLevel}` | Simplify existing notes |
| POST | `/expand` | `{content, gradeLevel}` | Expand with more detail |
| POST | `/summarize` | `{content}` | Bullet-point summary |
| POST | `/questions` | `{topicName, gradeLevel, count}` | Generate practice questions |

### AI Assistant — `/api/ai/assistant`
| Method | Path | Body | Description |
|---|---|---|---|
| POST | `/chat` | `{message, history[], subjectContext}` | Chat with AI tutor |

### Doubts — `/api/doubts`
| Method | Path | Description |
|---|---|---|
| POST | `/` | Submit a doubt (triggers AI answer) |
| GET | `/{id}` | Get doubt with AI answer |
| GET | `/student/{studentId}` | Get all doubts by student |

### Subjects — `/api/subjects`
| Method | Path | Description |
|---|---|---|
| GET | `/` | List all subjects |
| POST | `/` | Create subject |
| GET | `/{id}` | Get subject by ID |
| GET | `/{id}/topics` | Get topics for a subject |
| POST | `/{id}/topics` | Add topic to subject |

### Schools — `/api/schools`
| Method | Path | Description |
|---|---|---|
| POST | `/` | Register school |
| GET | `/` | List all schools |
| GET | `/{id}` | Get school |
| PUT | `/{id}` | Update school |

### Quizzes — `/api/quizzes`
| Method | Path | Description |
|---|---|---|
| POST | `/` | Create quiz |
| GET | `/{id}` | Get quiz |
| GET | `/topic/{topicId}` | Get quizzes for topic |

### Exams — `/api/exams`
| Method | Path | Description |
|---|---|---|
| POST | `/` | Create exam |
| GET | `/{id}` | Get exam |
| GET | `/subject/{subjectId}` | Get exams for subject |
| PUT | `/{id}/schedule` | Schedule exam (status → scheduled) |

### Proctoring — `/api/proctor`
| Method | Path | Description |
|---|---|---|
| POST | `/log` | Log a violation |
| POST | `/terminate` | Terminate exam attempt |
| GET | `/logs/{attemptId}` | Get all violation logs |

### Progress — `/api/progress`
| Method | Path | Description |
|---|---|---|
| GET | `/{studentId}` | Get student progress |
| PUT | `/update` | Update progress entry |

### Notifications — `/api/notifications`
| Method | Path | Description |
|---|---|---|
| GET | `/{userId}` | Get notifications for user |
| PUT | `/{id}/read` | Mark as read |

---

## 6. Frontend Pages

### 🌐 Landing Page — `/`
- Hero section with animated gradient background
- Feature cards: AI Notes, Study Assistant, Proctored Exams, Doubt Solving
- Stats bar: students, sessions, schools, satisfaction rate
- CTA section → Sign Up
- Fully public (no auth required)

### 🔐 Login Page — `/login`
- Email + password form
- Supabase `signInWithPassword`
- On success → redirects to `/dashboard`
- Shows toast on error

### 📝 Signup Page — `/signup`
- Full name, email, password fields
- **Role selection grid**: School Student / Self-Study Student / Teacher / School Admin
- Supabase `signUp` with `user_metadata: { full_name, role }`
- Redirects to `/login` after confirmation

### 📊 Dashboard Page — `/dashboard` *(Protected)*
- **Students** see: quick links to Subjects, AI Assistant, Doubts + a learning tip
- **Teachers** see: My Subjects link + AI Assistant link
- Role determined from `AuthContext.userRole`

### 💬 AI Assistant Page — `/assistant` *(Protected)*
- Chat window with message bubbles (AI vs User styled differently)
- Optional subject context input (prepended to each message)
- Calls `POST /api/ai/assistant/chat` with message history
- Enter key to send, Shift+Enter for new line
- Loading indicator while AI is responding

### ❓ Doubts Page — `/doubts` *(Protected)*
- Subject field (optional) + question textarea
- On submit → calls `POST /api/doubts` → AI answers inline
- Shows AI answer below the form on success

### 📚 Subjects Page — `/subjects` *(Protected)*
- Fetches all subjects from backend
- Search/filter box (client-side filtering)
- Subject cards grid → click to navigate to `/subjects/:id`
- Empty state shown when no subjects exist

### 📖 Subject Detail Page — `/subjects/:id` *(Protected)*
- **Left sidebar**: Topic list for the subject (clickable)
- **Main area**:
  - Note type selector (Explanation / Summary / Key Points / Examples)
  - Grade level input (e.g. "Class 10")
  - **Generate AI Notes** button → calls `/api/ai/notes/generate`
  - Three transform tools: **Simplify** / **Expand** / **Summarize** (active after notes generated)
  - Notes rendered as formatted text

---

## 7. AI Features

All AI features are powered by **Anthropic Claude API** (`claude-3-5-sonnet-20241022`), integrated via the `ClaudeService` Spring Boot service.

### AI Notes Generation
Supports 4 note types with tailored prompts:
- **Explanation** — detailed breakdown with real-world examples
- **Summary** — concise overview with key idea and bullet recap
- **Key Points** — numbered facts, formulas, and definitions
- **Examples** — diverse solved examples and visual descriptions

Plus 3 transform tools on any existing notes:
- **Simplify** — rewrite for lower comprehension level
- **Expand** — add depth, more examples and detail
- **Summarize** — condense to bullet points

### AI Study Assistant
- System prompt positions Claude as "Learnova AI" — a friendly, encouraging tutor
- Sends full conversation history with each request
- Optional subject context prepended to message
- Handles errors gracefully (shows fallback message)

### AI Doubt Solver
- On doubt submission, backend immediately calls Claude with the question + subject context
- Prompt instructs Claude to provide step-by-step explanations suitable for students
- Answer stored in `doubts.ai_answer` and returned to frontend

---

## 8. AI Proctoring System

For exams with `is_proctored = true`, the frontend activates:

### Detection (face-api.js)
- Camera permission requested on exam start
- `TinyFaceDetector` model runs every **3 seconds**
- **0 faces** → `face_not_found` violation
- **2+ faces** → `multiple_faces` violation

### Tab / Fullscreen Detection
```javascript
document.addEventListener('visibilitychange', () => {
  if (document.hidden) logViolation('tab_switch')
})
document.addEventListener('fullscreenchange', () => {
  if (!document.fullscreenElement) logViolation('fullscreen_exit')
})
```

### Violation Thresholds
| Violation | Max Warnings Before Termination |
|---|---|
| `face_not_found` | 3 |
| `multiple_faces` | 2 |
| `tab_switch` | 2 |
| `fullscreen_exit` | 2 |

### API Flow
1. Frontend detects violation → `POST /api/proctor/log`
2. Warning count reaches threshold → `POST /api/proctor/terminate`
3. Exam attempt status set to `terminated` + reason logged

---

## 9. User Roles

| Role | Value in DB | Access |
|---|---|---|
| Platform Admin | `platform_admin` | Full platform access, all schools |
| School Admin | `school_admin` | Manage own school, classes, teachers |
| Teacher | `teacher` | Create subjects/topics/exams, view students |
| School Student | `student_school` | Enrolled classes, AI tools, exams |
| Self-Study Student | `student_self` | Independent AI tools, no school enrollment |

Role is stored in `users.role` and in Supabase `user_metadata.role` (JWT claim).

Frontend sidebar and dashboard are filtered based on role from `AuthContext.userRole`.

---

## 10. Environment Setup

### Prerequisites
- Java 17+
- Maven 3.8+
- Node.js 18+
- Supabase account (free tier is fine)
- Anthropic API key

### Supabase Setup
1. Go to [supabase.com](https://supabase.com) → create a project
2. In **SQL Editor**, run `database/schema.sql` to create all tables
3. Go to **Settings → API**:
   - Copy **Project URL** → `VITE_SUPABASE_URL` + `supabase.url`
   - Copy **anon public key** → `VITE_SUPABASE_ANON_KEY`
   - Copy **JWT Secret** → `supabase.jwt.secret`
4. Enable **Email Auth** in Authentication → Providers

### Frontend `.env`
```env
VITE_SUPABASE_URL=https://your-project.supabase.co
VITE_SUPABASE_ANON_KEY=your-anon-key
VITE_API_BASE_URL=http://localhost:8080
```

### Backend `application.properties`
```properties
server.port=8080

# Database (H2 in-memory for local dev)
spring.datasource.url=jdbc:h2:mem:testdb
spring.datasource.username=sa
spring.datasource.password=
spring.datasource.driver-class-name=org.h2.Driver
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect

# Claude AI
claude.api.key=sk-ant-...your-key...
claude.api.url=https://api.anthropic.com/v1/messages
claude.model=claude-3-5-sonnet-20241022

# Supabase JWT
supabase.jwt.secret=your-jwt-secret
supabase.url=https://your-project.supabase.co

# CORS
cors.allowed.origins=http://localhost:5173

# Logging
logging.level.com.learnova=DEBUG
```

> **For production** with Supabase PostgreSQL, replace the H2 config with:
> ```properties
> spring.datasource.url=jdbc:postgresql://db.<ref>.supabase.co:5432/postgres
> spring.datasource.username=postgres
> spring.datasource.password=your-db-password
> spring.datasource.driver-class-name=org.postgresql.Driver
> spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
> spring.jpa.hibernate.ddl-auto=update
> ```

### Get Your Anthropic API Key
1. Go to [console.anthropic.com](https://console.anthropic.com)
2. API Keys → Create Key
3. Paste into `claude.api.key` in `application.properties`

---

## 11. Running the Project

### Backend (Spring Boot)
```bash
cd backend

# First time: install dependencies & build
mvn clean package -DskipTests

# Run the server
mvn spring-boot:run
# → Available at: http://localhost:8080
# → H2 Console: http://localhost:8080/h2-console
```

### Frontend (React + Vite)
```bash
cd frontend

# Install dependencies
npm install

# Start dev server
npm run dev
# → Available at: http://localhost:5173
```

### Running Both Together
Open two terminals and run backend and frontend simultaneously. The frontend proxies API calls to `http://localhost:8080` via `VITE_API_BASE_URL`.

---

## 12. Build & Deployment

### Frontend Production Build
```bash
cd frontend
npm run build
# → Output in frontend/dist/
```

Deploy `dist/` to **Vercel** or **Netlify** (drag and drop or git integration).

### Backend Production JAR
```bash
cd backend
mvn clean package -DskipTests
# → JAR at backend/target/learnova-backend-1.0.0.jar
java -jar target/learnova-backend-1.0.0.jar
```

Deploy to **Railway** or **Render** (free tier supports Spring Boot).

### Environment Variables for Production
Set these in your hosting provider's dashboard (never commit real secrets):

**Frontend (Vercel/Netlify):**
```
VITE_SUPABASE_URL
VITE_SUPABASE_ANON_KEY
VITE_API_BASE_URL      ← your deployed backend URL
```

**Backend (Railway/Render):**
```
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
CLAUDE_API_KEY
SUPABASE_JWT_SECRET
SUPABASE_URL
CORS_ALLOWED_ORIGINS   ← your deployed frontend URL
```

---

## 📌 Key Dependencies

### Frontend (`package.json`)
| Package | Version | Purpose |
|---|---|---|
| react | ^19.2.4 | UI framework |
| react-dom | ^19.2.4 | DOM rendering |
| react-router-dom | ^7.13.1 | Client-side routing |
| @supabase/supabase-js | ^2.99.3 | Auth + database client |
| axios | ^1.13.6 | HTTP requests to backend |
| face-api.js | ^0.22.2 | AI proctoring face detection |
| lucide-react | ^0.577.0 | Icons |
| react-hot-toast | ^2.6.0 | Toast notifications |

### Backend (`pom.xml`)
| Dependency | Purpose |
|---|---|
| spring-boot-starter-web | REST API |
| spring-boot-starter-data-jpa | Database ORM |
| spring-boot-starter-security | JWT auth |
| spring-boot-starter-validation | Request validation |
| postgresql | PostgreSQL JDBC driver |
| h2 | In-memory DB for local dev |
| lombok | Reduce boilerplate |
| jackson-databind | JSON serialization |

---

## ⚠️ Important Notes

- **H2 database** is used for local development only — data resets on every restart
- Switch to **PostgreSQL** (Supabase) for persistent data in production
- The `supabase.jwt.secret` must match your Supabase project's JWT secret exactly
- The Anthropic API key has usage costs — monitor at [console.anthropic.com](https://console.anthropic.com)
- `face-api.js` requires **camera permission** and works only over `https://` in production (not `http://`)
- CORS is configured to allow only `cors.allowed.origins` — update for production frontend URL

---

*Built with ❤️ using Spring Boot, React, Supabase & Anthropic Claude*
