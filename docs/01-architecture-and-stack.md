# ExamSphere — System Architecture & Technology Configuration

**Project:** ExamSphere — Online Examination Management System  
**Phase:** Phase 1 — Architecture & Initialization Planning  
**Target Institution Model:** Single Educational Institution (Departments, Courses, Semesters, Sections, Subjects)

---

## 1. Architectural Philosophy & Boundaries

ExamSphere is designed as a **Modular Monolithic Architecture** built on **Java 21 LTS** and **Spring Boot 3.x**. A modular monolith avoids premature distributed-systems overhead (network serialization, distributed transactions, service discovery) while strictly enforcing domain boundaries through package-level separation, service interfaces, DTO contracts, and Spring's dependency injection.

### Core Architectural Rules
1. **Strict Layer Separation:** `Controller -> Service (Interface + Impl) -> Repository -> Entity -> PostgreSQL`. Controllers never contain business logic or directly inject repositories.
2. **Backend-Enforced Authorization:** UI hiding in Thymeleaf is convenience only; every endpoint and service method enforces role-based and ownership-based access (`@PreAuthorize`, `SecurityContext`, and subject/attempt ownership checks).
3. **Zero Manual SQL / JDBC:** All persistence uses JPA entities, Spring Data JPA derived queries, and minimal JPQL (`@Query`) when joins/projections cannot be expressed cleanly via method names. Hibernate ORM manages the underlying JDBC `Connection`, `PreparedStatement`, and transaction boundaries.
4. **Honest Browser Security Model:** Browser telemetry (`visibilitychange`, `blur`, fullscreen exit, clipboard events) provides *signals*, not infallible enforcement. The server treats telemetry heuristically, preserves saved answers during network blips, and requires configurable policy thresholds before taking automated action.

---

## 2. Key Architectural Decisions (ADRs)

### AD-01: Modular Monolithic Architecture with Vertical Domain Packages
- **What is being implemented?**  
  A single deployable Spring Boot application organized into 16 cohesive domain modules under `com.examsphere.modules.*`, plus shared cross-cutting packages (`common`, `config`, `security`).
- **Why is it required?**  
  An examination platform has tightly coupled transactional invariants (e.g., submitting an attempt must atomically freeze answers, evaluate MCQs, log an audit entry, and update attempt state). A modular monolith guarantees ACID transactions without distributed sagas while keeping each of the 16 modules independently maintainable.
- **How will it work?**  
  Cross-module calls pass through public Service interfaces and immutable DTOs/records rather than leaking internal repositories. Domain events (`ApplicationEventPublisher`) decouple secondary side effects such as audit logging and notifications from primary workflows.
- **Which Java concepts are involved?**  
  Interfaces, Encapsulation, Packages & Access Modifiers (`public`, package-private), Generics (`BaseService`, `PagedResponse<T>`), Java Records for DTOs.
- **Which modules depend on it?**  
  All 16 application modules.

---

### AD-02: Spring Boot 3.4.x + Java 21 LTS + Maven Stack
- **What is being implemented?**  
  Standardized Maven project configuration targeting Java 21 LTS, Spring Boot 3.4.x (`spring-boot-starter-parent`), PostgreSQL driver, Thymeleaf + Spring Security extras, Validation, and JUnit 5/Mockito testing.
- **Why is it required?**  
  Java 21 provides modern language features (`record`, sealed hierarchies, switch pattern matching, virtual threads if needed, `java.time`) with long-term support. Spring Boot 3.x standardizes dependency versions via its BOM, eliminating version conflicts.
- **How will it work?**  
  `pom.xml` inherits from `spring-boot-starter-parent` and declares only the required starters plus a lightweight PDF export library (e.g., OpenPDF) for institutional reports and admit/result exports. Maven Wrapper (`mvnw` / `mvnw.cmd`) ensures reproducible builds even when global Maven is absent.
- **Which Java concepts are involved?**  
  Java 21 LTS runtime, `java.time` API, Collections, Exception Handling, Concurrency primitives.
- **Which modules depend on it?**  
  Entire project build, runtime, and test suite.

---

