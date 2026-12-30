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
│       ├── dto/ExpenseRequest.java
│       ├── exception/
│       ├── repository/ExpenseRepository.java
│       ├── service/ExpenseService.java
│       └── controller/ExpenseController.java
│
└── frontend/         ← Java Swing Desktop App
    ├── pom.xml
    └── src/main/java/com/expensetracker/ui/
        ├── MainApp.java
        ├── models/Expense.java
        ├── utils/ApiClient.java, ApiException.java
        └── panels/
            ├── ExpenseListPanel.java
            ├── ExpenseFormDialog.java
            └── SummaryPanel.java
```

---

## 🚀 How to Run

You need **Java 17+** and **Maven**.

### 1. Start the Backend (Spring Boot)

```bash
cd backend
mvn spring-boot:run
```

- API runs at: `http://localhost:8080`
- Your data is stored in `backend/expensedb.mv.db` (ignored by git).
- The API has no login, so it only accepts connections from your own computer.

To also get the H2 console (DB viewer) and SQL logging, start it with the `dev` profile:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

- Console: `http://localhost:8080/h2-console`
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

Example body for POST and PUT:

```json
{"title": "Lunch", "amount": 12.50, "category": "Food", "date": "2026-12-01", "description": "optional"}
```

Invalid requests return `400` and unknown IDs return `404`, with the reason in the `detail` field.

---

## 🧪 Tests

Run in `backend/` or `frontend/`. GitHub Actions runs both on every push.

```bash
mvn verify
```

---

## 🗄 Switch to MySQL/PostgreSQL

1. Replace the H2 dependency in `backend/pom.xml` with your DB driver: `org.postgresql:postgresql` or `com.mysql:mysql-connector-j`.
2. Create an empty `expensedb` database.
3. Update `backend/src/main/resources/application.properties`:

```properties
# PostgreSQL example (for MySQL use jdbc:mysql://localhost:3306/expensedb)
spring.datasource.url=jdbc:postgresql://localhost:5432/expensedb
spring.datasource.username=youruser
spring.datasource.password=yourpassword
```

The backend tests use an in-memory H2 database, so keep H2 as a `test`-scoped dependency.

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
