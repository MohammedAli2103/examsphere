# ExamSphere — Domain Model, OOP Hierarchy & JPA Entity Plan

---

## 1. Initial Domain Model & OOP Class Hierarchy

The domain model is engineered to showcase authentic Object-Oriented Programming in Java—avoiding flat anemic structs and artificial inheritance.

### Core OOP Hierarchies

1. **Base Persistence Abstraction (`AuditableEntity`)**
   - Abstract `@MappedSuperclass` encapsulating `id`, `createdAt`, `updatedAt`, `createdBy`, and optimistic locking `@Version`.
   - Every persistent domain entity inherits uniform auditing and concurrency metadata.

2. **User & Role Profile Hierarchy (`User` + `AcademicProfile`)**
   - `User` holds authentication identity (`username`, `email`, `passwordHash`, `role`, `status`) and encapsulates password/status state transitions (`lock()`, `activate()`).
   - Abstract `AcademicProfile` (or specialized profile entities `AdminProfile`, `FacultyProfile`, `StudentProfile` inheriting common institutional metadata) separates authentication concerns from role-specific academic attributes (e.g., `employeeCode`, `rollNumber`, `batchYear`, `department`, `section`).

3. **Polymorphic Question Hierarchy (`Question`)**
   - Abstract `Question` entity defines shared state (`subject`, `createdByFaculty`, `promptText`, `maxMarks`, `difficultyLevel`, `questionType`) and abstract/overridable domain behavior (`validateStructure()`, `isAutoGradable()`).
   - Subclasses:
     - `McqQuestion` (options list, `allowMultiple`, `negativeMarks`) — overrides `isAutoGradable() -> true` and `validateStructure()` (requires ≥2 options and ≥1 correct option).
     - `DescriptiveQuestion` (`modelAnswerRubric`, `maxWordCount`, `attachmentRequired`) — overrides `isAutoGradable() -> false`.
     - Future `ProgrammingQuestion` (`language`, `starterCode`, `testCases`) extends `Question` cleanly without modifying existing scheduling or paper-building logic.

4. **Polymorphic Evaluation Strategy (`EvaluationStrategy<Q extends Question>`)**
   - Generic interface defining `BigDecimal evaluate(Q question, StudentAnswer answer)` and `QuestionType supportedType()`.
   - `McqEvaluationStrategy` computes exact/partial/negative marks automatically.
   - `DescriptiveEvaluationStrategy` records pending/manual faculty rubric scores and validates bounds (`0 <= awarded <= maxMarks`).

5. **Security Policy & Violation Evaluation (`SecurityPolicy` + `ViolationRule`)**
   - `SecurityPolicy` encapsulates configurable thresholds (`warningThreshold`, `autoSubmitThreshold`, `enforceFullscreen`, `trackTabSwitch`, `trackIpChange`, `allowNetworkGraceSeconds`).
   - `ViolationRule` interface allows pluggable scoring rules (`TabSwitchRule`, `FocusLossRule`, `RapidAnswerRule`, `ConcurrentLoginRule`) evaluated by `ExamSecurityEngine`.

6. **Domain Exception Hierarchy (`BaseDomainException`)**
   - Abstract `BaseDomainException` carrying an HTTP-mappable error code, extended by `ResourceNotFoundException`, `UnauthorizedAccessException`, `ExamStateException`, `AttemptExpiredException`, `PolicyViolationException`, and `ValidationException`.

### OOP Class Hierarchy Diagram

```mermaid
classDiagram
    class AuditableEntity {
        <<abstract>>
        #Long id
        #Instant createdAt
        #Instant updatedAt
        #Long version
        +getId() Long
    }

    class User {
        -String username
        -String email
        -String passwordHash
        -Role role
        -AccountStatus status
        +activate()
        +deactivate()
        +hasRole(Role) boolean
    }

    class AcademicProfile {
        <<abstract>>
        #User user
        #String fullName
        #Department department
        +getDisplayIdentifier()* String
    }

    class FacultyProfile {
        -String employeeCode
        -String designation
        +getDisplayIdentifier() String
    }

    class StudentProfile {
        -String rollNumber
        -Section section
        -Integer admissionYear
        +getDisplayIdentifier() String
    }

    class Question {
        <<abstract>>
        #Subject subject
        #FacultyProfile author
        #String promptText
        #BigDecimal maxMarks
        #DifficultyLevel difficulty
        +isAutoGradable()* boolean
        +validateStructure()* void
    }

    class McqQuestion {
        -List~QuestionOption~ options
        -boolean allowMultiple
        -BigDecimal negativeMarks
        +isAutoGradable() boolean
        +validateStructure() void
    }

    class DescriptiveQuestion {
        -String evaluationRubric
        -Integer maxWordCount
        +isAutoGradable() boolean
        +validateStructure() void
    }

    class EvaluationStrategy~Q extends Question~ {
        <<interface>>
        +supportedType() QuestionType
        +evaluate(Q, StudentAnswer) BigDecimal
    }

    class McqEvaluationStrategy {
        +supportedType() QuestionType
        +evaluate(McqQuestion, StudentAnswer) BigDecimal
    }

    class DescriptiveEvaluationStrategy {
        +supportedType() QuestionType
        +evaluate(DescriptiveQuestion, StudentAnswer) BigDecimal
    }

    AuditableEntity <|-- User
    AuditableEntity <|-- AcademicProfile
    AuditableEntity <|-- Question
    AcademicProfile <|-- FacultyProfile
    AcademicProfile <|-- StudentProfile
    User "1" -- "0..1" AcademicProfile : owns
    Question <|-- McqQuestion
    Question <|-- DescriptiveQuestion
    EvaluationStrategy <|.. McqEvaluationStrategy
    EvaluationStrategy <|.. DescriptiveEvaluationStrategy
```

