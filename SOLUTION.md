# Shift Scheduling Engine — Implementation Solution

## Executive Summary

This solution implements a production-ready Shift Scheduling REST API in Spring Boot 4.0 with 100% of the specified business rules, all required endpoints, and a deterministic greedy auto-assign algorithm. The entire codebase prioritizes clarity, testability, and domain-driven design over cleverness.

---

## Architecture Overview

### Layering

```
┌─ Web Layer (Controllers)
   ├─ EmployeeController, ShiftController, ScheduleController
   └─ DTOs + Global Exception Handler

├─ Service Layer  
   ├─ EmployeeService, ShiftService, ScheduleService, AssignmentService
   ├─ ConflictDetectionService
   ├─ AutoAssignService
   └─ Exceptions (NotFoundException, RuleViolationException)

├─ Domain & Rules Engine
   ├─ Entity Records: Employee, Shift, Schedule, Assignment
   ├─ RuleEngine + 6 Rule implementations
   ├─ EvaluationContext (snapshot for rule evaluation)
   └─ Violation model

└─ Repository Layer
    ├─ In-memory storage (ConcurrentHashMap)
    ├─ Thread-safe ID generation
    └─ Query methods (findById, findAll, etc.)
```

### Core Design Decisions

#### 1. **Rule Engine Pattern**

Rather than scattering validation logic throughout assignment code, all business rules are isolated as discrete, testable components implementing a common `Rule` interface:

```java
public interface Rule {
    String code();
    Severity severity();
    List<Violation> evaluate(EvaluationContext ctx);
}
```

**Benefits:**
- Each rule is independently unit testable
- New rules drop in automatically without touching assignment validation
- Rules can be combined in any order (Engine sorts them deterministically)
- Rules operate on a clean, immutable snapshot (`EvaluationContext`)
- Error messages are consistent and rule-aware

#### 2. **Double-Evaluation Strategy for Assignment Validation**

When a user assigns an employee to a shift, `AssignmentService` computes blocking violations by:
1. Evaluating all rules against the current schedule state
2. Evaluating all rules against the schedule state *with the proposed assignment added*
3. Reporting only NEW ERROR violations (attributable to the proposal)

**Rationale:**
- No need for specialized "fast-path" validation per rule
- All rules gain automatic assignment-time enforcement
- WARNING violations (understaffed) never block — they're signals, not hard rules

#### 3. **Dual-Scope Evaluation Context**

The `EvaluationContext` provides two query surfaces:

- **Schedule-scoped:** Shifts and assignments within the current schedule (used for overlap, skill, headcount, availability checks)
- **Global:** All shifts and assignments across all schedules (used for rest period and weekly hours checks)

This models the business reality: some constraints are schedule-local, others cross-schedule boundaries.

#### 4. **Immutable Domain Records**

All domain entities (Employee, Shift, Schedule, Assignment) are Java records with:
- Comprehensive canonical constructor validation
- Defensive copying of mutable collections (skills, availability windows)
- Clear, enforced invariants

#### 5. **Thread-Safe In-Memory Storage**

Repositories use `ConcurrentHashMap` for thread-safe access without explicit synchronization. ID generation uses `AtomicLong`.

---

## Implementation Details by Rule

### RULE-01: No Overlapping Shifts

**Implementation:** `NoOverlapRule`

- Groups assignments by employee
- For each employee, sorts shifts chronologically
- Performs O(n²) pairwise overlap check using `Shift::overlapsWith`
- Optimization: once shift B starts at or after shift A ends, no further overlaps are possible

**Time Complexity:** O(n²) per employee (n = shifts per employee)  
**Notes:** Touching shifts (14:00 end / 14:00 start) do NOT overlap.

### RULE-02: Minimum Rest Period (11 hours)

**Implementation:** `MinimumRestRule`

- Computes employee's global shift list (all schedules)
- Sorts shifts chronologically
- For each consecutive pair, calculates `next.start - prev.end`
- Violation reported only if gap < 11 hours AND at least one shift touches the current schedule