### AD-03: Session-Based Spring Security with RBAC & Ownership Guards
- **What is being implemented?**  
  Stateful server-side HTTP session authentication via Spring Security (`SecurityFilterChain`), BCrypt password hashing, role-based route protection (`ADMIN`, `FACULTY`, `STUDENT`), method-level `@PreAuthorize` checks, and concurrent session tracking.
- **Why is it required?**  
  ExamSphere is a server-rendered Thymeleaf web application. Stateful sessions with CSRF protection, HTTP-only/SameSite cookies, and `SessionRegistry` allow immediate invalidation of duplicate student logins—something stateless JWTs cannot revoke cleanly without a stateful blacklist anyway.
- **How will it work?**  
  1. `CustomUserDetailsService` loads `User` and maps `Role` enum to `GrantedAuthority` (`ROLE_ADMIN`, `ROLE_FACULTY`, `ROLE_STUDENT`).
  2. `RoleBasedAuthenticationSuccessHandler` routes authenticated users to `/admin/dashboard`, `/faculty/dashboard`, or `/student/dashboard`.
  3. Ownership guards (e.g., `FacultyAccessGuard` verifying `FacultyAssignment` for a subject, `AttemptOwnershipGuard` verifying `attempt.student == currentUser`) prevent horizontal privilege escalation.
  4. `SessionRegistry` + `ExamSessionGuard` detect concurrent logins during active examinations.
- **Which Java concepts are involved?**  
  Enums (`Role`, `AccountStatus`), Interfaces (`UserDetails`, `AuthenticationSuccessHandler`), Exception Handling (`AccessDeniedException`, custom `UnauthorizedAccessException`), Collections (`Set<GrantedAuthority>`).
- **Which modules depend on it?**  
  Authentication & Authorization, User Management, Examination Execution Engine, Examination Security, Audit Logs, and all role-specific controllers.

---

### AD-04: JPA / Hibernate Persistence Layer (Zero Manual SQL)
- **What is being implemented?**  
  Pure ORM persistence using JPA `@Entity` mappings, Hibernate 6, Spring Data JPA `JpaRepository<T, ID>`, derived query methods, `@EntityGraph`, JPA Auditing (`@CreatedDate`, `@LastModifiedDate`), and JPQL only where multi-entity projections or aggregations require it.
- **Why is it required?**  
  Meets the strict project constraint against manual SQL/JDBC while still demonstrating JDBC concepts (connection pooling via HikariCP, prepared statements, transaction isolation, and optimistic locking) through the Hibernate/Spring Data JPA abstraction.
- **How will it work?**  
  - Base `AuditableEntity` (`@MappedSuperclass`) supplies `id`, `createdAt`, `updatedAt`, and `@Version` for optimistic concurrency control.
  - Repositories define typed derived queries (e.g., `findBySubjectIdAndQuestionType(...)`) and JPQL `@Query` with DTO constructor expressions where needed.
  - `@Transactional` boundaries live strictly on Service classes.
- **Which Java concepts are involved?**  
  Abstract Classes (`AuditableEntity`), Generics (`JpaRepository<T, ID>`), Annotations, `java.time.Instant` / `LocalDateTime`, Collections (`List`, `Set`, `Page`).
- **Which modules depend on it?**  
  All data-backed modules (Modules 1–16).

---

### AD-05: Polymorphic Question & Evaluation Architecture
- **What is being implemented?**  
  An abstract `Question` entity hierarchy (`McqQuestion`, `DescriptiveQuestion`, and future `ProgrammingQuestion`) paired with a polymorphic `EvaluationStrategy<Q extends Question>` interface.
- **Why is it required?**  
  MCQ questions are auto-graded against selected options, Descriptive questions require faculty rubric-based manual grading, and future Programming questions will invoke an execution sandbox. Hardcoding `if (type == MCQ) ... else if (type == DESCRIPTIVE)` across controllers and services violates Open/Closed Principle and duplicates logic.