---

## 2. Database Entity Relationship Plan (JPA / Hibernate — PostgreSQL)

> **Persistence Constraint:** Zero manually written SQL or raw JDBC queries. Schema DDL (via Hibernate `ddl-auto` in dev / JPA metadata) and all runtime queries are driven purely by JPA entities, Spring Data JPA derived queries, and minimal JPQL `@Query`.

### Entity Relationship Diagram

```mermaid
erDiagram
    USERS ||--o| ADMIN_PROFILES : has
    USERS ||--o| FACULTY_PROFILES : has
    USERS ||--o| STUDENT_PROFILES : has
    DEPARTMENTS ||--o{ COURSES : offers
    DEPARTMENTS ||--o{ FACULTY_PROFILES : employs
    COURSES ||--o{ SEMESTERS : contains
    SEMESTERS ||--o{ SECTIONS : divides_into
    SEMESTERS ||--o{ SUBJECTS : defines
    SECTIONS ||--o{ STUDENT_PROFILES : groups

    FACULTY_PROFILES ||--o{ FACULTY_ASSIGNMENTS : assigned_to
    SUBJECTS ||--o{ FACULTY_ASSIGNMENTS : taught_by
    SECTIONS ||--o{ FACULTY_ASSIGNMENTS : assigned_section

    STUDENT_PROFILES ||--o{ STUDENT_ENROLLMENTS : enrolls_in
    SUBJECTS ||--o{ STUDENT_ENROLLMENTS : has_enrolled

    SUBJECTS ||--o{ QUESTIONS : categorizes
    FACULTY_PROFILES ||--o{ QUESTIONS : authors
    QUESTIONS ||--o| MCQ_QUESTIONS : subtype
    QUESTIONS ||--o| DESCRIPTIVE_QUESTIONS : subtype
    MCQ_QUESTIONS ||--o{ QUESTION_OPTIONS : contains

    SUBJECTS ||--o{ QUESTION_PAPERS : belongs_to
    QUESTION_PAPERS ||--o{ QUESTION_PAPER_ITEMS : comprises
    QUESTIONS ||--o{ QUESTION_PAPER_ITEMS : included_in

    EXAMINATIONS }o--|| SUBJECTS : tests
    EXAMINATIONS }o--|| QUESTION_PAPERS : uses
    EXAMINATIONS }o--|| SECURITY_POLICIES : enforces
    EXAMINATIONS ||--o{ EXAM_ATTEMPTS : generates
    STUDENT_PROFILES ||--o{ EXAM_ATTEMPTS : takes

    EXAM_ATTEMPTS ||--o{ STUDENT_ANSWERS : records
    QUESTIONS ||--o{ STUDENT_ANSWERS : answered_for
    EXAM_ATTEMPTS ||--o{ SECURITY_EVENTS : logs
    EXAM_ATTEMPTS ||--o| EXAM_RESULTS : produces

    USERS ||--o{ NOTIFICATIONS : receives
    USERS ||--o{ AUDIT_LOGS : triggers
    USERS ||--o{ SUPPORT_TICKETS : raises
    SUPPORT_TICKETS ||--o{ SUPPORT_REPLIES : has
```

### Detailed JPA Entity Inventory & Mapping Strategy

