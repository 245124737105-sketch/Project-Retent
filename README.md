# ProjectRetent: Project-Based Skill Retention, Diagnosis & Recovery System

A full-stack platform designed to help students, graduates, and developers combat technical knowledge decay after prolonged periods without practice. By anchoring learning to past academic projects (capstones, semester projects, hackathon prototypes), the system diagnoses foundational and implementation rustiness, recommends personalized micro-recovery drills, and tracks placement readiness.

---

## 🏗️ Architecture & Layer Overview

The system directly implements the 5-tier architecture:

```
┌────────────────────────────────────────────────────────────────────────┐
│ 1. STUDENT / USER LAYER (Angular Client)                               │
│    • Angular Web Dashboard (Readiness score, average retention gauge)  │
│    • Project Upload Zone (ZIP extraction, metadata, completion date)   │
│    • Assessment Interface (Dynamic MCQs & code debugging questions)    │
│    • Skill Retention Matrix & Recovery Playground                      │
│    • Reassessment Feedback Loop                                        │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │ HTTP / REST
┌───────────────────────────────────▼────────────────────────────────────┐
│ 2. BACKEND / API LAYER (Spring Boot 4.x / Java 25)                     │
│    • ProjectController: Multi-part archive ingestion & status          │
│    • AssessmentController: Diagnostic tests & automated scoring        │
│    • RecoveryController: Targeted recovery plan generation             │
│    • DashboardController: Skill retention & readiness analytics        │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
┌───────────────────────────────────▼────────────────────────────────────┐
│ 3. PROCESSING / ANALYSIS LAYER                                         │
│    • Secure ZIP validation (Zip Slip prevention, secrets check)        │
│    • Manifest Parsers (pom.xml, package.json, requirements.txt)        │
│    • Static AST & Code Analysis (Controllers, Repositories, Security)  │
│    • Project Module Decomposition & Code Evidence Mapping              │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
┌───────────────────────────────────▼────────────────────────────────────┐
│ 4. INTELLIGENCE LAYER                                                  │
│    • Ebbinghaus Retention Decay Model: R(t) = exp(-t / S)              │
│    • Skill Mapping Engine: Links modules to concrete technical skills  │
│    • Rules-Based Skill-Gap & Prioritization Engine (HIGH / MED / LOW)  │
│    • Project-Specific Recovery Micro-Drill Generator                   │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
┌───────────────────────────────────▼────────────────────────────────────┐
│ 5. DATA LAYER                                                          │
│    • Users, Projects, Modules, Skills, Skill Gaps                      │
│    • Assessments, Assessment Questions, Recovery Plans, Exercises      │
│    • Default: In-Memory / Local H2 Database (with zero configuration)  │
│    • Production: Pre-configured MySQL 9.x Connector & Dialect          │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 🚀 Quick Start (Running the Prototype)

### Option 1: One-Click Launch (Recommended)
Double-click `start-all.bat` in the root folder, or run:
```cmd
start-all.bat
```
This automatically boots:
- **Backend API**: `http://localhost:8080`
- **Frontend App**: `http://localhost:4200`

---

### Option 2: Running Manually

#### Step 1: Start the Spring Boot Backend
```powershell
.\run-server.bat
```
*Or using Maven directly:*
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.4"
$env:MAVEN_USER_HOME = "$pwd\.m2"
cd server
.\mvnw.cmd spring-boot:run
```
- API Base: `http://localhost:8080/api`
- H2 In-Memory Database Console: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:projectretent_db`, user: `sa`, password: blank)

#### Step 2: Start the Angular Frontend
```powershell
.\run-client.bat
```
*Or using npm directly:*
```powershell
cd client
npm start
```
- Open `http://localhost:4200` in your web browser.

---

## 🧪 Testing the Workflow with the Sample Project

A ready-to-test project archive `campusmart-sample.zip` is included in the root directory!

1. Open `http://localhost:4200` in your browser.
2. Click **"+ Ingest Project (ZIP)"**.
3. Select `campusmart-sample.zip` (or click **"Load Sample Project Archive"**).
4. Set the completion date to 6–12 months ago to see the Ebbinghaus decay model in action.
5. Click **"Upload & Analyze"**:
   - The backend unpacks the project and detects: **Java, Spring Boot, Spring Security, Hibernate / JPA, MySQL, RESTful APIs**.
   - It decomposes modules into: **REST API Layer**, **Service Logic**, **Data Persistence (ORM)**, and **Security Middleware**.
   - It maps skills and estimates retention scores based on time elapsed.
6. Click **"Launch Diagnostic Test"** to take an adaptive assessment targeting the identified gaps.
7. Click **"Recovery Playground"** to solve interactive code drills and compare with reference solutions.
8. Once micro-drills are completed, click **"Trigger Reassessment Loop"** to verify skill recovery and boost your **Placement Readiness Index**!

---

## 🗄️ Switching to MySQL (When Ready)

The backend is built with Spring Data JPA entities compatible with both H2 and MySQL. To switch from H2 to local MySQL:

1. Open `server/src/main/resources/application.properties`.
2. Comment out the H2 datasource lines:
   ```properties
   # spring.datasource.url=jdbc:h2:mem:projectretent_db...
   ```
3. Uncomment the MySQL datasource lines and provide your MySQL credentials:
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/projectretent?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC
   spring.datasource.username=root
   spring.datasource.password=YOUR_MYSQL_PASSWORD
   spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
   spring.jpa.database-platform=org.hibernate.dialect.MySQLDialect
   spring.jpa.hibernate.ddl-auto=update
   ```
4. Restart the backend with `run-server.bat`. Hibernate will automatically generate all tables in MySQL!