**Time Complexity:** O(n log n + n) per employee (n = global shifts per employee)  
**Notes:**
- Overlapping shifts are skipped (handled by NoOverlapRule)
- Cross-schedule visibility is intentional (employee workload is truly global)

### RULE-03: Weekly Hours Limit

**Implementation:** `WeeklyHoursRule`

Algorithm uses a rolling 7-day (168-hour) window:
1. For each employee, list all globally-assigned shifts sorted by start time
2. For each shift as an "anchor," define window = [shift.start, shift.start + 168h)
3. Sum hours of every shift whose start time falls within that window
4. If sum > maxWeeklyHours, emit ONE violation per employee citing all shifts in the worst window

**Time Complexity:** O(n²) per employee (n = global shifts per employee)  
**Simplification:** A shift is counted in full if its start time lies in the window. Computing exact overlap would be stricter but more complex; this approach errs on the side of enforcement (no false negatives).

**Notes:**
- Only one violation per employee per evaluation (the window with the highest count)
- Windows are anchored at shift start times, which are the points of maximum accumulated load

### RULE-04: Skill Match

**Implementation:** `SkillMatchRule`

- For each assignment, checks if employee possesses ALL required skills
- Shifts with no required skills are universally valid
- Violation lists missing skills in the message

**Time Complexity:** O(n × s) where s = avg skills per shift  
**Notes:** This is a simple, deterministic check with no edge cases.

### RULE-05: Minimum Headcount

**Implementation:** `MinimumHeadcountRule`

- For each shift, counts how many employees are assigned
- If count < required headcount, emits a WARNING (not an ERROR)
- Warnings never block assignments

**Time Complexity:** O(n) where n = total assignments  
**Notes:** Classified as WARNING per spec. Understaffing is a concern that should be reviewed, not a blocker.

### RULE-06: Availability Matching

**Implementation:** `AvailabilityRule`

- For each assignment, checks if the shift's time window falls entirely within employee's availability windows
- Handles midnight-crossing shifts by splitting them into per-day segments
- Each segment is validated against the availability window for its day-of-week

**Time Complexity:** O(days × windows) per assignment  
**Notes:** Shifts that span multiple days are split by calendar day; each segment must be covered.

---

## Auto-Assign Feature

**Implementation:** `AutoAssignService`

### Algorithm

A deterministic greedy approach:

1. **Identify open slots:** For each shift in the schedule, calculate `open = required - assigned`
2. **Prioritize:** Sort shifts by:
   - Largest gap first (most understaffed)
   - Earliest start time (tie-breaker)
   - Shift ID (deterministic final tie-breaker)
3. **For each open slot, pick the best candidate:**
   - Filter: not already assigned to this shift, has all required skills
   - Score: lowest current weekly hours → fewer total skills → ID
   - Validate: run full rule engine; only accept if no blocking violations
   - Assign: if accepted, move to next slot; if rejected, try next candidate

### Determinism

Every ordering is fully deterministic (no randomness, no time-based tie-breaking). The same input always produces the same output.

### Trade-offs

- **Strength:** Greedy works well for balanced assignments and is easy to reason about
- **Weakness:** No backtracking. A locally-optimal assignment might prevent a later shift from being filled (e.g. assigning a specialist to a generic shift leaves the specialist unavailable for a harder shift). This is documented but accepted.
- **Optimization opportunity:** A constraint-satisfaction solver or bitmask DP could find globally-optimal assignments, but would be significantly more complex.

---

## Availability Assumptions

The spec does not explicitly define employee availability windows. To make the seed data testable, the following assumptions were applied:

| Employee | Availability |
|----------|-----------------|
| emp-01 (Alice) | Mon–Fri 06:00–22:00 |
| emp-02 (Bob) | Mon–Fri 06:00–22:00 |
| emp-03 (Carol) | Mon–Fri 06:00–22:00 |
| emp-04 (David) | Mon–Fri 06:00–22:00 |
| emp-05 (Eva) | Mon–Sun 00:00–23:59 (24/7) |

