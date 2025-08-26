# JSON Dataset REST API (Spring Boot)

A simple REST-compliant API built with Java and Spring Boot for managing JSON datasets. It allows inserting/updating records and querying them with grouping and sorting functionality.

---

## 📦 Tech Stack

- Java 17+
- Spring Boot
- Swagger (OpenAPI v3)
- JUnit 5 (TDD-friendly)

---

## 💡 Features

- Insert or update dynamic JSON datasets
- Group-by and sort-by fields inside JSON
- RESTful & testable (Swagger + Postman)
- PostgreSQL as primary database (bye bye H2)
- Clean codebase, production-ready
- Written with TDD in mind

---

## 🧰 Tech Stack

| Layer       | Tech                    |
|-------------|-------------------------|
| Language    | Java 17+                |
| Framework   | Spring Boot (Web + JPA) |
| Database    | PostgreSQL (SQL)        |
| Docs        | Swagger (OpenAPI v3)    |
| Testing     | JUnit 5                 |
| Build Tool  | Gradle                  |

---

## 🚀 Getting Started

### 🔧 Prerequisites

- Java 17+
- PostgreSQL installed & running
- Gradle (wrapper included)

---

## ⚙️ PostgreSQL Setup

Create a database:
```sql
CREATE DATABASE json_db;
```

## Project Setup:
#### 1. Clone the repository
#### 2. Configure database in application.properties:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/your_database
spring.datasource.username=your_username
spring.datasource.password=your_password
```
#### 3. Build and run
```bash
./gradlew bootRun
```

## Postman Testing:
### 1. Insert dataset:
```shell
POST http://localhost:8080/api/records/employees
Content-Type: application/json

[
  {"id": 1, "name": "John Doe", "department": "Engineering", "salary": 70000},
  {"id": 2, "name": "Jane Smith", "department": "Engineering", "salary": 75000}
]
```

### 2. Query with group-by:
```shell
GET http://localhost:8080/api/dataset/employees/query?groupBy=department&sortBy=salary&sortOrder=asc
```