- **How will it work?**  
  - JPA `@Inheritance(strategy = InheritanceType.JOINED)` maps shared question attributes in `questions` and subtype-specific fields in `mcq_questions` / `descriptive_questions`.
  - `EvaluationStrategy` implementations (`McqEvaluationStrategy`, `DescriptiveEvaluationStrategy`) are registered in a Spring-injected map keyed by `QuestionType` enum (`Map<QuestionType, EvaluationStrategy<?>>`), allowing `EvaluationService` to dispatch polymorphically.
  - Method overloading in `EvaluationService` supports evaluating a single `StudentAnswer` or batch-evaluating an entire `ExamAttempt`.
- **Which Java concepts are involved?**  
  Abstraction, Abstract Classes, Inheritance, Polymorphism, Method Overriding, Method Overloading, Generics, Interfaces, Enums, Stream API.
- **Which modules depend on it?**  
  Question Bank, Question Paper Builder, Examination Execution Engine, Evaluation, Result Management, Analytics & Reports.

---

### AD-06: Concurrency-Safe Examination Execution & Auto-Save Engine
- **What is being implemented?**  
  A stateful `ExamExecutionEngine` managing exam attempt lifecycle (`NOT_STARTED -> IN_PROGRESS -> SUBMITTED / AUTO_SUBMITTED / TERMINATED`), idempotent answer auto-saving, server-authoritative timers, and recovery across network interruptions.
- **Why is it required?**  
  Multiple concurrent students submit answers simultaneously, double-click submit buttons, or reconnect after brief network drops. Relying on client-side timers or non-atomic saves causes lost answers, race conditions, or post-deadline submissions.
- **How will it work?**  
  1. Server calculates `expiresAt = min(attempt.startedAt + exam.duration, exam.windowEnd)` using `java.time.Instant` (server clock is authoritative).
  2. Answer saves acquire per-attempt coordination (in-memory striped lock / `ConcurrentHashMap<Long, ReentrantLock>` + JPA `@Version` optimistic locking) so rapid auto-saves and final submission never corrupt attempt state.
  3. A Spring `@Scheduled` background worker (`ExamTimeoutMonitorTask`) periodically closes expired `IN_PROGRESS` attempts using a dedicated thread pool (`ThreadPoolTaskScheduler`), triggering automatic MCQ evaluation.
  4. On reconnect, the client fetches the latest persisted `ExamAttemptStateDto` so all saved answers and remaining server seconds are restored cleanly.
- **Which Java concepts are involved?**  
  Multithreading, Synchronization (`ReentrantLock` / `synchronized` on striped attempt monitors), Concurrency Management (`ConcurrentHashMap`, `ThreadPoolTaskScheduler`), `java.time` (`Instant`, `Duration`), Exception Handling (`AttemptExpiredException`, `ConcurrentAttemptException`).
- **Which modules depend on it?**  
  Examination Execution Engine, Examination Security, Evaluation, Result Management, Audit Logs.

---

### AD-07: Dedicated `ExamSecurityEngine` & Heuristic Policy Pipeline
- **What is being implemented?**  
  A dedicated `ExamSecurityEngine` service that ingests client telemetry events and server-observed signals (IP change, concurrent session, rapid answering velocity, heartbeat gaps), persists timestamped `SecurityEvent` records, evaluates configurable `SecurityPolicy` rules, and escalates via warnings or automatic submission.
- **Why is it required?**  
  Centralizing security telemetry decouples exam delivery from proctoring policy rules and prevents false-positive automatic lockouts on single transient glitches (e.g., a 2-second Wi-Fi drop or OS notification focus blip).
- **How will it work?**  
  - Client JS listens for `visibilitychange`, `window.blur`, `fullscreenchange`, `copy`/`paste`, and devtools-heuristic resize/shortcut signals, posting batched JSON payloads to `/api/student/exam-attempts/{attemptId}/security-events`.
  - Server enriches each event with `Instant.now()`, `remoteAddr` (detecting IP changes relative to `attempt.initialIpAddress`), and session ID.
  - `ExamSecurityEngine` processes events asynchronously (`@Async` with bounded `ThreadPoolTaskExecutor`) or within a serialized policy evaluator, computing weighted violation points against the exam/institution `SecurityPolicy`.
  - Network heartbeat gaps (`HEARTBEAT_MISSED`) are logged as `NETWORK_INTERRUPTION` (non-punitive by default) and trigger state recovery rather than immediate termination.
  - Crossing `warningThreshold` emits a warning notification/response flag; crossing `autoSubmitThreshold` invokes `ExamExecutionEngine.autoSubmitAttempt(...)`.
