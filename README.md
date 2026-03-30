# 🎓 Skillnex — AI-Powered Learning Platform

**Skillnex** is an AI-powered learning management system with online exams, AI study tools, and school management. Built with Spring Boot, React, and Google Gemini AI.

[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.2-6DB33F?style=flat&logo=springboot)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-19-61DAFB?style=flat&logo=react)](https://react.dev)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-managed-4479A1?style=flat&logo=postgresql)](https://www.postgresql.org)
[![Render](https://img.shields.io/badge/Deploy-Render-46E3B7?style=flat&logo=render)](https://render.com)
[![Docker](https://img.shields.io/badge/Docker-Ready-2496ED?style=flat&logo=docker)](https://docker.com)

## 🚀 Quick Start

### Deploy to Render (Production)

1. Push code to GitHub: `git push origin main`
2. Go to [Render.com](https://render.com) → "New" → "Blueprint"
3. Connect the repository (Parths01/Skillnex)
4. Set environment variables:
   - `DB_PASSWORD` (generate: `openssl rand -base64 24`)
   - `JWT_SECRET` (generate: `openssl rand -base64 32`)
   - `GEMINI_API_KEY` (from [Google AI Studio](https://aistudio.google.com))
5. Click "Create Blueprint" → Done! ✅

### Local Development

**Prerequisites:** Node.js 20+, Java 17+, MySQL 8.0

```bash
# Install dependencies
npm install --prefix frontend
cd backend && mvn clean install

# Create database
mysql -u root -p < database/schema.sql

# Set environment (.env.local or export)
export JWT_SECRET=dev-secret
export GEMINI_API_KEY=your-key
export CORS_ALLOWED_ORIGINS=http://localhost:5173

# Run services
java -jar backend/target/learnova-backend-1.0.0.jar &
npm run dev --prefix frontend
```

## Features

- 📚 **Learning Management** — Topics, content, progress tracking
- 🤖 **AI-Powered Tools** — Generate notes, solve doubts, create quizzes
- 🖊️ **Online Exams** — Timed tests with AI proctoring  
- 🏫 **School Management** — Multi-school, multi-class, role-based access
- 📊 **Analytics** — Student progress and performance tracking

## Tech Stack

| Component | Technology |
|-----------|-----------|
| **Frontend** | React 19 + Vite + Nginx |
| **Backend** | Spring Boot 3.2 + Java 17 |
| **Database** | PostgreSQL 15+ (Render managed) |
| **Auth** | JWT (JJWT 0.11.5) |
| **AI** | Google Gemini 2.0 Flash API |
| **Deploy** | Docker + Render |

## Project Structure

```
.
├── backend/              # Spring Boot API
│   ├── src/main/java/
│   ├── pom.xml
│   └── Dockerfile
├── frontend/            # React SPA
│   ├── src/
│   ├── package.json
│   └── Dockerfile
├── database/
│   ├── schema.sql       # MySQL (local dev)
│   └── schema-postgres.sql  # PostgreSQL (Render)
├── render.yaml          # Render deployment config
└── .env.example         # Environment variables template
```

## Configuration

All sensitive data uses environment variables. See `.env.example` for required variables.

**Production (Render):** Environment variables set in Render Dashboard
**Local Dev:** Create `.env.local` or use shell exports

## Environment Variables

```bash
# Database (auto-set by Render)
DATABASE_URL                # PostgreSQL connection string
DB_PASSWORD                 # Database password

# Authentication
JWT_SECRET                  # JWT signing secret (min 32 chars)
JWT_EXPIRATION             # Token expiration (default: 86400000 ms)

# AI API
GEMINI_API_KEY             # Google Gemini API key
GEMINI_MODEL               # Model name (default: gemini-2.0-flash)

# CORS
CORS_ALLOWED_ORIGINS       # Comma-separated allowed domains

# Server
PORT                       # Server port (default: 8080)
SPRING_PROFILES_ACTIVE     # Profile: dev or prod
```

## Database

**Local Development:** MySQL 8.0 via `docker-compose.yml`
**Production (Render):** PostgreSQL managed by Render

Initialize database:
```bash
# Local (MySQL)
mysql -u root -p skillnex < database/schema.sql

# Production (PostgreSQL, auto-initialized by Render)
# Or manually: psql $DATABASE_URL < database/schema-postgres.sql
```

## API Endpoints

Backend runs on `PORT` (8080 default)

- `POST /api/auth/login` — User authentication
- `POST /api/auth/signup` — User registration
- `GET /api/subjects` — List subjects
- `POST /api/ai/generate-notes` — Generate AI notes
- `GET /api/actuator/health` — Health check

## Docker

**Local Development:**
```bash
docker compose up --build
# Frontend: http://localhost:5173
# Backend: http://localhost:8080
```

**Production:** Handled by Render (see render.yaml)

## Deployment

### render.yaml

Blueprint configuration for Render deployment:
- `skillnex-db` — PostgreSQL database
- `skillnex-backend` — Spring Boot API service
- `skillnex-frontend` — React SPA with Nginx

Services auto-initialize with environment variables from Dashboard.

## Security

- ✅ JWT-based authentication (no hardcoded credentials)
- ✅ All secrets via environment variables
- ✅ HTTPS/SSL auto-provisioned by Render
- ✅ CORS protection
- ✅ SQL injection prevention via JPA
- ✅ Rate limiting on critical endpoints

## Support & Issues

- **Render Docs:** https://render.com/docs
- **Spring Boot:** https://spring.io/projects/spring-boot
- **React:** https://react.dev
- **Issues:** https://github.com/Parths01/Skillnex/issues
| GitHub Actions | CI/CD pipeline |
| AWS EC2 | Application server |
| AWS RDS MySQL | Managed database |
| AWS S3 | Backup storage |
| AWS CloudFront | CDN |
| AWS CloudWatch | Metrics, alarms |
| Prometheus + Grafana | Self-hosted monitoring |

---

## 3. System Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                        USER BROWSER                             │
└──────────────────────────┬──────────────────────────────────────┘
                           │ HTTPS
                           ▼
┌──────────────────────────────────────────────────────────────────┐
│               AWS CloudFront (CDN)                               │
│   Caches: /assets/* (JS/CSS/fonts) — 1 year TTL                 │
└──────────────────────────┬───────────────────────────────────────┘
                           │
                           ▼
┌──────────────────────────────────────────────────────────────────┐
│           nginx Reverse Proxy (EC2 port 80/443)                  │
│   • HTTP → HTTPS redirect                                        │
│   • /api/*  → Spring Boot :8080  (30 req/min rate limit)         │
│   • /*      → React SPA :80      (100 req/min)                   │
│   • /api/auth/* → 10 req/min (brute-force protection)            │
│   • Security headers: HSTS, CSP, X-Frame-Options, etc.           │
└────────────┬────────────────────────────────┬────────────────────┘
             │                                │
             ▼                                ▼
┌────────────────────────┐       ┌─────────────────────────┐
│  Spring Boot :8080     │       │  React/Vite (nginx) :80  │
│  • JWT Auth            │       │  • SPA (React Router)    │
│  • REST APIs           │       │  • Axios → /api/*        │
│  • Gemini AI           │       │  • localStorage JWT       │
│  • Rate Limiter Filter │       └─────────────────────────┘
│  • Actuator :8081      │
└────────────┬───────────┘
             │
             ▼
┌────────────────────────┐       ┌──────────────────────────┐
│  MySQL 8.0 (RDS)       │       │  Google Gemini API        │
│  15 tables             │       │  (gemini-2.0-flash)       │
│  IDs: 1001, 2001...    │       │  AI notes, doubts, quiz  │
└────────────────────────┘       └──────────────────────────┘
             │
             ▼
┌────────────────────────┐       ┌──────────────────────────┐
│  Prometheus :9090       │       │  S3 Bucket               │
│  Grafana :3000          │       │  MySQL backups (daily)   │
│  AlertManager :9093     │       │  AES-256 encrypted       │
│  Node Exporter :9100    │       │  30-day retention        │
└────────────────────────┘       └──────────────────────────┘
```

---

## 4. Project Structure

```
Skillnex/
├── 📁 backend/                        # Spring Boot REST API
│   ├── Dockerfile                     # Multi-stage build (Maven → JRE 21)
│   ├── pom.xml                        # Maven dependencies
│   └── src/main/java/com/learnova/
│       ├── LearnovaApplication.java   # App entry point
│       ├── config/
│       │   ├── CorsConfig.java        # CORS (allowed origins)
│       │   ├── GeminiApiConfig.java   # Gemini REST client config
│       │   ├── JwtFilter.java         # JWT validation filter
│       │   ├── JwtUtil.java           # JWT generation & parsing
│       │   ├── RateLimitFilter.java   # Per-IP rate limiting
│       │   └── SecurityConfig.java    # Spring Security rules
│       ├── controller/
│       │   ├── AIAssistantController.java
│       │   ├── AINotesController.java
│       │   ├── AuthController.java    # POST /api/auth/register, /login
│       │   ├── DoubtController.java
│       │   ├── ExamController.java
│       │   ├── NotificationController.java
│       │   ├── ProctoringController.java
│       │   ├── ProgressController.java
│       │   ├── QuizController.java
│       │   ├── SchoolController.java
│       │   └── SubjectController.java
│       ├── model/
│       │   ├── User.java              # ID starts at 1001
│       │   ├── School.java            # ID starts at 2001
│       │   ├── Subject.java           # ID starts at 4001
│       │   ├── Topic.java             # ID starts at 5001
│       │   ├── Doubt.java             # ID starts at 13001
│       │   ├── Quiz.java              # ID starts at 8001
│       │   ├── Exam.java              # ID starts at 10001
│       │   ├── ExamAttempt.java       # ID starts at 11001
│       │   └── ProctoringLog.java     # ID starts at 12001
│       ├── repository/                # JpaRepository interfaces (all use Long)
│       ├── service/
│       │   ├── GeminiService.java     # Google Gemini AI client
│       │   ├── AINotesService.java
│       │   ├── AIAssistantService.java
│       │   ├── DoubtService.java
│       │   ├── ExamService.java
│       │   ├── SchoolService.java
│       │   ├── SubjectService.java
│       │   ├── QuizService.java
│       │   ├── ProctoringService.java
│       │   ├── ProgressService.java
│       │   └── NotificationService.java
│       └── src/main/resources/
│           ├── application.properties      # Dev config
│           ├── application-prod.properties # Prod config (env vars)
│           └── logback-spring.xml          # JSON logs in prod
│
├── 📁 frontend/                       # React + Vite SPA
│   ├── Dockerfile                     # Multi-stage (Node 20 → nginx)
│   ├── nginx.spa.conf                 # SPA routing config (inside container)
│   ├── package.json
│   ├── .env                           # VITE_API_BASE_URL
│   └── src/
│       ├── context/AuthContext.jsx    # JWT auth (localStorage)
│       ├── services/
│       │   └── apiService.js          # Axios client + JWT interceptor
│       └── pages/ …
│
├── 📁 database/
│   └── schema.sql                     # 15 CREATE TABLE statements
│                                      # with per-table AUTO_INCREMENT starts
│
├── 📁 nginx/
│   ├── nginx.conf                     # Reverse proxy, rate limit, security headers
│   └── ssl.conf                       # TLS 1.2+1.3, Let's Encrypt, OCSP
│
├── 📁 terraform/
│   ├── main.tf                        # VPC, EC2, RDS, S3, CloudFront, IAM, CloudWatch
│   ├── variables.tf
│   ├── outputs.tf
│   └── userdata.sh                    # EC2 bootstrap script
│
├── 📁 monitoring/
│   ├── docker-compose.monitoring.yml  # Prometheus+Grafana+AlertManager+Exporters
│   ├── prometheus.yml                 # Scrape config
│   └── alertmanager.yml               # Email alert routing
│
├── 📁 scripts/
│   ├── backup.sh                      # MySQL → gzip → S3 (cron-ready)
│   ├── restore.sh                     # S3 → MySQL restore
│   └── healthcheck.sh                 # API health probe
│
├── 📁 .github/workflows/
│   └── ci-cd.yml                      # GitHub Actions pipeline
│
├── docker-compose.yml                 # Local development
├── docker-compose.prod.yml            # Production
├── .env.example                       # All required env vars template
├── .gitignore
└── README.md                          # This file
```

---

## 5. Features

### ✅ Authentication (No Supabase — Pure JWT)
- Register with email + password (BCrypt hashed)
- Login returns JWT (24-hour expiry, signed HS256)
- Token stored in `localStorage`, sent as `Authorization: Bearer <token>`
- Role embedded in JWT claims — no extra DB query per request
- Auto-redirect to `/login` on 401

### ✅ Gemini AI Features
- **AI Notes** — generate notes from topic name + grade level
- **Simplify/Expand/Summarize** — transform existing notes
- **Practice Questions** — generate MCQ questions from content
- **AI Study Assistant** — context-aware chat for students
- **Doubt Solver** — submit a question, get an immediate AI answer (saved to DB)

### ✅ Exam Engine
- Create exams linked to subjects, set duration and marks
- Schedule exams (`status: draft → scheduled → active → completed`)
- Students take timed exams, answers stored in `exam_attempts`

### ✅ AI Proctoring
- Logs violations: `face_not_found`, `multiple_faces`, `tab_switch`, `fullscreen_exit`
- Warning counter per session
- Auto-terminate exam on too many violations

### ✅ School & Class Management
- Multi-school support, each with its own admin
- Schools → Classes → Subjects → Topics hierarchy
- Teacher assigns subjects and creates content

---

## 6. Database Schema

All tables use **`BIGINT AUTO_INCREMENT`** primary keys with per-table starting values. No UUIDs.

| # | Table | AUTO_INCREMENT starts at | Description |
|---|---|---|---|
| 1 | `users` | **1001** | All user types (all roles) |
| 2 | `schools` | **2001** | School entities |
| 3 | `classes` | **3001** | Academic classes |
| 4 | `subjects` | **4001** | Subject linked to class |
| 5 | `topics` | **5001** | Topic within subject |
| 6 | `enrollments` | **6001** | Student ↔ Class link |
| 7 | `ai_notes` | **7001** | AI-generated notes |
| 8 | `quizzes` | **8001** | Quiz linked to topic |
| 9 | `questions` | **9001** | MCQ questions in quiz |
| 10 | `exams` | **10001** | Full exams |
| 11 | `exam_attempts` | **11001** | Student exam sessions |
| 12 | `proctoring_logs` | **12001** | Proctoring violations |
| 13 | `doubts` | **13001** | Student doubts + AI answers |
| 14 | `notifications` | **14001** | User notifications |
| 15 | `progress_tracking` | **15001** | Per-student per-subject progress |

**Create all tables:**
```bash
mysql -u root -p skillnex < database/schema.sql
```

---

## 7. API Reference

All APIs are at base URL: `http://localhost:8080` (dev) or `https://skillnex.com` (prod)

### Authentication (Public — No Token Required)

| Method | Endpoint | Body | Response |
|---|---|---|---|
| `POST` | `/api/auth/register` | `{email, password, fullName, role}` | `{token, userId, email, role}` |
| `POST` | `/api/auth/login` | `{email, password}` | `{token, userId, email, role}` |

### AI (Public)

| Method | Endpoint | Body |
|---|---|---|
| `POST` | `/api/ai/notes/generate` | `{topicName, gradeLevel, subject}` |
| `POST` | `/api/ai/notes/simplify` | `{content}` |
| `POST` | `/api/ai/notes/expand` | `{content}` |
| `POST` | `/api/ai/notes/summarize` | `{content}` |
| `POST` | `/api/ai/assistant/chat` | `{message, conversationHistory[]}` |
| `POST` | `/api/doubts` | `{studentId, question, subjectName}` |

### Protected (Requires JWT Header)

```
Authorization: Bearer <your-jwt-token>
```

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/subjects` | List all subjects |
| `POST` | `/api/subjects` | Create subject |
| `GET` | `/api/subjects/{id}/topics` | List topics |
| `POST` | `/api/exams` | Create exam |
| `PUT` | `/api/exams/{id}/schedule` | Schedule exam |
| `GET` | `/api/exams/subject/{id}` | Exams by subject |
| `GET` | `/api/schools` | List schools |
| `GET` | `/api/progress/{studentId}` | Student progress |
| `GET` | `/api/notifications/{userId}` | User notifications |
| `POST` | `/api/proctor/log` | Log proctoring violation |
| `POST` | `/api/proctor/terminate` | Terminate exam attempt |

### Health / Ops (Internal — Port 8081)
```
GET http://localhost:8081/actuator/health       → {"status":"UP"}
GET http://localhost:8081/actuator/prometheus   → Prometheus metrics
GET http://localhost:8081/actuator/info         → App info
```

---

## 8. Local Development Setup

### Prerequisites

| Tool | Version | Install |
|---|---|---|
| Java JDK | 21 | [adoptium.net](https://adoptium.net) |
| Maven | 3.9+ | `sudo apt install maven` |
| Node.js | 20 | [nodejs.org](https://nodejs.org) |
| MySQL | 8.0 | `sudo apt install mysql-server` |
| Git | Any | `sudo apt install git` |

### Step 1 — Clone the Repository
```bash
git clone https://github.com/YOUR_ORG/skillnex.git
cd skillnex
```

### Step 2 — Setup MySQL Database
```bash
# Start MySQL
sudo systemctl start mysql

# Login and create the database
mysql -u root -p
```
```sql
CREATE DATABASE skillnex CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE skillnex;
```
```bash
# Import all 15 tables with correct AUTO_INCREMENT starting values
mysql -u root -p skillnex < database/schema.sql
```

### Step 3 — Configure Backend
```bash
# Edit the config file
nano backend/src/main/resources/application.properties
```

Update these lines:
```properties
spring.datasource.password=YOUR_MYSQL_ROOT_PASSWORD
gemini.api.key=YOUR_GEMINI_API_KEY
jwt.secret=any-long-random-string-minimum-32-chars
```

Get a Gemini API key free at: https://aistudio.google.com/app/apikey

### Step 4 — Start the Backend
```bash
cd backend
mvn spring-boot:run
```
✅ Look for: `Started LearnovaApplication in X.XXX seconds`

### Step 5 — Configure Frontend
```bash
cd frontend
nano .env
```
```env
VITE_API_BASE_URL=http://localhost:8080
```

### Step 6 — Start the Frontend
```bash
npm install
npm run dev
```
✅ Open: http://localhost:5173

### Step 7 — Test Registration
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"you@test.com","password":"Test1234","fullName":"Your Name","role":"student_self"}'
```

Expected response:
```json
{
  "token": "eyJhbGci...",
  "userId": 1002,
  "email": "you@test.com",
  "role": "student_self"
}
```

---

## 9. Docker Setup (Recommended)

### Prerequisites
- Docker Engine 24+
- Docker Compose plugin

### One-Command Start (Dev)
```bash
cp .env.example .env
# Edit .env with your Gemini API key
nano .env

docker compose up --build
```

| Service | URL |
|---|---|
| Frontend (React) | http://localhost |
| Backend API | http://localhost/api |
| MySQL | localhost:3306 |

> MySQL schema is **auto-imported** from `database/schema.sql` on first run via `docker-entrypoint-initdb.d`.

### Useful Docker Commands
```bash
# View logs
docker compose logs -f backend
docker compose logs -f frontend

# Rebuild a single service
docker compose up --build backend

# Stop all
docker compose down

# Stop + delete database volume (full reset)
docker compose down -v
```

---

## 10. Production Deployment (AWS)

### What Gets Provisioned (via Terraform)

| AWS Service | Config | Cost Estimate |
|---|---|---|
| EC2 `t3.small` | 2 vCPU, 2GB RAM, 30GB gp3 EBS | ~$15/month |
| RDS MySQL `db.t3.micro` | 20GB gp3, auto-scaling to 100GB | ~$15/month |
| S3 Bucket | Backups, AES-256 encrypted, 30-day lifecycle | ~$0.50/month |
| CloudFront CDN | Global edge caching for static assets | ~$1/month |
| CloudWatch | CPU + RDS alarms → SNS email | Free tier |
| Elastic IP | Static IP for EC2 | ~$3/month if unattached |

> **Estimated total: ~$30–40/month** for small production load

### Step-by-Step Production Deployment

#### Prerequisites
- AWS account with programmatic access (create an IAM user)
- Terraform CLI: https://developer.hashicorp.com/terraform/install
- Domain name pointing to AWS nameservers (Route53)
- ACM certificate for your domain (must be in `us-east-1` for CloudFront)

#### Step 1 — Configure AWS CLI
```bash
aws configure
# AWS Access Key ID: AKIA...
# AWS Secret Access Key: ...
# Default region name: ap-south-1
# Default output format: json
```

#### Step 2 — Provision Infrastructure
```bash
cd terraform

# Initialize Terraform
terraform init

# Preview what will be created
terraform plan \
  -var="db_password=YourStrongDBPassword123!" \
  -var="ec2_public_key=$(cat ~/.ssh/id_rsa.pub)" \
  -var="acm_certificate_arn=arn:aws:acm:us-east-1:..." \
  -var="alert_email=admin@skillnex.com" \
  -var="domain_name=skillnex.com"

# Apply (takes ~10 minutes)
terraform apply
```

After apply, note the outputs:
```
ec2_public_ip    = "x.x.x.x"
cloudfront_domain = "abc123.cloudfront.net"
rds_endpoint     = "skillnex-mysql.xxx.ap-south-1.rds.amazonaws.com"
s3_backup_bucket = "skillnex-backups-production"
```

#### Step 3 — Point DNS to CloudFront
In your domain registrar (or Route53), add:
```
CNAME  skillnex.com     → abc123.cloudfront.net
CNAME  www.skillnex.com → abc123.cloudfront.net
```

#### Step 4 — SSH into EC2 and Set Up SSL
```bash
ssh -i ~/.ssh/id_rsa ubuntu@x.x.x.x

# Install Certbot
sudo snap install certbot --classic

# Get Let's Encrypt certificate
sudo certbot certonly --standalone \
  -d skillnex.com \
  -d www.skillnex.com \
  --email admin@skillnex.com \
  --agree-tos

# Generate DH parameters
sudo openssl dhparam -out /etc/ssl/dhparam.pem 2048
```

#### Step 5 — Configure Environment on EC2
```bash
cd /opt/skillnex
sudo nano .env.prod
```
Fill in all values from `.env.example`:
```env
MYSQL_ROOT_PASSWORD=YourStrongDBPassword123!
JWT_SECRET=<64-char random string from: openssl rand -base64 64>
GEMINI_API_KEY=AIzaSy...
CORS_ALLOWED_ORIGINS=https://skillnex.com,https://www.skillnex.com
DOCKER_REGISTRY=ghcr.io/YOUR_GITHUB_USERNAME
IMAGE_TAG=latest
```

#### Step 6 — Import Database Schema into RDS
```bash
# On EC2, connected to RDS
mysql -h YOUR_RDS_ENDPOINT -u skillnex_admin -p skillnex < database/schema.sql
```

#### Step 7 — Start Production Services
```bash
# Pull images from GHCR (after first CI/CD run)
docker compose -f docker-compose.prod.yml pull
docker compose -f docker-compose.prod.yml up -d

# Verify all running
docker compose -f docker-compose.prod.yml ps
```

#### Step 8 — Schedule Daily Backups
```bash
# Add to crontab
crontab -e
```
```cron
# Daily backup at 2:00 AM IST
0 20 * * * DB_PASS=YourPassword S3_BUCKET=skillnex-backups-production /opt/skillnex/scripts/backup.sh >> /var/log/skillnex/backup.log 2>&1
```

---

## 11. CI/CD Pipeline

Every push to `main` branch triggers a 4-stage GitHub Actions pipeline:

```
┌──────────────┐    ┌──────────────┐    ┌──────────────────────┐    ┌──────────────────┐
│  1. Backend  │    │ 2. Frontend  │    │ 3. Docker Build+Push │    │ 4. Deploy to EC2 │
│  mvn test    ├───►│  npm run     ├───►│  Build backend image │───►│ SSH + rolling     │
│  (-parallel-)│    │  build       │    │  Build frontend img  │    │ restart + health  │
└──────────────┘    └──────────────┘    │  Push to GHCR        │    │ check + rollback  │
                                        └──────────────────────┘    └──────────────────┘
```

### Required GitHub Secrets (Settings → Secrets → Actions)

| Secret | Value |
|---|---|
| `EC2_HOST` | Your EC2 Elastic IP address |
| `EC2_USER` | `ubuntu` |
| `EC2_SSH_KEY` | Contents of your private SSH key (`~/.ssh/id_rsa`) |
| `GEMINI_API_KEY` | Your Google Gemini API key |
| `JWT_SECRET` | 64-char random string |
| `MYSQL_ROOT_PASSWORD` | Your MySQL password |
| `CORS_ALLOWED_ORIGINS` | `https://skillnex.com` |

### Deployment Strategy
- **Rolling restart** — backend updates first, waits 15s, then frontend
- **Health check** — hits `/actuator/health` after deploy
- **Auto-rollback** — if health check fails, reverts to `latest` image

---

## 12. Security

### Authentication
- Passwords hashed with **BCrypt** (cost factor 10)
- JWT signed with **HMAC-SHA256**, 24h expiry
- Token includes: `email`, `role`, `userId` — no DB lookup needed per request

### API Security
- **Rate limiting** — 60 req/min per IP (backend filter), stricter via nginx (30rpm API, 10rpm auth)
- **CORS** — configured via `cors.allowed.origins` property, strict allowlist
- **CSRF** disabled — stateless JWT, no session cookies

### Infrastructure Security
- MySQL on **private subnet** (not publicly accessible), only backend EC2 can reach it
- **Actuator** runs on port 8081, blocked at nginx from public access
- **TLS 1.2+1.3** only — TLS 1.0 and 1.1 disabled
- **nginx security headers** on every response:
  - `Strict-Transport-Security: max-age=31536000; includeSubDomains; preload`
  - `Content-Security-Policy: default-src 'self'...`
  - `X-Frame-Options: SAMEORIGIN`
  - `X-Content-Type-Options: nosniff`
  - `Referrer-Policy: strict-origin-when-cross-origin`
- S3 backups **AES-256 encrypted**, no public access
- RDS storage **encrypted at rest**
- EC2 IAM role scoped to S3 backup bucket only

---

## 13. Monitoring & Logging

### Start Monitoring Stack
```bash
cd monitoring
docker compose -f docker-compose.monitoring.yml up -d
```

| Dashboard | URL | Login |
|---|---|---|
| Grafana | http://localhost:3000 | admin / `GRAFANA_PASSWORD` |
| Prometheus | http://localhost:9090 | — |
| AlertManager | http://localhost:9093 | — |

### What's Monitored
- **Spring Boot JVM** — heap usage, GC pauses, thread count, HTTP response times
- **API metrics** — request rate, error rate, latency per endpoint
- **MySQL** — connection pool usage (HikariCP metrics via Actuator)
- **Server** — CPU, memory, disk, network (Node Exporter)
- **Docker containers** — per-container CPU/memory (cAdvisor)

### Alerts (CloudWatch + AlertManager)
| Alert | Threshold |
|---|---|
| EC2 CPU High | > 80% for 4 minutes → SNS email |
| RDS Connections High | > 80 connections → SNS email |
| JVM Heap High | > 85% heap → Grafana alert |
| API Error Rate High | > 5% 5xx errors → Grafana alert |

### Logging
- **Development** — Colorful console output with class name and level
- **Production** — JSON structured logs via Logstash Encoder:
  ```json
  {"@timestamp":"2026-03-22T18:00:00.000Z","level":"INFO","app":"skillnex","env":"production","message":"User registered: parth@skillnex.com"}
  ```
- Log files: `/var/log/skillnex/app.log`
- Rolling: daily, max 100MB per file, 30 days retention, 3GB max total

---

## 14. Backup & Recovery

### Automated Backup
```bash
# Manual run
export DB_PASS="YourPassword"
export S3_BUCKET="skillnex-backups-production"
./scripts/backup.sh
```

What it does:
1. `mysqldump --single-transaction` (no table locks during backup)
2. Gzip compress (level 9)
3. Upload to S3 with AES-256 server-side encryption
4. Auto-delete S3 objects older than 30 days

### Restore a Backup
```bash
# List available backups
./scripts/restore.sh

# Restore a specific backup
./scripts/restore.sh backups/skillnex/20260322_020000/skillnex_20260322_020000.sql.gz
```

> ⚠️ **WARNING:** Restore drops and recreates the database. Always take a fresh backup before restoring.

### RDS Automated Backups
RDS is configured with `backup_retention_period = 7` days. To restore from RDS snapshot:
```bash
# Via AWS Console → RDS → your DB → Maintenance & backups → Restore to point in time
# OR via AWS CLI:
aws rds restore-db-instance-to-point-in-time \
  --source-db-instance-identifier skillnex-mysql \
  --target-db-instance-identifier skillnex-mysql-restored \
  --restore-time "2026-03-20T02:00:00Z"
```

---

## 15. Environment Variables Reference

Copy `.env.example` to `.env` and fill all values.

| Variable | Required | Example | Description |
|---|---|---|---|
| `MYSQL_ROOT_PASSWORD` | ✅ | `StrongPass123!` | MySQL root password |
| `JWT_SECRET` | ✅ | `<64 chars>` | JWT signing key — run `openssl rand -base64 64` |
| `GEMINI_API_KEY` | ✅ | `AIzaSy...` | Google AI Studio API key |
| `CORS_ALLOWED_ORIGINS` | ✅ | `https://skillnex.com` | Comma-separated allowed origins |
| `DOCKER_REGISTRY` | Prod | `ghcr.io/your-org` | Container registry path |
| `IMAGE_TAG` | Prod | `latest` or git SHA | Docker image tag to deploy |
| `GRAFANA_PASSWORD` | Monitoring | `changeme!` | Grafana admin password |
| `AWS_ACCESS_KEY_ID` | AWS | `AKIA...` | AWS IAM user key |
| `AWS_SECRET_ACCESS_KEY` | AWS | `...` | AWS IAM user secret |
| `AWS_DEFAULT_REGION` | AWS | `ap-south-1` | AWS region |
| `S3_BUCKET` | Backup | `skillnex-backups-production` | S3 bucket for backups |

---

## 16. Troubleshooting

### Backend won't start — Port 8080 in use
```bash
fuser -k 8080/tcp   # Kill whatever is using port 8080
```

### `Column 'created_at' cannot be null`
This means a model field has a default value but the `@Builder` annotation ignores it. Ensure the field has `@Builder.Default`:
```java
@Builder.Default
@Column(name = "created_at")
private LocalDateTime createdAt = LocalDateTime.now();
```

### `Cannot find symbol: ClaudeApiConfig`
The old Claude service files were removed. Delete any remaining Claude references:
```bash
rm backend/src/main/java/com/learnova/service/ClaudeService.java
rm backend/src/main/java/com/learnova/config/ClaudeApiConfig.java
mvn clean package
```

### Gemini API returns 429
Your free tier daily quota is exhausted. It resets at midnight UTC (5:30 AM IST). To check: https://ai.dev/rate-limit

### MySQL access denied
Test connectivity:
```bash
mysql -u root -pYourPassword skillnex -e "SHOW TABLES;"
```

### Docker Compose — MySQL not ready before backend starts
The `depends_on` with `condition: service_healthy` handles this. If it still fails, increase the `start_period` in the backend healthcheck.

### Check all services are up
```bash
./scripts/healthcheck.sh
```

---

## License

MIT License — use freely, attribute appreciated.

---

<div align="center">
  Built with ❤️ by <strong>Parth Suryawanshi</strong>
  <br/>
  <sub>Skillnex — Powering the next generation of learners</sub>
</div>
