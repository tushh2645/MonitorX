# 🚀 MonitorX – AI-Powered API Monitoring & Change Impact Analysis Platform

**Monitor. Detect. Predict. Prevent.**

MonitorX is an intelligent API monitoring platform designed to monitor API health, detect performance issues, identify schema changes, analyze breaking changes, and understand their impact on dependent applications using AI-powered insights.

## 🌐 Live Demo
- **Live Application (Full Project)**: https://monitorx-5id.pages.dev/
- **Frontend:** https://monitorx-5id.pages.dev/
- **Backend:** https://monitorx-backend.onrender.com/
- **Backend Status:** https://monitorx-backend.onrender.com/api/status

## 📌 Project Overview

MonitorX helps developers and teams monitor APIs from a centralized dashboard. It continuously checks API availability, tracks response times, identifies failures, monitors schema changes, and evaluates the potential impact on consumer applications.

The platform combines real-time monitoring, security, analytics, and AI-powered explanations to improve API reliability and visibility.

## ✨ Key Features

### 1. Authentication & Security
- User registration and login.
- JWT-based authentication.
- BCrypt password encryption.
- Role-based access control.
- Login and registration rate limiting.
- User data isolation.
- Security headers and CORS configuration.

### 2. API Monitoring
- Register and manage monitored APIs.
- Support for HTTP methods.
- Automatic scheduled monitoring.
- API availability tracking.
- Response time measurement.
- Detection of DOWN, TIMEOUT, and ERROR conditions.

### 3. Intelligent Dashboard
- Overall System Health Score.
- Overall Risk Score.
- API availability statistics.
- Health and risk score breakdown.
- Live system overview.
- Performance metrics.

### 4. Monitoring History & Analytics
- Historical API monitoring records.
- HTTP status code tracking.
- Response time analytics.
- Health and risk score trends.
- Recent API failure tracking.

### 5. Consumer Application Management
- Register consumer applications.
- Maintain owner team and contact information.
- Manage applications that depend on monitored APIs.

### 6. API Dependency Management
- Map APIs to consumer applications.
- Configure dependency criticality.
- Track consumed JSON fields.
- Identify potentially affected applications.

### 7. Schema Change Detection
- Capture API response schemas.
- Compare schema versions.
- Detect added, removed, and modified fields.
- Identify potentially breaking changes.

### 8. AI-Powered Impact Analysis
- Analyze schema changes.
- Identify impacted consumer applications.
- Explain potential breaking changes.
- Generate AI-powered insights using Google Gemini.

### 9. Incident & Alert Management
- Track API failures.
- Manage system alerts.
- Support ACTIVE, ACKNOWLEDGED, and RESOLVED alert statuses.
- Detect recovery events.

### 10. API Tester
- Send GET, POST, PUT, PATCH, and DELETE requests.
- Configure query parameters and headers.
- Send JSON request bodies.
- Inspect response status, headers, body, and response time.
- Maintain request history and replay requests.

## 🛠️ Technology Stack

| Category | Technologies |
|---|---|
| Frontend | React.js, JavaScript, HTML, CSS |
| Frontend Build Tool | Vite |
| Backend | Java 21, Spring Boot |
| Backend Architecture | REST APIs |
| Security | Spring Security, JWT, BCrypt |
| Database | MySQL / TiDB Cloud |
| ORM | Spring Data JPA, Hibernate |
| AI Integration | Google Gemini API |
| API Communication | Axios, RestClient, Java HttpClient |
| Build Tool | Maven |
| Version Control | Git, GitHub |
| Backend Deployment | Render |
| Database Hosting | TiDB Cloud |
| Frontend Deployment | Cloudflare Pages |

## 🏗️ System Architecture

```text
                 USER
                   |
                   v
          React.js Frontend
          Cloudflare Pages
                   |
                   | REST API / HTTPS
                   v
          Spring Boot Backend
                Render
                   |
          +--------+--------+
          |        |        |
          v        v        v
       MySQL     Gemini   External
       TiDB       API      APIs
          |        |        |
          +--------+--------+
                   |
                   v
          Monitoring & Analytics
                   |
                   v
          Health / Risk / Alerts
```

## 📂 Project Structure

```text
MonitorX/
│
├── backend/
│   └── monitorx-backend/
│       └── monitorx-backend/
│           ├── src/
│           ├── pom.xml
│           └── Dockerfile
│
├── frontend/
│   ├── src/
│   ├── public/
│   ├── package.json
│   └── vite.config.js
│
├── .gitignore
└── README.md
```

## ⚙️ Local Installation & Setup

### Prerequisites

Install the following:

- Java JDK 21
- Maven
- Node.js and npm
- MySQL Server
- Git

### 1. Clone Repository

```bash
git clone https://github.com/tushh2645/MonitorX.git
```

```bash
cd MonitorX
```

### 2. Configure Database

Create a MySQL database:

```sql
CREATE DATABASE monitorx_db;
```

Configure the database credentials in the backend application properties.

### 3. Configure Backend

Navigate to:

```bash
cd backend/monitorx-backend/monitorx-backend
```

Configure the required environment variables:

```text
MONITORX_DB_URL
MONITORX_DB_USERNAME
MONITORX_DB_PASSWORD
MONITORX_JWT_SECRET
GEMINI_API_KEY
MONITORX_CORS_ORIGIN
MONITORX_EMAIL_USERNAME
MONITORX_EMAIL_PASSWORD
MONITORX_ALERT_EMAIL
```

Use your own credentials and API keys. Never commit secret values to GitHub.

Run the backend:

```bash
mvn spring-boot:run
```

Backend runs locally at:

```text
http://localhost:8080
```

### 4. Configure Frontend

Open a new terminal:

```bash
cd MonitorX/frontend
```

Install dependencies:

```bash
npm install
```

Configure the development API URL in `.env.development`:

```env
VITE_API_BASE_URL=http://localhost:8080/api
```

Start the frontend:

```bash
npm run dev
```

Frontend runs locally at:

```text
http://localhost:5173
```

## 🔐 Security Highlights

- Stateless JWT authentication.
- Password hashing using BCrypt.
- JWT issuer and expiration validation.
- Authentication rate limiting.
- CORS configuration.
- Protected API endpoints.
- User-specific data access.
- Validation and exception handling.

## 🧪 Testing

The project includes testing and verification of:

- Authentication and authorization.
- API registration and monitoring.
- Dashboard and analytics.
- Monitoring history.
- Consumer applications and dependencies.
- Schema change analysis.
- API Tester requests.
- Multi-user data isolation.
- Security and error handling.

## ☁️ Deployment

MonitorX uses the following deployment architecture:

| Component | Hosting Platform |
|---|---|
| Frontend | Cloudflare Pages |
| Backend | Render |
| Database | TiDB Cloud |

**Live Application:** https://monitorx-5id.pages.dev/

**Note:** The backend is hosted on Render Free, which may sleep after inactivity. Initial requests can take additional time while the service starts.

## 🎯 Project Objective

The main objective of MonitorX is to provide developers with a centralized platform for API monitoring, performance analysis, schema change detection, and consumer impact assessment.

It aims to help development teams detect API issues early, understand potential risks, and maintain reliable API integrations.

👨‍💻 Project Contributors

1. Tushar Kumbhar

GitHub: @tushh2645

2. Mahesh Mohite

GitHub: @maheshmohite96

3. Yash Nangare

GitHub: @Yash341637

---

⭐ If you find this project interesting, consider giving it a star!
