# SRM Quiz Leaderboard System

Internship assignment solution for the **Bajaj Finserv Health | JAVA Qualifier | SRM** quiz leaderboard problem.

---

## Problem Summary

A validator API serves quiz score events across **10 polls**. The same event data may appear in **multiple polls** (duplicate delivery — common in distributed systems). The goal is to:

1. Poll the API 10 times
2. **Deduplicate** events using `(roundId + participant)` as the unique key
3. Aggregate scores per participant
4. Sort by `totalScore` descending
5. Submit the final leaderboard **exactly once**

---

## Project Structure

```
quiz-leaderboard/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/srm/quiz/
    │   │   ├── QuizLeaderboardApplication.java     ← Spring Boot entry point
    │   │   ├── config/
    │   │   │   └── AppConfig.java                  ← Config (regNo, URL, delays)
    │   │   ├── model/
    │   │   │   ├── QuizEvent.java                  ← Single score event
    │   │   │   ├── PollResponse.java               ← API poll response
    │   │   │   ├── LeaderboardEntry.java           ← Leaderboard row
    │   │   │   └── SubmitResponse.java             ← Submit request/response
    │   │   ├── api/
    │   │   │   ├── QuizApiClient.java              ← HTTP calls to validator
    │   │   │   └── QuizController.java             ← Optional REST endpoints
    │   │   └── service/
    │   │       ├── DeduplicationService.java       ← Core dedup + aggregation logic
    │   │       ├── QuizOrchestrationService.java   ← Full workflow orchestration
    │   │       └── QuizRunnerService.java          ← Runs workflow on startup
    │   └── resources/
    │       └── application.properties             ← Config (regNo, URL, delays)
    └── test/
        └── java/com/srm/quiz/service/
            └── DeduplicationServiceTest.java      ← Unit tests
```

---

## How It Works

### Deduplication Key

```
key = roundId + "|" + participant
```

| roundId | participant | key         |
|---------|-------------|-------------|
| R1      | Alice       | `R1\|Alice` |
| R1      | Bob         | `R1\|Bob`   |
| R2      | Alice       | `R2\|Alice` |

Two events are considered duplicates **only if both** `roundId` AND `participant` are the same. Alice appearing in R1 and R2 is **not** a duplicate — both scores count.

### Why This Matters

```
❌ WRONG — Counting duplicates:
   Poll 0 → R1|Alice +10
   Poll 3 → R1|Alice +10  ← counted again!
   Alice total = 20

✅ CORRECT — Deduplication:
   Poll 0 → R1|Alice +10  → NEW, count it
   Poll 3 → R1|Alice +10  → DUPLICATE, ignore
   Alice total = 10
```

### Workflow (step by step)

```
Start
  │
  ├── Poll 0  →  wait 5s
  ├── Poll 1  →  wait 5s
  ├── ...
  └── Poll 9
         │
         ▼
   Collect all events (raw, may contain duplicates)
         │
         ▼
   Deduplicate using HashSet<roundId|participant>
         │
         ▼
   Aggregate scores: Map<participant, totalScore>
         │
         ▼
   Sort leaderboard by totalScore DESC
         │
         ▼
   POST /quiz/submit  (exactly once)
         │
         ▼
      Done ✓
```

---

## Setup & Run

### Prerequisites
- Java 17+
- Maven 3.8+

### 1. Clone the repo

```bash
git clone https://github.com/your-username/quiz-leaderboard.git
cd quiz-leaderboard
```

### 2. Set your registration number

Edit `src/main/resources/application.properties`:

```properties
quiz.regNo=YOUR_ACTUAL_REG_NO
```

### 3. Run

```bash
mvn spring-boot:run
```

The workflow starts **automatically** on startup. You'll see the full log output:

```
10:23:01.123 [INFO] QuizOrchestrationService - → Polling poll=0
10:23:01.456 [INFO] QuizOrchestrationService - ← Poll 0 received: 4 events
10:23:06.457 [INFO] QuizOrchestrationService - Waiting 5000 ms before poll 1...
...
10:24:06.123 [INFO] DeduplicationService - Deduplication complete. Duplicates removed: 12 | Unique: 20
10:24:06.124 [INFO] DeduplicationService - === FINAL LEADERBOARD ===
10:24:06.124 [INFO] DeduplicationService -   #1 Bob   → 120 pts
10:24:06.124 [INFO] DeduplicationService -   #2 Alice → 100 pts
10:24:06.124 [INFO] DeduplicationService -   GRAND TOTAL SCORE = 220
10:24:06.125 [INFO] QuizApiClient       - ← Submit response body: {isCorrect=true, message=Correct!}
```

### 4. Run tests

```bash
mvn test
```

---

## Optional REST Endpoints

| Method | URL          | Description                        |
|--------|--------------|------------------------------------|
| GET    | `/api/health`| Health check                       |
| POST   | `/api/run`   | Manually trigger the workflow again |

---

## API Reference

### GET `/quiz/messages`

```
GET /quiz/messages?regNo=2024CS101&poll=0
```

Response:
```json
{
  "regNo": "2024CS101",
  "setId": "SET_1",
  "pollIndex": 0,
  "events": [
    { "roundId": "R1", "participant": "Alice", "score": 10 },
    { "roundId": "R1", "participant": "Bob",   "score": 20 }
  ]
}
```

### POST `/quiz/submit`

```json
{
  "regNo": "2024CS101",
  "leaderboard": [
    { "participant": "Bob",   "totalScore": 120 },
    { "participant": "Alice", "totalScore": 100 }
  ]
}
```

Response:
```json
{
  "isCorrect": true,
  "isIdempotent": true,
  "submittedTotal": 220,
  "expectedTotal": 220,
  "message": "Correct!"
}
```

---

## Configuration

All settings are in `application.properties`:

| Property           | Default                                              | Description                      |
|--------------------|------------------------------------------------------|----------------------------------|
| `quiz.regNo`       | *(required)*                                         | Your SRM registration number     |
| `quiz.baseUrl`     | `https://devapigw.vidalhealthtpa.com/srm-quiz-task`  | Validator API base URL           |
| `quiz.totalPolls`  | `10`                                                 | Number of polls (must be 10)     |
| `quiz.pollDelayMs` | `5000`                                               | Delay between polls (ms)         |

---

## Tech Stack

| Layer      | Technology                |
|------------|---------------------------|
| Language   | Java 17                   |
| Framework  | Spring Boot 3.2           |
| HTTP       | RestTemplate (Spring Web) |
| JSON       | Jackson                   |
| Testing    | JUnit 5 + AssertJ         |
| Build      | Maven                     |

---

## Author

Your Name — SRM Institute of Science and Technology