- **Which Java concepts are involved?**  
  Multithreading (`@Async`, `Executor`), Synchronization, Enums (`SecurityEventType`, `SeverityLevel`, `PolicyAction`), Interfaces (`ViolationRule`), Lambda Expressions & Stream API (policy rule aggregation), `java.time.Instant`.
- **Which modules depend on it?**  
  Examination Security, Examination Execution Engine, Faculty Live Monitoring, Audit Logs, Notifications.

---

### AD-08: Thymeleaf Server-Side Rendering + Minimal Progressive JS
- **What is being implemented?**  
  Thymeleaf templates organized by role (`admin/`, `faculty/`, `student/`, `auth/`, `shared/`) using shared layout fragments, paired with minimal vanilla JavaScript reserved strictly for interactive exam execution (countdown timer, debounced auto-save, fullscreen/telemetry signals, and live monitoring polling).
- **Why is it required?**  
  Avoids SPA build toolchains (Node/Webpack/React) so Java remains the primary language while still providing a responsive exam-taking experience.
- **How will it work?**  
  Standard CRUD pages use classic Spring MVC form POSTs with `@Valid` bean validation and PRG (Post-Redirect-Get). The active exam page uses Thymeleaf for initial question rendering and minimal vanilla JS (`fetch` with CSRF token header) for answer auto-save and security telemetry.
- **Which Java concepts are involved?**  
  Spring MVC Controllers, Bean Validation (`@NotBlank`, `@Min`, `@Max`, custom validators), DTOs/Records.
- **Which modules depend on it?**  
  All UI-facing modules.

---

### AD-09: File Handling & Institutional Export Subsystem
- **What is being implemented?**  
  Pure Java NIO.2 (`java.nio.file.Path`, `Files`) file management for question attachments/CSV bulk imports and report generation (CSV and PDF scorecards/institutional summaries).
- **Why is it required?**  
  Satisfies real-world academic workflows (exporting grade sheets, importing question banks, storing descriptive prompt attachments) while meaningfully exercising Java File I/O and Stream APIs.
- **How will it work?**  
  `FileStorageService` validates MIME types/extensions, normalizes paths to prevent path traversal, and stores uploads in a configurable root directory. `ReportExportService` streams formatted CSV via `BufferedWriter` and PDF via OpenPDF `ByteArrayOutputStream`.
- **Which Java concepts are involved?**  
  File Handling (`Path`, `Files`, `BufferedReader`, `BufferedWriter`, `InputStream`/`OutputStream`, try-with-resources), Exception Handling (`StorageException`), Stream API.
- **Which modules depend on it?**  
  Question Bank, Analytics and Reports, Result Management.

---

## 3. System-Level Architecture Diagram