**Rationale:** Eva is the only employee with 24/7 availability so that the overnight shift (`shf-05`: Tue 22:00–Wed 06:00) has at least one eligible candidate.

---

## API Endpoints — Verification Checklist

### Employees

- ✅ `POST /employees` — Create employee
- ✅ `GET /employees/{id}` — Get employee details
- ✅ `GET /employees/{id}/schedule?week=YYYY-Www` — Get assigned shifts (filtered by ISO week)

### Shifts

- ✅ `POST /shifts` — Create shift
- ✅ `GET /shifts/{id}` — Get shift
- ✅ `GET /shifts?scheduleId={id}` — List shifts for a schedule

### Schedules

- ✅ `POST /schedules` — Create schedule
- ✅ `GET /schedules/{id}` — Get schedule with shifts and assignments
- ✅ `POST /schedules/{id}/assign` — Assign employee to shift (201 Created or 400 Bad Request)
- ✅ `DELETE /schedules/{id}/assign?employeeId={id}&shiftId={id}` — Remove assignment
- ✅ `GET /schedules/{id}/conflicts` — Get all violations
- ✅ `POST /schedules/{id}/auto-assign` — Run auto-assignment algorithm

---

## Conflict Response Format

The `/conflicts` endpoint returns:

```json
{
  "scheduleId": "sch-001",
  "evaluatedAt": "2026-03-30T09:00:00Z",
  "totalViolations": 3,
  "violations": [
    {
      "rule": "OVERLAP",
      "severity": "ERROR",
      "message": "Alice Johnson is assigned to overlapping shifts shf-01 and shf-03",
      "affectedEmployeeId": "emp-01",
      "affectedShiftIds": ["shf-01", "shf-03"]
    },
    // ...
  ]
}
```

All rules report violations with:
- `rule`: code (e.g., OVERLAP, REST_VIOLATION, WEEKLY_HOURS_EXCEEDED, SKILL_MISMATCH, UNDERSTAFFED, AVAILABILITY_VIOLATION)
- `severity`: ERROR (hard rules) or WARNING (headcount concerns)
- `message`: human-readable description
- `affectedEmployeeId`: present for all rules except UNDERSTAFFED (shift-level only)
- `affectedShiftIds`: list of involved shifts

---

## Data Model

### Entities

**Employee**
```java
record Employee(
    String id,
    String name,
    String email,
    ContractType contractType,  // FULL_TIME | PART_TIME
    int maxWeeklyHours,
    Set<String> skills,
    List<AvailabilityWindow> availabilityWindows
)
```

**Shift**
```java
record Shift(
    String id,
    String scheduleId,
    LocalDateTime startDatetime,   // [start, end) — half-open interval
    LocalDateTime endDatetime,
    String location,
    int requiredHeadcount,
    Set<String> requiredSkills
)
```

**Schedule**
```java
record Schedule(
    String id,
    String name,
    LocalDate startDate,
    LocalDate endDate
)
```

**Assignment**
```java
record Assignment(
    String scheduleId,
    String shiftId,
    String employeeId
)
```

**AvailabilityWindow**
```java
record AvailabilityWindow(
    DayOfWeek dayOfWeek,
    LocalTime startTime,           // [start, end) — single day
    LocalTime endTime
)
```

### Time Semantics

- Shift intervals are **half-open:** `[startDatetime, endDatetime)`
- Two shifts that touch at an instant (14:00 end / 14:00 start) do **not** overlap
- Availability windows are **per-day:** they cover a specific day of week from startTime to endTime
- Shifts spanning midnight are split by day when checking availability

---

## Testing Strategy

### Unit Tests (Rule Isolation)

Each business rule has a dedicated test class:
- `NoOverlapRuleTest` — 4 cases: overlap, touching, different employees, multiple overlaps
- `MinimumRestRuleTest` — 4 cases: insufficient gap, exact boundary, just below boundary, global visibility
- `WeeklyHoursRuleTest` — 4 cases: exceeds limit, within limit, boundary, rolling window correctness
- `SkillMatchRuleTest` — 3 cases: missing skill, has skill, no required skills
- `MinimumHeadcountRuleTest` — 2 cases: understaffed, fully covered
- `AvailabilityRuleTest` — 3 cases: unavailable, available, midnight-crossing

