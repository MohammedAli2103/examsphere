# ExamSphere — Testing & Verification Report and Known Limitations

---

## 1. Test Execution Summary

Executed command:
```powershell
.\mvnw.cmd test
```

| Test Suite | Type | Tests Run | Passed | Failed | Skipped | Focus Verified |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| `UserServiceTest` | Unit (JUnit 5 + Mockito) | 4 | 4 | 0 | 0 | BCrypt user creation, duplicate checks, password change, single-use reset tokens |
| `AcademicAndEnrollmentTest` | Unit (JUnit 5 + Mockito) | 4 | 4 | 0 | 0 | Duplicate department/enrollment prevention, semester validation, ownership guards |
| `QuestionBankAndExamTest` | Unit (JUnit 5 + Mockito) | 4 | 4 | 0 | 0 | Single/multi MCQ validation, rubric check, CSV import, paper marks & exam eligibility |
| `EvaluationStrategyTest` | Unit (JUnit 5) | 5 | 5 | 0 | 0 | Polymorphic MCQ exact/negative/partial grading, descriptive bounds, grade/pass calculation |
| `ExamSecurityEngineTest` | Unit (JUnit 5 + Mockito) | 2 | 2 | 0 | 0 | Policy threshold escalation to auto-submit, non-punitive heartbeat gap handling |
| `ExecutionAndConcurrencyTest` | Unit + Concurrency | 2 | 2 | 0 | 0 | Server deadline auto-submit, 8-thread concurrent save/submit serialization |
| `ReportExportServiceTest` | Unit (JUnit 5 + Mockito) | 2 | 2 | 0 | 0 | OpenPDF `%PDF` binary generation, CSV export, Stream API student analytics |
| `SecurityRbacWebTest` | Web Slice (`@WebMvcTest`) | 5 | 5 | 0 | 0 | Unauthenticated redirect, role URL boundaries (`403` cross-role), allowed dashboards |
| `SecurityNegativeWebTest` | Web Slice (`@WebMvcTest`) | 2 | 2 | 0 | 0 | Unpublished result denial (`403`), cross-student scorecard denial (`403`) |
| `PostgresIntegrationTest` | Integration (`@SpringBootTest` + Testcontainers) | 1 | 1 | 0 | 0 | Real PostgreSQL 16 persistence, JPA schema & BCrypt user creation |
| **Total** | | **31** | **31** | **0** | **0** | **0 failures, 0 errors, 0 skipped** |

---

## 2. Database & Runtime Verification Scope

- **Zero Manual SQL:** All persistence uses JPA entities, Spring Data JPA derived queries, `@EntityGraph`, and Hibernate ORM (`open-in-view: false`). No handwritten SQL migrations, native SQL queries, or raw JDBC operations exist.
- **PostgreSQL Verification Completed:** `PostgresIntegrationTest` passed against a live `postgres:16-alpine` Testcontainer, and `ExamSphereApplication` booted cleanly against `examsphere-postgres` on port `5432` with `AdminBootstrapRunner`, `DemoDataSeeder`, and `http://localhost:8085/login` verified returning HTTP `200`.
- **No H2 Substitution:** Per project rules, no H2 or in-memory SQL engine was added or substituted.

---

## 3. Known Technical Limitations & Future Enhancements

### Browser-Based Proctoring Limitations
- Ordinary browser JavaScript cannot block OS-level screenshots, hardware virtual machines, secondary monitors, external cameras, or native OS hotkeys.
- `ExamSecurityEngine` intentionally treats `visibilitychange`, `blur`, `fullscreenchange`, clipboard events, and developer-tools key shortcuts as **heuristic signals** combined with server-side IP/session/cadence checks under configurable policy thresholds.

### Future Enhancements (Post-Initial Release)
1. **Programming Examinations:** Extend abstract `Question` with a `ProgrammingQuestion` entity, integrate an isolated code-editor view, and add a sandboxed `CodeEvaluationStrategy` implementation.
2. **SMTP Email Dispatch for Password Recovery:** Integrate Spring Mail to dispatch password-reset links externally in `prod` (currently token issuance is stored securely via SHA-256 hash and surfaced in `dev` profile logs/flash).
3. **WebSocket / SSE Live Monitoring:** Upgrade the 8-second faculty live-monitoring poll (`live-monitor.js`) to Server-Sent Events if concurrent candidate counts exceed several hundred per room.
4. **Full Live PostgreSQL Verification:** Start Docker Desktop (`docker compose up -d postgres`) or install local PostgreSQL 16 and re-run `.\mvnw.cmd test` and `.\mvnw.cmd spring-boot:run`.