```mermaid
flowchart TD
    Browser["Web Browser (Thymeleaf HTML5 / CSS3 / Minimal JS)"]
    FilterChain["Spring Security Filter Chain (Session Auth, CSRF, RBAC, SessionRegistry)"]

    subgraph Controllers["Presentation Layer (Spring MVC + REST Telemetry Endpoints)"]
        AdminCtrl["Admin Controllers"]
        FacultyCtrl["Faculty Controllers"]
        StudentCtrl["Student Controllers"]
        ExamApiCtrl["Exam Execution & Telemetry Endpoints"]
    end

    subgraph CoreServices["Modular Service Layer (Business Logic, @Transactional, @PreAuthorize)"]
        AuthSvc["Auth & User Management"]
        AcadSvc["Academic, Enrollment & Faculty Assignment"]
        QBankSvc["Question Bank & Paper Builder"]
        ExamMgmtSvc["Exam Scheduling & Publishing"]
        ExecEngine["ExamExecutionEngine (Timer, Auto-Save, Recovery)"]
        SecEngine["ExamSecurityEngine (Telemetry, Policy Evaluator)"]
        EvalSvc["Evaluation & Result Service"]
        SupportSvc["Notifications, Reports & Audit Logs"]
    end

    subgraph Concurrency["Concurrency & Background Workers"]
        Scheduler["ThreadPoolTaskScheduler (Auto-Submit Expired Attempts)"]
        AsyncPool["ThreadPoolTaskExecutor (Async Security & Audit Logging)"]
    end

    subgraph Persistence["Persistence Layer (Zero Manual SQL)"]
        Repos["Spring Data JPA Repositories (Derived Queries + JPQL)"]
        Hibernate["Hibernate ORM 6 + HikariCP (JDBC Pool)"]
        DB[("PostgreSQL Database")]
    end

    FileSys[("Local File Storage (Uploads / Exports)")]

    Browser --> FilterChain
    FilterChain --> Controllers
    Controllers --> CoreServices
    ExamApiCtrl --> ExecEngine
    ExamApiCtrl --> SecEngine
    SecEngine -->|Threshold Reached| ExecEngine
    ExecEngine -->|Auto-Eval MCQ| EvalSvc
    Scheduler --> ExecEngine
    SecEngine --> AsyncPool
    SupportSvc --> AsyncPool
    CoreServices --> Repos
    Repos --> Hibernate
    Hibernate --> DB
    QBankSvc --> FileSys
    SupportSvc --> FileSys
```

---

## 4. Recommended Java, Spring Boot & Maven Configuration

### Version Baseline
- **Java:** `21` (LTS — verified installed locally: `21.0.8`)
- **Spring Boot:** `3.4.5` (current 3.4.x maintenance line; inherits Spring Framework 6.2.x, Spring Security 6.4.x, Hibernate ORM 6.6.x, JUnit 5.11.x, Mockito 5.14.x, HikariCP)
- **Build Tool:** Maven `3.9.x` via **Maven Wrapper (`mvnw`)** committed to the repository so builds work without global `mvn` installation.

### Approved Maven Dependencies (`pom.xml` Blueprint)
| GroupId : ArtifactId | Scope | Purpose |
| :--- | :--- | :--- |
| `org.springframework.boot:spring-boot-starter-parent` | Parent | BOM dependency alignment & Java 21 compiler config |
| `org.springframework.boot:spring-boot-starter-web` | compile | Spring MVC, embedded Tomcat, Jackson JSON |
| `org.springframework.boot:spring-boot-starter-thymeleaf` | compile | Server-side HTML5 view rendering |
| `org.thymeleaf.extras:thymeleaf-extras-springsecurity6` | compile | `sec:authorize` tags in Thymeleaf views |
| `org.springframework.boot:spring-boot-starter-security` | compile | Authentication, RBAC, CSRF, session management |
| `org.springframework.boot:spring-boot-starter-data-jpa` | compile | Hibernate ORM, Spring Data JPA, HikariCP |
| `org.springframework.boot:spring-boot-starter-validation` | compile | Jakarta Bean Validation (`@Valid`, constraints) |
| `org.postgresql:postgresql` | runtime | PostgreSQL JDBC driver (used exclusively by Hibernate/HikariCP) |
| `com.github.librepdf:openpdf` | compile | Lightweight pure-Java PDF export for results & institutional reports |
| `org.springframework.boot:spring-boot-devtools` | runtime (optional) | Fast local template/class reload during development |
| `org.springframework.boot:spring-boot-starter-test` | test | JUnit 5, Mockito, AssertJ, Spring Test, MockMvc |
| `org.springframework.security:spring-security-test` | test | `@WithMockUser`, `SecurityMockMvcRequestPostProcessors` |
| `org.testcontainers:junit-jupiter` | test | Real PostgreSQL integration tests in Docker |
| `org.testcontainers:postgresql` | test | PostgreSQL Testcontainer module |

> **Dependency Discipline:** No Lombok (explicit constructors/getters/records keep OOP concepts visible and debuggable for an engineering OEE), no Node/npm toolchain, no MyBatis/jOOQ/raw JDBC helpers.