| Module | JPA Entity (`@Table`) | Key Fields & JPA Annotations | Primary Relationships & Constraints |
| :--- | :--- | :--- | :--- |
| **User** | `User` (`users`) | `username` (unique), `email` (unique), `passwordHash`, `@Enumerated(STRING) Role`, `AccountStatus` | One-to-one optional profile per role |
| **User** | `AdminProfile`, `FacultyProfile`, `StudentProfile` | `employeeCode` (unique), `rollNumber` (unique), `admissionYear` | `@OneToOne @JoinColumn(name="user_id", unique=true)` |
| **Academic** | `Department` (`departments`) | `code` (unique), `name` | `@OneToMany` -> `Course` |
| **Academic** | `Course` (`courses`) | `code` (unique), `name`, `durationSemesters` | `@ManyToOne` -> `Department` |
| **Academic** | `Semester` (`semesters`) | `semesterNumber`, `academicYear`, `active` | `@ManyToOne` -> `Course`; unique `(course_id, semester_number, academic_year)` |
| **Academic** | `Section` (`sections`) | `name` (e.g., A, B) | `@ManyToOne` -> `Semester`; unique `(semester_id, name)` |
| **Academic** | `Subject` (`subjects`) | `code` (unique), `name`, `credits` | `@ManyToOne` -> `Semester` |
| **Assignment** | `FacultyAssignment` (`faculty_assignments`) | `active`, `assignedAt` | `@ManyToOne` `FacultyProfile`, `Subject`, `Section`; unique `(faculty_id, subject_id, section_id)` |
| **Enrollment** | `StudentEnrollment` (`student_enrollments`) | `status` (`ACTIVE`/`DROPPED`), `enrolledAt` | `@ManyToOne` `StudentProfile`, `Subject`; unique `(student_id, subject_id)` |
| **QuestionBank** | `Question` (`questions`) | `@Inheritance(JOINED)`, `promptText` (`TEXT`), `maxMarks`, `difficultyLevel`, `questionType`, `active` | `@ManyToOne` `Subject`, `FacultyProfile` |
| **QuestionBank** | `McqQuestion` (`mcq_questions`) | `allowMultiple`, `negativeMarks` | `@OneToMany(cascade=ALL, orphanRemoval=true)` `QuestionOption` |
| **QuestionBank** | `QuestionOption` (`question_options`) | `optionText`, `correct`, `displayOrder` | `@ManyToOne` `McqQuestion` |
| **QuestionBank** | `DescriptiveQuestion` (`descriptive_questions`) | `evaluationRubric` (`TEXT`), `maxWordCount` | Subtype of `Question` |
| **PaperBuilder** | `QuestionPaper` (`question_papers`) | `title`, `totalMarks`, `instructions` (`TEXT`), `finalized` | `@ManyToOne` `Subject`, `FacultyProfile` |
| **PaperBuilder** | `QuestionPaperItem` (`question_paper_items`) | `itemOrder`, `allocatedMarks` | `@ManyToOne` `QuestionPaper`, `Question`; unique `(paper_id, question_id)` |
| **Exam** | `Examination` (`examinations`) | `title`, `windowStart` (`Instant`), `windowEnd` (`Instant`), `durationMinutes`, `passingMarks`, `examStatus` (`DRAFT`/`SCHEDULED`/`PUBLISHED`/`ACTIVE`/`COMPLETED`/`RESULTS_PUBLISHED`) | `@ManyToOne` `Subject`, `QuestionPaper`, `SecurityPolicy`, `FacultyProfile` |
| **Execution** | `ExamAttempt` (`exam_attempts`) | `attemptStatus`, `startedAt`, `expiresAt`, `submittedAt`, `initialIpAddress`, `lastKnownIp`, `activeSessionId`, `violationScore`, `warningCount` | `@ManyToOne` `Examination`, `StudentProfile`; unique `(examination_id, student_id)` |
| **Execution** | `StudentAnswer` (`student_answers`) | `answerText` (`TEXT`), `selectedOptionIds` (`ElementCollection` or normalized join table `student_answer_options`), `awardedMarks`, `evaluated`, `evaluatorRemarks`, `answeredAt` | `@ManyToOne` `ExamAttempt`, `Question`; unique `(attempt_id, question_id)` |
| **ExamSecurity** | `SecurityPolicy` (`security_policies`) | `policyName`, `warningThreshold`, `autoSubmitThreshold`, `enforceFullscreen`, `trackTabSwitch`, `trackFocusLoss`, `trackCopyPaste`, `minAnswerIntervalMs`, `heartbeatIntervalSec` | Institutional default + per-exam policy reference |
| **ExamSecurity** | `SecurityEvent` (`security_events`) | `eventType`, `severity`, `weightApplied`, `occurredAt`, `clientTimestamp`, `observedIp`, `details` (`TEXT`) | `@ManyToOne` `ExamAttempt` |
| **Result** | `ExamResult` (`exam_results`) | `totalObtainedMarks`, `totalMaxMarks`, `percentage`, `passed`, `published`, `publishedAt` | `@OneToOne` `ExamAttempt` |
| **Notification** | `Notification` (`notifications`) | `title`, `message`, `notificationType`, `read`, `createdAt` | `@ManyToOne` `User` |
| **Audit** | `AuditLog` (`audit_logs`) | `actorUsername`, `action`, `targetEntity`, `targetId`, `summary`, `occurredAt`, `sourceIp` | Indexed by `(occurredAt, action)` |
| **Support** | `SupportTicket` (`support_tickets`), `SupportReply` (`support_replies`) | `subject`, `description`, `ticketStatus`, `priority` | `@ManyToOne` `User` (student) |

### JPA Performance & Concurrency Rules
- All `@ManyToOne` associations use `FetchType.LAZY` explicitly to avoid N+1 eager cascades.
- Read paths requiring child collections (e.g., loading an exam paper with questions & options) use `@EntityGraph` or JPQL `JOIN FETCH` with distinct projections.
- `ExamAttempt` and `StudentAnswer` carry `@Version` for optimistic concurrency protection alongside in-memory attempt locking during auto-save & auto-submit races.
- No `spring.jpa.open-in-view=true` (`open-in-view: false` configured in `application.yml`) so all data fetching happens intentionally inside `@Transactional(readOnly = true)` service boundaries.
