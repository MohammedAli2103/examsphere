# ExamSphere — Phased Development Roadmap & Testing Strategy

---

## 1. Development Roadmap & Module Dependencies

Following the rule **UNDERSTAND -> DESIGN -> IMPLEMENT -> TEST -> VERIFY -> DOCUMENT**, ExamSphere will be built incrementally across 8 verified phases. No phase starts until the previous phase compiles, passes all automated tests, and passes manual verification.

### Phase Dependency Flow

```mermaid
flowchart LR
    P1["Phase 1: Architecture & Initialization Plan"] --> P2["Phase 2: Maven Skeleton, Config & Base Abstractions"]
    P2 --> P3["Phase 3: Auth, RBAC, Users & Audit Core"]
    P3 --> P4["Phase 4: Academic Hierarchy, Assignments & Enrollments"]
    P4 --> P5["Phase 5: Question Bank, Paper Builder & Exam Scheduling"]
    P5 --> P6["Phase 6: Exam Execution Engine & ExamSecurityEngine"]
    P6 --> P7["Phase 7: Evaluation Strategies, Results & Notifications"]
    P7 --> P8["Phase 8: Analytics, PDF/CSV Reports, Support & Hardening"]
```

### Detailed Phase Plan

| Phase | Scope & Modules | Dependencies | Verification / Exit Criteria |
| :--- | :--- | :--- | :--- |
| **Phase 1** *(Current)* | Project architecture, `pom.xml` plan, package layout, OOP model, JPA ERD, roadmap, test strategy, Java matrix | None | All Phase 1 architecture documents reviewed & approved |
| **Phase 2** | Maven Wrapper + `pom.xml`, `application*.yml`, `AuditableEntity`, `BaseDomainException`, `GlobalExceptionHandler`, `SecurityConfig` skeleton, PostgreSQL connection & health check, base Thymeleaf layout | Phase 1 | App boots cleanly against PostgreSQL; `/login` & `/error` render; smoke tests pass |
| **Phase 3** | Authentication & Authorization, User Management (Admin creates Faculty/Student accounts, profiles, activation/lock), Role dashboards, Audit Logs | Phase 2 | BCrypt login works; role routing works; non-admins blocked from `/admin/**` (403); AuditLog persists; `@WebMvcTest` & service unit tests pass |
| **Phase 4** | Academic Management (Departments, Courses, Semesters, Sections, Subjects), Faculty Assignments, Student Enrollments | Phase 3 | Admin manages full institutional hierarchy; Faculty sees *only* assigned subjects/students; Student sees *only* enrolled subjects |
| **Phase 5** | Question Bank (`Question`, `McqQuestion`, `DescriptiveQuestion`, CSV/attachment handling), Question Paper Builder, Examination Management (schedule & direct faculty publish) | Phase 4 | Faculty creates/edits MCQs & Descriptive questions only for assigned subjects; papers total marks validated; published exams appear on enrolled students' schedule |
| **Phase 6** | Examination Execution Engine (attempt lifecycle, server timer, auto-save, network recovery, timeout scheduler) + `ExamSecurityEngine` (telemetry ingestion, IP/session checks, configurable warnings & auto-submit) + Faculty Live Monitoring | Phase 5 | Concurrent auto-saves safe under load; expired attempts auto-submitted by scheduler; security thresholds trigger warning & auto-submit; network drop preserves answers |
| **Phase 7** | Polymorphic `EvaluationStrategy` (auto MCQ + manual Descriptive rubric evaluation), Result Management (faculty direct publish, student scorecard, performance summary), Notifications | Phase 6 | MCQ auto-graded accurately; descriptive grading bounds enforced; students never see unpublished results or answer keys |
| **Phase 8** | Analytics & Reports (PDF/CSV exports via OpenPDF & NIO.2), Help & Support Ticketing, full integration test suite, documentation sync & final review | Phase 7 | Full test suite green; CSV/PDF exports verified; security audit & negative RBAC test suite passes |

---

## 2. Comprehensive Testing Strategy

Every module must ship with automated tests covering unit behavior, security boundaries, and JPA persistence without manual SQL.

### Test Pyramid & Tooling

1. **Unit Tests (`src/test/java/com/examsphere/unit/**`)**
   - **Tools:** JUnit 5 (`@Test`, `@ParameterizedTest`, `@Nested`), Mockito (`@ExtendWith(MockitoExtension.class)`), AssertJ.
   - **Targets:**
     - `McqEvaluationStrategy` & `DescriptiveEvaluationStrategy` (single/multi-choice scoring, negative marking, out-of-bounds mark rejection).
     - `ExamSecurityEngine` (weighted violation scoring, threshold escalation, non-punitive network interruption handling, IP change logging).
     - `ExamExecutionEngine` (deadline enforcement, duplicate attempt rejection, idempotent submission).
     - `Question` polymorphic validation (`validateStructure()`), `ExamState` transitions.
     - `ReportExportService` (CSV formatting & PDF byte output generation).

2. **Web & Security Slice Tests (`src/test/java/com/examsphere/web/**`)**
   - **Tools:** `@WebMvcTest`, `MockMvc`, `spring-security-test` (`@WithMockUser`, `csrf()`).
   - **Targets (Negative & Positive Authorization Matrix):**
     - Unauthenticated requests redirect to `/login` or return `401`.
     - Student attempting `/admin/**` or `/faculty/**` receives `403 Forbidden`.
     - Faculty attempting to access an unassigned subject's question bank or another faculty's exam receives `403 Forbidden`.
     - Student attempting to fetch another student's `ExamAttempt` or unpublished `ExamResult` / answer key receives `403 Forbidden`.
     - Bean Validation checks (`@Valid`) reject malformed inputs cleanly with field errors.

3. **Persistence & JPA Query Tests (`src/test/java/com/examsphere/integration/**`)**
   - **Tools:** `@DataJpaTest`, `@AutoConfigureTestDatabase(replace = NONE)`, **Testcontainers PostgreSQL** (real PostgreSQL dialect, constraints, and `JOINED` inheritance queries).
   - **Targets:**
     - Verify `JOINED` inheritance mapping (`Question`, `McqQuestion`, `DescriptiveQuestion`).
     - Verify unique constraints (`(examination_id, student_id)` on `ExamAttempt`, `(attempt_id, question_id)` on `StudentAnswer`).
     - Verify derived queries and JPQL `@Query` methods return accurate results without N+1 explosions.
     - Verify `@Version` optimistic locking throws `OptimisticLockingFailureException` on stale concurrent updates.

4. **Concurrency & End-to-End Integration Tests**
   - **Tools:** `@SpringBootTest`, `ExecutorService`, `CountDownLatch`, `CompletableFuture`.
   - **Targets:**
     - Concurrent auto-save + manual submit race on the same `ExamAttempt` verifies exactly one terminal state and zero lost answers.
     - `ExamTimeoutMonitorTask` automatically transitions overdue `IN_PROGRESS` attempts to `AUTO_SUBMITTED` and triggers MCQ evaluation.

### Coverage & Quality Gates per Phase
- **Build Gate:** `mvnw test` must pass with **0 failures, 0 skipped tests**.
- **Security Gate:** Every new controller endpoint must have at least one negative authorization test (`403` for unauthorized role/owner).
- **Regression Gate:** Previous phase tests run on every subsequent phase before sign-off.
