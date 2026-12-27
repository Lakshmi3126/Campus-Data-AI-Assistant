# Campus Data AI Assistant 🎓

An AI-powered campus analytics platform that enables users to interact with academic, attendance, marks, and placement data using natural-language queries instead of writing SQL manually.

The system converts natural-language questions into SQL queries using **NVIDIA Nemotron via OpenRouter**, validates the generated SQL for safe execution, and presents the results through an interactive dashboard.

## 🚀 Live Demo

- **Frontend:** https://campus-data-ai-assistant.vercel.app
- **Backend:** https://campus-data-ai-assistant.onrender.com
- **Health Check:** https://campus-data-ai-assistant.onrender.com/api/health

## ✨ Features

- **AI-Powered SQL Generation:** Convert natural-language questions into SQL queries.
- **Interactive Dashboard:** View key campus statistics and performance metrics.
- **Department Analytics:** Analyze student distribution across departments.
- **Attendance Analytics:** Explore attendance-related insights.
- **Placement Analytics:** View placement statistics and package information.
- **Database Schema Explorer:** Inspect the connected database structure.
- **Query History:** Access previously executed queries.
- **SQL Validation:** Validate queries before execution with a read-only SQL policy.
- **Result Visualization:** Display query results in tables and charts.
- **CSV Export:** Export query results for further analysis.
- **Fallback Mechanism:** Rule-based fallback for selected query patterns when AI generation is unavailable.

## 🛠️ Tech Stack

| Component | Technologies |
|---|---|
| Frontend | React, Vite, JavaScript |
| HTTP Client | Axios |
| Backend | Java 21, Spring Boot 3 |
| Build Tool | Maven |
| Database | TiDB Cloud (MySQL Compatible) |
| AI Integration | NVIDIA Nemotron, OpenRouter API |
| Deployment | Vercel, Render |
| Containerization | Docker |

## 🏗️ System Architecture

```text
          User
           |
           v
    React + Vite Frontend
         (Vercel)
           |
           v
     Spring Boot REST API
         (Render)
           |
     +-----+----------------+
     |          |           |
     v          v           v
 Schema      SQL          Query
 Service   Generation   Validation
              |
              v
        OpenRouter API
        NVIDIA Nemotron
              |
              v
       SQL Execution
              |
              v
        TiDB Cloud
       (MySQL Compatible)
              |
              v
       Query Results
              |
              v
       Frontend Dashboard
```

## 🔄 How It Works

1. The user enters a question in natural language.
2. The React frontend sends the question to the Spring Boot backend.
3. The backend retrieves relevant database schema information.
4. The SQL generation service uses NVIDIA Nemotron through OpenRouter to generate SQL.
5. The SQL validation service checks the generated query against read-only execution rules.
6. The query execution service executes the validated SQL against the database.
7. Results and query information are returned to the frontend.
8. The frontend displays the results through tables, charts, and analytics.

## 🗄️ Database

The application uses **TiDB Cloud**, which provides MySQL compatibility.

The database includes the following tables:

- `departments`
- `students`
- `attendance`
- `marks`
- `placements`
- `query_history`

## 📁 Project Structure

```text
Campus-Data-AI-Assistant/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/campusassistant/
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── exception/
│   │   │   │   ├── repository/
│   │   │   │   └── service/
│   │   │   │
│   │   │   └── resources/
│   │   │       ├── application.properties
│   │   │       ├── schema.sql
│   │   │       └── data.sql
│   │   │
│   │   └── test/
│   │
│   ├── Dockerfile
│   └── pom.xml
│
├── database/
│   ├── schema.sql
│   └── data.sql
│
└── frontend/
    ├── src/
    │   ├── components/
    │   └── services/
    ├── package.json
    └── ...
```

## ⚙️ Local Setup

### Prerequisites

- Java 21
- Maven
- Node.js and npm
- MySQL-compatible database
- OpenRouter API key

### 1. Clone the Repository

```bash
git clone https://github.com/Lakshmi3126/Campus-Data-AI-Assistant.git
```

```bash
cd Campus-Data-AI-Assistant
```

### 2. Configure Backend

Configure the following environment variables:

```env
DB_URL=your_jdbc_database_url
DB_USERNAME=your_database_username
DB_PASSWORD=your_database_password

OPENROUTER_API_KEY=your_openrouter_api_key
OPENROUTER_MODEL=nvidia/nemotron-3.5-super-vl:free
OPENROUTER_API_URL=https://openrouter.ai/api/v1/chat/completions

CORS_ALLOWED_ORIGINS=http://localhost:5173
```

Use the JDBC connection URL expected by the backend configuration.

### 3. Run Backend

```bash
cd backend
mvn spring-boot:run
```

Backend default local URL:

```text
http://localhost:8085
```

### 4. Configure Frontend

Create a `.env` file inside the `frontend` directory:

```env
VITE_API_BASE_URL=http://localhost:8085
```

### 5. Run Frontend

```bash
cd frontend
npm install
npm run dev
```

Open:

```text
http://localhost:5173
```

## 🔗 API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/query` | Execute natural-language queries |
| GET | `/api/dashboard` | Retrieve dashboard metrics |
| GET | `/api/analytics/department` | Department analytics |
| GET | `/api/analytics/attendance` | Attendance analytics |
| GET | `/api/analytics/placements` | Placement analytics |
| GET | `/api/schema` | Retrieve database schema |
| GET | `/api/history` | Retrieve query history |
| GET | `/api/history/{id}` | Retrieve a specific history record |
| GET | `/api/health` | Check backend and database health |

## 🔒 Security

- Read-only SQL validation before query execution.
- Backend-side validation of generated SQL.
- API keys and database credentials stored as environment variables.
- CORS configuration for permitted frontend origins.
- Database credentials are not exposed to the frontend.

## 🚀 Deployment

| Service | Platform |
|---|---|
| Frontend | Vercel |
| Backend | Render |
| Database | TiDB Cloud |
| AI Model | NVIDIA Nemotron via OpenRouter |

## 🔮 Future Enhancements

- Authentication and role-based access control.
- Improved conversational query handling.
- Advanced analytics and reporting.
- Enhanced SQL validation and query auditing.
- More database integration options.
- Improved monitoring and performance optimization.

## 👩‍💻 Author

**Lakshmi S.**

- GitHub: [@Lakshmi3126](https://github.com/Lakshmi3126)
- Project: [Campus Data AI Assistant](https://github.com/Lakshmi3126/Campus-Data-AI-Assistant)

---

⭐ If you find this project interesting, consider giving the repository a star!