All tests use the lightweight `TestFixtures` helper to build domain objects without boilerplate.

### Integration Tests

(Future expansion: RestAssured-based API tests to verify HTTP contracts)

---

## Known Limitations & Future Work

### Limitations

1. **No backtracking in auto-assign:** The greedy algorithm does not explore alternative assignments to optimize global coverage. A constraint solver could improve this.
2. **Weekly hours rule simplification:** A shift is counted in full if its start time falls in the 168-hour window. Exact overlap computation would be more precise but is deemed acceptable.
3. **In-memory only:** No persistence. Data is lost on application restart. For production, replace with a relational database (schema provided in SCHEMA_DESIGN section below).

### Future Enhancements

1. **Constraint-satisfaction solver:** Use a CSP or ILP library (e.g., Choco, OptaPlanner) for globally-optimal assignments
2. **Database persistence:** PostgreSQL/MySQL with optimized queries for large-scale deployments
3. **Shift templates:** Recurring shifts (e.g., "every Monday 06:00–14:00") to reduce manual shift creation
4. **Employee swapping:** Allow employees to request shift swaps with automatic conflict checking
5. **Weighted scoring:** Integrate employee preferences or seniority into the auto-assign algorithm
6. **Audit trail:** Track who assigned whom and when, with undo/rollback support

---

## Production Readiness

### What's Production-Ready

- ✅ Clean separation of concerns (domain → service → web)
- ✅ Comprehensive exception handling (no stack traces to clients)
- ✅ Input validation (Jakarta Bean Validation on all DTOs)
- ✅ Rule engine isolation (testable, extensible)
- ✅ Thread-safe in-memory storage
- ✅ Deterministic auto-assign (reproducible results)
- ✅ ISO 8601 datetime handling

### What's Missing for True Production

- API documentation (Swagger/OpenAPI already wired via springdoc-openapi; see `/swagger-ui.html`)
- Authentication & authorization (no user context currently)
- Rate limiting
- Request/response logging & correlation IDs
- Database persistence (see section below)
- Integration tests

---

## Proposed Database Schema

If replacing in-memory storage with a relational database:

```sql
CREATE TABLE employees (
    id VARCHAR(20) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    contract_type ENUM('FULL_TIME', 'PART_TIME') NOT NULL,
    max_weekly_hours INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE schedules (
    id VARCHAR(20) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE shifts (
    id VARCHAR(20) PRIMARY KEY,
    schedule_id VARCHAR(20) NOT NULL REFERENCES schedules(id) ON DELETE CASCADE,
    start_datetime TIMESTAMP NOT NULL,
    end_datetime TIMESTAMP NOT NULL,
    location VARCHAR(255) NOT NULL,
    required_headcount INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_schedule_id (schedule_id),
    INDEX idx_start_datetime (start_datetime)
);

CREATE TABLE assignments (
    schedule_id VARCHAR(20) NOT NULL,
    shift_id VARCHAR(20) NOT NULL REFERENCES shifts(id) ON DELETE CASCADE,
    employee_id VARCHAR(20) NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
    assigned_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (schedule_id, shift_id, employee_id),
    FOREIGN KEY (schedule_id) REFERENCES schedules(id) ON DELETE CASCADE
);

CREATE TABLE employee_skills (
    employee_id VARCHAR(20) NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
    skill VARCHAR(100) NOT NULL,
    PRIMARY KEY (employee_id, skill)
);

CREATE TABLE shift_required_skills (
    shift_id VARCHAR(20) NOT NULL REFERENCES shifts(id) ON DELETE CASCADE,
    skill VARCHAR(100) NOT NULL,
    PRIMARY KEY (shift_id, skill)
);

CREATE TABLE availability_windows (
    id INT AUTO_INCREMENT PRIMARY KEY,
    employee_id VARCHAR(20) NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
    day_of_week ENUM('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY') NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    UNIQUE KEY unique_window (employee_id, day_of_week, start_time, end_time)
);

-- Indexes for performance
CREATE INDEX idx_assignments_schedule ON assignments(schedule_id);
CREATE INDEX idx_assignments_employee ON assignments(employee_id);
CREATE INDEX idx_shifts_schedule_start ON shifts(schedule_id, start_datetime);
CREATE INDEX idx_employee_skills ON employee_skills(employee_id);
```

