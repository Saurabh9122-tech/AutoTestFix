# 🚀 AutoTestFix
### An Execution-Guided Approach to Automated Program Repair

<p align="center">
  <b>Analyze • Test • Detect • Repair • Verify</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-orange?logo=openjdk">
  <img src="https://img.shields.io/badge/Spring%20Boot-Backend-brightgreen?logo=springboot">
  <img src="https://img.shields.io/badge/Maven-Build-C71A36?logo=apachemaven">
  <img src="https://img.shields.io/badge/JUnit-Testing-25A162?logo=junit5">
  <img src="https://img.shields.io/badge/Status-Development-blue">
</p>

---

## 📌 About the Project

AutoTestFix is a software debugging and automated program repair project that follows an execution-guided approach.

The system analyzes software repositories, discovers available tests, examines test execution results, identifies supported error patterns, and applies repair logic.

The main objective is to reduce manual debugging effort and improve software reliability through automated testing and verification.

## ✨ Key Features

- Repository Analysis
- Automatic Test Discovery
- Test Execution
- Failure Analysis
- Rule-Based Automated Repair
- Repair Verification
- Sample Repository Testing

## 🖥️ Project Screenshots

### 1. Dashboard
![Dashboard](docs/screenshots/Screenshot%202026-12-10%20171227.png)

### 2. Repository input
![Repository input](docs/screenshots/Screenshot%202026-12-10%20172414.png)

### 3. Repository Analysis
![Repository Analysis](docs/screenshots/Screenshot%202026-12-10%20172638.png)

### 4. Automatic Test Discovery
![Automatic Test Discovery](docs/screenshots/Screenshot%202026-12-10%20172942.png)

### 5. Test Execution
![Test Execution](docs/screenshots/Screenshot%202026-12-10%20173116.png)

### 6. Failure analysis 
![Failure analysis](docs/screenshots/Screenshot%202026-12-10%20173327.png)

### 7. AI Diagnosis
![AI Diagnosis](docs/screenshots/Screenshot%202026-12-10%20173648.png)

### 8. Patch preview
![Patch preview](docs/screenshots/Screenshot%202026-12-10%20173835.png)

### 9. Verification
![Verification](docs/screenshots/Screenshot%202026-12-10%20174042.png)

---

## 🛠️ Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend Development |
| Spring Boot | REST API Development |
| Apache Maven | Build and Dependency Management |
| JUnit 5 | Automated Testing |
| Python | AI-Service Development |
| Git | Version Control |
| GitHub | Source Code Hosting |

## 📂 Project Structure

```text
AutoTestFix/
├── frontend/
├── backend/
├── ai-service/
├── docs/
│   └── screenshots/
├── sandbox/
├── scripts/
├── test-repositories/
└── README.md
```

## ⚙️ Getting Started

### Prerequisites

- Java JDK 21
- Apache Maven
- Git
- Python (for Python service components)

### 1. Clone Repository

```bash
git clone https://github.com/Saurabh9122-tech/AutoTestFix.git
```

### 2. Open Project

```bash
cd AutoTestFix
```

### 3. Run Backend

```bash
cd backend
mvn clean install
mvn spring-boot:run
```

Backend URL:

`http://localhost:8080`

## 🔗 API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/health` | Checks backend health |
| POST | `/api/repository/analyze` | Analyzes a software repository |
| POST | `/api/discovery/tests` | Discovers available tests |

## 🧪 Testing

The backend uses JUnit 5 and Spring Boot testing support.

Run tests:

```bash
mvn test
```

Test reports:

`backend/target/surefire-reports/`

## 🎯 Project Objectives

1. Reduce manual debugging effort.
2. Automate repository inspection.
3. Discover available test cases.
4. Analyze test execution failures.
5. Apply supported automated repair rules.
6. Verify changes through testing.

## 🔮 Future Scope

- Improved AI-based root-cause analysis.
- Support for additional programming languages.
- Advanced automated repair techniques.
- Enhanced execution isolation.
- GitHub integration.
- CI/CD integration.
- Detailed repair reports and analytics.

## 👨‍💻 Developer

**Saurabh Kumar**

BCA – Uttaranchal University

GitHub: [Saurabh9122-tech](https://github.com/Saurabh9122-tech)

---

<p align="center">
  ⭐ AutoTestFix – Making Software Debugging Smarter and More Reliable.
</p>
