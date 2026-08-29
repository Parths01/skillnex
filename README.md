# 🎓 Skillnex – AI-Powered Learning & Proctored Examination Platform

[![React](https://img.shields.io/badge/Frontend-React%20%7C%20Vite-61DAFB?logo=react&logoColor=black)](https://reactjs.org/)
[![Spring Boot](https://img.shields.io/badge/Backend-Spring%20Boot%203.2-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![MySQL](https://img.shields.io/badge/Database-MySQL%20%2F%20H2-4479A1?logo=mysql&logoColor=white)](https://www.mysql.com/)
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
12. [Project Structure](#-project-structure)

---

## 🚨 Problem Statement

Modern educational environments and online learning platforms face critical challenges:

* **One-Size-Fits-All Content:** Students have varied learning paces. Traditional static textbooks lack dynamic explanations, simplified summaries, or targeted examples adapted to individual grade levels.
* **Delayed Doubt Resolution:** Outside classroom hours, students often stall on complex problems with no immediate assistance or step-by-step guidance available.
* **Remote Assessment Integrity Risks:** Online tests and remote assessments suffer from high rates of unauthorized tab-switching, unauthorized assistance, and identity verification loopholes.
* **Fragmented School Administration:** Institutions struggle with disconnected tools for managing student enrollments, subject curriculum planning, question banks, and student performance tracking.

---

## 💡 Our Solution

**Skillnex** delivers a unified, intelligent ecosystem tailored for students, teachers, and school administrators:

* 🤖 **AI Study Workspace (Gemini 2.0 Flash):** Generates curriculum-aligned structured notes (comprehensive explanations, summaries, key takeaways, and practice examples) on demand with customizable grade-level context.
* 💬 **24/7 Interactive Doubt Solver:** An AI tutor capable of dissecting multi-step academic questions instantly, with optional teacher review and escalation.
* 🛡️ **Intelligent Proctored Exams:** An online test engine featuring real-time violation logging (fullscreen exit detection, tab switches, and webcam anomaly tracking) with automated grading and instant result analytics.
* 🏫 **Multi-Tenant Institutional Management:** Complete organizational hierarchy supporting Platform Admins, School Admins, Teachers, School Enrolled Students, and Independent Self Learners.
* 🎨 **Modern EdTech Design System:** Smooth glassmorphic UI with responsive dual Light and Dark modes designed for low glare during night study.

---

## ✨ Key Features

### 1. 📚 Smart Learning & Curriculum Browser
* Hierarchical organization: **School ➔ Classes ➔ Subjects ➔ Topics**.
* Interactive topic syllabus with live completion tracking and visual progress bars.
* Topic-level quizzes to reinforce comprehension before advancing.

### 2. ⚡ AI Study Note Generation
* Generates rich markdown study material using **Google Gemini 2.0 Flash**.
* Supports multiple generation modes: `Comprehensive Explanation`, `Quick Summary`, `Key Bullet Points`, and `Practice Examples`.
* Grade-tailored outputs ensuring age-appropriate depth and readability.

### 3. 📝 Assessment & Proctoring Engine
* Timed exam execution with dynamic question palette and instantaneous response saving.
* **Live Anti-Cheating Logs:** Tracks fullscreen escapes, browser tab changes, and camera anomalies directly to `proctoring_logs`.
* Automatic score calculation, performance breakdown, correct answer review, and pass/fail certification.

### 4. 🙋 AI Doubt Assistant
* Instant academic Q&A with clear markdown explanations and step-by-step derivations.
* Filterable doubt repository allowing students to track unresolved vs. answered queries.

### 5. 🏢 School Administration Hub
* Self-service portal for School Admins to register classes, assign subject educators, and enroll students.
* Live overview of active classes, student counts, and institutional performance metrics.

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

    subgraph Backend["Spring Boot 3.2 Backend Service"]
        Sec["Spring Security & JWT Filter"]
        Ctrl["REST API Controllers\n(Auth, Subjects, Exams, AI, Admin)"]
        Svc["Service Layer\n(Business Logic & Validation)"]
        Repo["Spring Data JPA Repositories"]
        
        Sec --> Ctrl --> Svc --> Repo
    end

    subgraph External["External Integrations"]
        Gemini["Google Gemini AI API\n(gemini-2.0-flash)"]
        DB[(MySQL 8.x / H2 Database\n15 Normalized Tables)]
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
    participant AI as Gemini 2.0 Flash
    participant DB as Database (ai_notes)

    Student->>UI: Select Topic & Click "Generate Notes"
    UI->>API: POST /api/ai/generate-notes (topicId, gradeLevel, noteType)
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
        TestUI->>API: POST /api/exams/log-violation (violationType, warningCount)
        API->>DB: INSERT into proctoring_logs
    end

    Student->>TestUI: Submit Exam
    TestUI->>API: POST /api/exams/{id}/submit (answers)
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
| **Backend Framework** | **Spring Boot 3.2.0** (Java 17+) | High-performance enterprise REST API backend |
| **Security & Auth** | **Spring Security** + **JWT (JJWT)** | Stateless authentication with Bearer Token role enforcement |
| **Database & ORM** | **MySQL 8.x / MariaDB / H2** | Spring Data JPA with Hibernate ORM |
| **Artificial Intelligence** | **Google Gemini 2.0 Flash API** | Fast curriculum note synthesis and academic doubt answering |
| **Build Tools** | **Maven** (Backend) & **npm / Vite** (Frontend) | Standardized build and packaging systems |

---

## 🗄️ Database Schema (15 Tables)

The database structure is defined in [`database/schema.sql`](file:///c:/Users/parth/Github/Skillnex/database/schema.sql):

```
├── 1. users               (User profiles, password hashes, RBAC roles)
├── 2. schools             (Registered institutions and associated admin)
├── 3. classes             (Grade levels, cohorts, and academic years)
├── 4. subjects            (Courses mapped to classes and assigned teachers)
├── 5. topics              (Syllabus topics / chapters in ordered sequence)
├── 6. enrollments         (Student-to-Class mappings with uniqueness constraints)
├── 7. ai_notes            (AI-generated study material & markdown notes)
├── 8. quizzes             (Topic-level practice assessments)
├── 9. questions           (Multiple-choice quiz items with answer keys)
├── 10. exams              (Formal scheduled / proctored examinations)
├── 11. exam_attempts      (Student submissions, scored results, and timings)
├── 12. proctoring_logs    (Cheating violation records: tab switch, face detection)
├── 13. doubts             (Student questions, AI step-by-step answers, teacher answers)
├── 14. notifications      (System alerts, exam notices, and reminders)
└── 15. progress_tracking  (Student course completion metrics & analytics)
```

---

## 🔌 API Reference

### 1. Authentication
* `POST /api/auth/signup` — Register a new account (`full_name`, `email`, `password`, `role`, `phone`).
* `POST /api/auth/login` — Authenticate and receive a signed JWT Bearer token.
* `GET /api/auth/me` — Retrieve the currently authenticated user's profile.

### 2. Subjects & Curriculum
* `GET /api/subjects` — List all subjects (supports filtering by `classId` or `search`).
* `GET /api/subjects/{id}` — Get subject details with enrolled topics.
* `POST /api/subjects` — Create a new subject *(Teacher / Admin)*.
* `GET /api/topics/{subjectId}` — List all chapters/topics for a specific subject.

### 3. AI Learning Services
* `POST /api/ai/generate-notes` — Generate curriculum-aligned notes using Gemini AI.
* `GET /api/ai/notes/{topicId}` — Retrieve existing notes generated for a topic.
* `POST /api/ai/chat` — Contextual AI academic assistant chat.

### 4. Assessments & Proctoring
* `GET /api/exams` — List available exams for the user's enrolled subjects.
* `POST /api/exams` — Create a new exam *(Teacher / Admin)*.
* `POST /api/exams/{id}/start` — Begin an exam attempt.
* `POST /api/exams/{id}/submit` — Submit answers for auto-grading and results.
* `POST /api/exams/log-violation` — Record a proctoring violation event.
* `GET /api/exams/results/{attemptId}` — Get attempt score, question review, and timestamps.

### 5. Doubts & Inquiries
* `GET /api/doubts` — List student doubts.
* `POST /api/doubts` — Submit a question for automated AI step-by-step solving.
* `POST /api/doubts/{id}/answer` — Provide a teacher-verified answer *(Teacher)*.

### 6. Institutional Administration
* `GET /api/schools` — List registered institutions.
* `POST /api/schools` — Register a new school *(Platform Admin)*.
* `POST /api/classes` — Create a class cohort *(School Admin)*.
* `POST /api/classes/{id}/enroll` — Enroll a student into a class *(School Admin)*.

---

## 👥 Role-Based Access Control (RBAC)

| Role | Study & AI Notes | Take Exams | Ask Doubts | Create Exams / Subjects | Manage Classes & Students | System Settings |
|---|:---:|:---:|:---:|:---:|:---:|:---:|
| **`student_self`** | ✅ | ✅ | ✅ | ❌ | ❌ | ❌ |
| **`student_school`**| ✅ | ✅ | ✅ | ❌ | ❌ | ❌ |
| **`teacher`** | ✅ | ❌ | ✅ (Answer) | ✅ | ❌ | ❌ |
| **`school_admin`** | ✅ | ❌ | ✅ | ✅ | ✅ | ❌ |
| **`platform_admin`**| ✅ | ✅ | ✅ | ✅ | ✅ | ✅ |

---

## 🚀 Local Development & Setup Guide

### Prerequisites
* **Java Development Kit (JDK):** Version 17 or higher
* **Apache Maven:** 3.8+ (or use the included `mvnw`)
* **Node.js:** v18.0.0 or higher (`npm` v9+)
* **MySQL Database:** (Optional — backend defaults to embedded in-memory H2 in MySQL mode)

---

### Step 1: Clone the Repository
```bash
git clone https://github.com/Parths01/Skillnex.git
cd Skillnex
```

---

### Step 2: Database Initialization (Optional for MySQL)
If using an external MySQL server:
```bash
mysql -u root -p -e "CREATE DATABASE skillnex CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -u root -p skillnex < database/schema.sql
```
*(By default, the backend automatically boots with an in-memory H2 database in MySQL compatibility mode with auto-table generation).*

---

### Step 3: Backend Setup
1. Navigate to the backend directory:
   ```bash
   cd backend
   ```
2. Configure your Google Gemini API Key in `src/main/resources/application.properties` or set the environment variable:
   ```properties
   gemini.api.key=YOUR_GEMINI_API_KEY
   ```
3. Run the Spring Boot application:
   ```bash
   # On Windows PowerShell:
   .\mvnw.cmd spring-boot:run

   # On macOS / Linux:
   ./mvnw spring-boot:run
   ```
   *Backend will start on:* `http://localhost:8085`  
   *H2 Web Console available at:* `http://localhost:8085/h2-console`

---

### Step 4: Frontend Setup
1. Open a new terminal and navigate to the frontend directory:
   ```bash
   cd frontend
   ```
2. Install npm dependencies:
   ```bash
   npm install
   ```
3. Launch the Vite development server:
   ```bash
   npm run dev
   ```
   *Frontend will start on:* `http://localhost:5173`

---

## ⚙️ Configuration & Environment Variables

| Variable | Default Value | Description |
|---|---|---|
| `PORT` | `8085` | Port for the Spring Boot backend service |
| `DATABASE_URL` | `jdbc:h2:mem:skillnex;...` | JDBC database connection string |
| `DB_USERNAME` | `sa` | Database authentication username |
| `DB_PASSWORD` | *(empty)* | Database authentication password |
| `JWT_SECRET` | `skillnex-super-secret-key...` | Cryptographic secret for signing JWT tokens |
| `JWT_EXPIRATION` | `86400000` *(24 hours)* | Token expiration in milliseconds |
| `GEMINI_API_KEY` | *(Configured in properties)* | Google Gemini AI API Key |
| `GEMINI_MODEL` | `gemini-2.0-flash` | Gemini model variant |
| `CORS_ALLOWED_ORIGINS`| `http://localhost:5173,...` | Comma-separated CORS allowed client origins |

---

## 📁 Project Structure

```
Skillnex/
├── backend/                             # Spring Boot 3.2 Java Backend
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
│   │   └── application.properties       # Server, DB, JWT & Gemini settings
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
├── database/
│   └── schema.sql                       # Unified SQL Schema (All 15 Tables & Seed Data)
│
├── start.ps1                            # Single-click PowerShell startup script
└── README.md                            # Complete Project Documentation
```

---

## 📄 License
This project is open-source and available under the [MIT License](LICENSE).