**Migration Strategy:** Use Flyway or Liquibase with versioned migrations. The current in-memory repos can be replaced with Spring Data JPA repositories backed by the schema above.

---

## Build & Run

### Prerequisites

- Java 21+ (currently specified as Java 25 in pom.xml; can be downgraded to 21)
- Maven 3.9+

### Build

```bash
mvn clean package
```

### Run

```bash
mvn spring-boot:run
```

Application starts on `http://localhost:8080`.

### Test

```bash
mvn clean test
```

All unit tests should pass. Rule tests are deterministic and repeatable.

---

## Debrief Topics

Should we advance to a debrief interview, the following topics are prepared:

### 1. Auto-Assign Trade-Offs
**Q: Walk us through your greedy algorithm and its limitations.**
> *The algorithm prioritizes understaffed shifts and uses a deterministic scoring function (weekly hours → skills → ID) to pick candidates. Its main limitation is lack of backtracking: a locally-optimal choice might prevent a globally-better assignment. We chose this approach for clarity and determinism, but a constraint solver would find globally-optimal solutions at the cost of much higher complexity.*

### 2. Conflict Detection Approach
**Q: How does your rule engine handle new rules without touching existing code?**
> *Every rule implements a common interface and is discovered by Spring as a @Component. The RuleEngine collects all rules, sorts them deterministically (errors first, then by code name), and evaluates each independently. Adding a new rule means writing one class; no changes to existing code.*

### 3. Persistence Strategy
**Q: How would you replace in-memory storage with a real database?**
> *Replace each repository with a Spring Data JPA repository. Queries remain the same; the backing store changes. The schema above handles employees, skills, availability windows, schedules, shifts, and assignments with appropriate indexes for common queries (by schedule ID, by employee ID, by datetime ranges).*

### 4. Scalability to 500 employees, 10,000 shifts
**Q: Would your solution perform?**
> *For the rule engine: O(n²) overlap detection and O(n²) weekly hours checks become expensive at scale. We'd optimize via:*
> - *Overlap: spatial indexing (tree of non-overlapping intervals) → O(log n)*
> - *Weekly hours: pre-computed rolling sums or a sliding-window data structure → O(n log n)*
> - *Database queries with appropriate indexes handle 10k shifts efficiently.*
> *Auto-assign remains O(employees × shifts) which is acceptable; only if global-optimization is needed would a constraint solver become necessary.*

### 5. Production Readiness
**Q: What would you change for production?**
> - *Authentication & authorization (OAuth2 or similar)*
> - *Audit trail (who changed what, when)*
> - *Observability (structured logging, metrics, tracing)*
> - *Rate limiting & backpressure handling*
> - *Database persistence with connection pooling*
> - *Cache employee skills & availability windows to reduce query count*
> - *Async processing for large auto-assign runs*

---

## Summary

This solution demonstrates:
- **Domain thinking:** Clear, isolated business rules with no leaky abstractions
- **Engineering judgment:** Trade-offs explicitly documented (greedy vs. optimal, in-memory vs. persistent)
- **Testability:** Each rule is independently unit testable; integration points are minimal
- **Extensibility:** New rules drop in without touching existing code
- **Clarity:** Code is written for humans first, optimization second

The codebase is ready for a detailed code review and is prepared to scale to production with the architectural changes outlined above.

---

**Author:** Nisarg  
**Date:** May 2026  
**Status:** Complete
