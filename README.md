# 💸 Full Stack Expense Tracker

A full-stack expense tracker: a **Java Spring Boot** backend that also serves the **web page** you use it with.

- Add, edit and delete expenses, with your own categories if the standard ones don't fit
- Filter by period, category or text, and sort by any column
- See spending per day, month or year, and per category. Click a month or a category to zoom in
- Export what you see as CSV
- Works on small screens and in dark mode

---

## 🏗 Project Structure

```
expense-tracker/
├── backend/                       ← Spring Boot: REST API and web page
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/expensetracker/
│       │   ├── controller/, service/, repository/, model/
│       │   ├── dto/               ← what clients may send, with validation
│       │   └── exception/         ← errors as readable JSON
│       ├── main/resources/static/ ← the web page (plain HTML, CSS and JavaScript)
│       │   ├── index.html, style.css
│       │   ├── app.js             ← filters, table and forms
│       │   ├── expenses.js        ← calculations: filtering, totals, CSV
│       │   └── chart.js, api.js, format.js
│       └── test/                  ← java/ and js/ tests
│
└── frontend/                      ← the original Java Swing desktop app (optional)
```

---

## 🚀 How to Run

You need **Java 17+** and **Maven**.

```bash
cd backend
mvn spring-boot:run
```

Then open **http://localhost:8080** in your browser.

- Your data is stored in `backend/expensedb.mv.db` (ignored by git).
- The API has no login, so it only accepts connections from your own computer.

To also get the H2 console (DB viewer) and SQL logging, start it with the `dev` profile:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

- Console: `http://localhost:8080/h2-console`
  - JDBC URL: `jdbc:h2:file:./expensedb`
  - User: `sa` | Password: *(empty)*

### Optional: the Swing desktop app

It has only the basics (list, add, edit, delete, totals). With the backend running, in a **new terminal**:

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

GitHub Actions runs all of these on every push.

```bash
cd backend
mvn verify
node --test src/test/js/expenses.test.js   # web page calculations, needs Node 22+
```

```bash
cd frontend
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
| Web page | HTML, CSS and JavaScript modules, no build step or libraries |
| Desktop app | Java Swing |
| Build | Maven |
