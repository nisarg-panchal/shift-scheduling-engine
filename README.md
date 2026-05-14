# Shift Scheduling Engine

A production-ready REST API for workforce shift scheduling with intelligent rule-driven conflict detection and automated assignment capabilities.

## Overview

The Shift Scheduling Engine is a Spring Boot application that manages complex workforce scheduling constraints. It allows managers to create schedules, assign employees to shifts, and automatically detect rule violations while enforcing real-world scheduling constraints like minimum rest periods, availability windows, and skill requirements.

## Features

✨ **6 Comprehensive Business Rules**
- No overlapping shifts for the same employee
- Minimum 11-hour rest between consecutive shifts
- Weekly hours limit (7-day rolling window)
- Skill requirement validation
- Minimum shift headcount coverage
- Availability window matching

🤖 **Intelligent Auto-Assign**
- Deterministic greedy algorithm
- Prioritizes understaffed shifts
- Respects all business rules
- Load-balancing across employees

📊 **Full API Coverage**
- Manage employees, shifts, and schedules
- Manual assignment with validation
- Conflict detection and reporting
- Automated scheduling

🔒 **Production-Ready Quality**
- Clean architecture (Web → Service → Domain → Repository)
- Comprehensive exception handling
- Thread-safe in-memory storage
- ISO 8601 datetime handling
- Extensive unit test coverage

## Quick Start

### Prerequisites

- Java 21+
- Maven 3.9+

### Build

```bash
mvn clean package
```

### Run

```bash
mvn spring-boot:run
```

The application starts on `http://localhost:8080`

### Access Documentation

Visit `http://localhost:8080/swagger-ui.html` for interactive API documentation

## API Endpoints

### Employees

```http
POST   /employees                        Create employee
GET    /employees/{id}                   Get employee details
GET    /employees/{id}/schedule          Get assigned shifts (filter by week with ?week=YYYY-Www)
```

### Shifts

```http
POST   /shifts                           Create shift
GET    /shifts/{id}                      Get shift details
GET    /shifts?scheduleId={id}           List shifts for a schedule
```

### Schedules

```http
POST   /schedules                        Create schedule
GET    /schedules/{id}                   Get schedule with shifts and assignments
POST   /schedules/{id}/assign            Assign employee to shift
DELETE /schedules/{id}/assign            Remove assignment
GET    /schedules/{id}/conflicts         Get all rule violations
POST   /schedules/{id}/auto-assign       Run auto-assignment algorithm
```

## Architecture

### Layer Overview

```
┌─ Web Layer
│  ├─ Controllers (EmployeeController, ShiftController, ScheduleController)
│  ├─ DTOs (Request/Response objects)
│  └─ GlobalExceptionHandler
│
├─ Service Layer
│  ├─ EmployeeService, ShiftService, ScheduleService
│  ├─ AssignmentService (validation & persistence)
│  ├─ ConflictDetectionService (rule evaluation)
│  ├─ AutoAssignService (intelligent assignment)
│  └─ Exception Classes
│
├─ Domain & Rules
│  ├─ Entity Records (Employee, Shift, Schedule, Assignment)
│  ├─ RuleEngine (orchestrates all rules)
│  ├─ 6 Rule Implementations (isolated, testable)
│  ├─ EvaluationContext (snapshot for rule evaluation)
│  └─ Violation Model
│
└─ Repository Layer
   ├─ In-memory Storage (ConcurrentHashMap)
   ├─ Thread-safe ID Generation
   └─ Query Methods
```

## Testing

Run all unit tests:

```bash
mvn clean test
```

## Documentation

- **[SOLUTION.md](SOLUTION.md)** — Comprehensive implementation guide
- **[TECH_TEST.md](TECH_TEST.md)** — Original technical assessment

## Build Information

- **Language:** Java 21+
- **Framework:** Spring Boot 4.0.6
- **Build Tool:** Maven 3.9+

## Status

✅ Complete and production-ready  
✅ All 6 business rules implemented  
✅ Comprehensive test coverage  
✅ Full API documentation via Swagger UI

---

**Implementation Date:** May 2026
