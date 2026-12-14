# Spring AI Double-Debit Refund Agent

## Overview & Agent Tools Used

**Spring AI Double-Debit Refund Agent** is an AI-powered banking assistant built with **Spring Boot**, **Spring AI 2.1.0**, **Ollama (`qwen2.5:7b`)**, and **PostgreSQL**. When a customer reports that money was deducted twice from their account for the same purchase, this assistant automatically checks their transaction history to verify the duplicate charge. Instead of sending money back blindly, it pauses the process and asks a human manager to approve or reject the refund before crediting the customer's bank account.

### How the AI Agent Works

When a customer submits a dispute through the REST API, the AI agent handles the request in two clear steps using Spring AI `@Tool` functions:

* **Step 1 — Automatic Verification (`checkDuplicateCharge`):**
  The agent automatically checks the customer's transaction history in PostgreSQL (`bank_account` and `bank_transaction`) to see if they were genuinely charged twice for the same merchant and amount.
  * *If no duplicate is found:* The assistant politely rejects the request right away without making any changes to the database.
  * *If a duplicate is confirmed:* The agent moves to Step 2.

* **Step 2 — Manager-Approved Refund (`creditRefund`):**
  Before returning any money, the system pauses the request under a unique `sessionId` and waits for a manager to approve or reject the refund.
  * *Once approved:* The tool safely adds the duplicate amount back to the customer's balance in `bank_account` and marks that duplicate transaction as `refunded = true` in `bank_transaction` so it cannot be refunded twice.
  * *If rejected:* The request is closed and the customer's balance remains untouched.

---

## How to Clone and Set Up the Project

### Prerequisites
Make sure the following are installed on your system:
* **Java Development Kit (JDK) 17** or higher
* **Docker Desktop** (running)
* **Ollama** (`https://ollama.com`)
* **Git**

### 1. Clone the Repository
```bash
git clone https://github.com/ayushi30-dev/spring-ai-double-debit-refund-agent.git
cd spring-ai-double-debit-refund-agent
```

### 2. Pull the Local LLM Model in Ollama
Download the `qwen2.5:7b` model configured in `src/main/resources/application.yml`:
```bash
ollama pull qwen2.5:7b
```
*(Ensure Ollama is running locally at `http://localhost:11434`.)*

### 3. Start PostgreSQL in Docker
Run the PostgreSQL container matching the database settings in `src/main/resources/application.yml`:
```bash
docker run -d --name banking-refund-postgres \
  -e POSTGRES_DB=banking_ai \
  -e POSTGRES_USER=bank_user \
  -e POSTGRES_PASSWORD=bank_pass \
  -p 5432:5432 \
  postgres:16-alpine
```
*(Note: If you configured a different host port or password in `application.yml`, adjust the `-p` and `-e` flags accordingly.)*

### 4. Build and Run the Spring Boot Application
Run the application using the included Maven Wrapper:

* **Windows (PowerShell / CMD):**
  ```powershell
  .\mvnw clean spring-boot:run
  ```
* **macOS / Linux:**
  ```bash
  ./mvnw clean spring-boot:run
  ```

The server starts on **`http://localhost:8080`** and `DataSeeder` automatically populates sample customer account and transaction records in PostgreSQL.

---

## How to Test It

### Test Case 1: Duplicate Charge Dispute (`CUST-101` — Manager Approval Required)

1. **Submit a duplicate charge dispute:**
   ```bash
   curl -X POST http://localhost:8080/api/refunds/dispute \
     -H "Content-Type: application/json" \
     -d '{"customerId": "CUST-101", "message": "I was charged twice for $250 at Amazon"}'
   ```
   The agent verifies the duplicate debit in PostgreSQL, pauses before calling `creditRefund`, and returns `"status": "WAITING_FOR_MANAGER_APPROVAL"` along with a `sessionId`.

2. **Approve or reject the pending refund using the returned `sessionId`:**
   * **To Approve and Credit Refund:**
     ```bash
     curl -X POST "http://localhost:8080/api/refunds/approve/<SESSION_ID>?approved=true"
     ```
   * **To Reject the Claim:**
     ```bash
     curl -X POST "http://localhost:8080/api/refunds/approve/<SESSION_ID>?approved=false"
     ```

### Test Case 2: Non-Duplicate Charge Dispute (`CUST-102` — Automatic Rejection)

1. **Submit a dispute for a customer without a duplicate charge (`CUST-102`):**
   ```bash
   curl -X POST http://localhost:8080/api/refunds/dispute \
     -H "Content-Type: application/json" \
     -d '{"customerId": "CUST-102", "message": "I think I was charged twice, please refund my payment"}'
   ```
2. **Expected Result:**
   The agent calls `checkDuplicateCharge("CUST-102")`, confirms there is no unrefunded duplicate transaction in PostgreSQL, and immediately returns `"status": "REJECTED_AUTOMATICALLY"` with a polite explanation—without creating a pending approval session or modifying `CUST-102`'s balance.

### Test Case 3: Verify Ledger Updates Directly in PostgreSQL

Connect to the running PostgreSQL container to inspect `bank_account` balances and `bank_transaction` refund flags before and after testing:
```bash
docker exec -it banking-refund-postgres psql -U bank_user -d banking_ai
```
Run inside `psql`:
```sql
SELECT * FROM bank_account;
SELECT * FROM bank_transaction;
```
Type `\q` to exit.

---

## Tech Stack & Role of Each Technology

* **Java 17 & Spring Boot:** Core backend framework, REST APIs (`/api/refunds/*`), and embedded web server.
* **Spring AI (`2.1.0`):** Orchestrates `@Tool` function calling and the manual `ChatModel` + `ToolCallingManager` Human-in-the-Loop pause/resume flow.
* **Ollama (`qwen2.5:7b`):** Local LLM runtime for tool reasoning and response generation without external API keys.
* **PostgreSQL & Spring Data JPA:** Relational ledger persistence (`bank_account` and `bank_transaction`) and `@Transactional` ACID refund updates.
* **Docker:** Containerized PostgreSQL database runtime.
* **Maven Wrapper (`./mvnw`):** Dependency management and application build/run tool.