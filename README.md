# 💸 Full Stack Expense Tracker

A full-stack expense tracker built with **Java Spring Boot** (backend) and **Java Swing** (frontend).

---

## 🏗 Project Structure

```
expense-tracker/
├── backend/          ← Spring Boot REST API
│   ├── pom.xml
│   └── src/main/java/com/expensetracker/
│       ├── ExpenseTrackerApplication.java
│       ├── model/Expense.java
│       ├── repository/ExpenseRepository.java
│       ├── service/ExpenseService.java
│       └── controller/ExpenseController.java
│
└── frontend/         ← Java Swing Desktop App
    ├── pom.xml
    └── src/main/java/com/expensetracker/ui/
        ├── MainApp.java
        ├── models/Expense.java
        ├── utils/ApiClient.java
        └── panels/
            ├── ExpenseListPanel.java
            ├── ExpenseFormDialog.java
            └── SummaryPanel.java
```

---

## 🚀 How to Run

### 1. Start the Backend (Spring Boot)

```bash
cd backend
mvn spring-boot:run
```

- API runs at: `http://localhost:8080`
- H2 Console (DB viewer): `http://localhost:8080/h2-console`
  - JDBC URL: `jdbc:h2:file:./expensedb`
  - User: `sa` | Password: *(empty)*

### 2. Start the Frontend (Swing)

In a **new terminal**:

```bash
cd frontend
mvn package -q
java -jar target/expense-tracker-frontend-1.0.0.jar
```

Or run directly via Maven:

```bash
mvn compile exec:java -Dexec.mainClass="com.expensetracker.ui.MainApp"
```

---

## 🔌 REST API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/expenses` | Get all expenses |
| GET | `/api/expenses/{id}` | Get expense by ID |
| GET | `/api/expenses/category/{cat}` | Filter by category |
| GET | `/api/expenses/range?start=&end=` | Filter by date range |
| GET | `/api/expenses/summary/total` | Get grand total |
| GET | `/api/expenses/summary/by-category` | Totals per category |
| POST | `/api/expenses` | Create new expense |
| PUT | `/api/expenses/{id}` | Update expense |
| DELETE | `/api/expenses/{id}` | Delete expense |

---

## 🗄 Switch to MySQL/PostgreSQL

1. Replace H2 dependency in `backend/pom.xml` with your DB driver.
2. Update `application.properties`:

```properties
# MySQL example
spring.datasource.url=jdbc:mysql://localhost:3306/expensedb
spring.datasource.username=root
spring.datasource.password=yourpassword
spring.jpa.database-platform=org.hibernate.dialect.MySQLDialect
```

---

## 📦 Tech Stack

| Layer | Technology |
|-------|-----------|
| Backend | Java 17, Spring Boot 3.2, Spring Data JPA |
| Database | H2 (file-based, easy swap to MySQL/PostgreSQL) |
| Frontend | Java Swing |
| HTTP Client | Java `HttpURLConnection` |
| JSON | Gson 2.10 |
| Build | Maven |