---

## 5. Complete Package & Directory Structure

```text
examsphere/
├── pom.xml
├── mvnw / mvnw.cmd
├── .gitignore
├── README.md
├── docs/
│   ├── 01-architecture-and-stack.md
│   ├── 02-domain-model-and-database-plan.md
│   ├── 03-roadmap-and-testing-strategy.md
│   └── 04-java-concepts-matrix.md
└── src/
    ├── main/
    │   ├── java/com/examsphere/
    │   │   ├── ExamSphereApplication.java
    │   │   ├── common/
    │   │   │   ├── entity/            # AuditableEntity (@MappedSuperclass)
    │   │   │   ├── dto/               # PagedResponse<T>, ApiResponse<T>
    │   │   │   ├── exception/         # BaseDomainException, GlobalExceptionHandler, specific exceptions
    │   │   │   ├── service/           # BaseService<T, ID>, FileStorageService
    │   │   │   └── validation/        # Custom Bean Validation annotations & validators
    │   │   ├── config/                # AsyncConfig, SchedulerConfig, JpaAuditingConfig, WebMvcConfig
    │   │   ├── security/              # SecurityConfig, CustomUserDetails, SuccessHandler, AccessGuards
    │   │   └── modules/
    │   │       ├── auth/              # Login, logout, password change, session tracking
    │   │       ├── user/              # User, AdminProfile, FacultyProfile, StudentProfile
    │   │       ├── academic/          # Department, Course, Semester, Section, Subject
    │   │       ├── enrollment/        # StudentEnrollment
    │   │       ├── assignment/        # FacultyAssignment
    │   │       ├── questionbank/      # Question, McqQuestion, DescriptiveQuestion, QuestionOption
    │   │       ├── paperbuilder/      # QuestionPaper, QuestionPaperItem
    │   │       ├── exam/              # Examination, ExamStatus, ExamSchedule
    │   │       ├── execution/         # ExamAttempt, StudentAnswer, ExamExecutionEngine, TimeoutTask
    │   │       ├── examsecurity/      # ExamSecurityEngine, SecurityPolicy, SecurityEvent, rules
    │   │       ├── evaluation/        # EvaluationStrategy, Mcq/DescriptiveEvaluationStrategy, EvaluationService
    │   │       ├── result/            # ExamResult, ResultPublicationService
    │   │       ├── notification/      # Notification, NotificationService
    │   │       ├── report/            # AnalyticsService, ReportExportService (PDF/CSV)
    │   │       ├── audit/             # AuditLog, AuditEventListener, AuditService
    │   │       └── support/           # SupportTicket, SupportReply, SupportService
    │   └── resources/
    │       ├── application.yml
    │       ├── application-dev.yml
    │       ├── application-test.yml
    │       ├── static/
    │       │   ├── css/               # main.css, dashboard.css, exam-runner.css
    │       │   └── js/                # exam-runner.js, exam-security-monitor.js, faculty-live-monitor.js
    │       └── templates/
    │           ├── layout/            # base.html, navbar.html, sidebar.html, fragments.html
    │           ├── auth/              # login.html, access-denied.html
    │           ├── admin/             # dashboard, users, academic, assignments, enrollments, policies, reports
    │           ├── faculty/           # dashboard, subjects, question-bank, papers, exams, live-monitor, evaluation
    │           ├── student/           # dashboard, schedule, exam-instructions, exam-attempt, results, support
    │           └── error/             # 403.html, 404.html, 500.html
    └── test/
        ├── java/com/examsphere/
        │   ├── unit/                  # Pure JUnit 5 + Mockito service, strategy, engine tests
        │   ├── web/                   # @WebMvcTest controller + Spring Security RBAC tests
        │   └── integration/           # @DataJpaTest + @SpringBootTest end-to-end tests
        └── resources/
            └── application-test.yml
```

Each module under `com.examsphere.modules.<name>` follows a uniform internal sub-layout when needed:
`controller/`, `service/`, `repository/`, `entity/`, `dto/`, `enums/`.
