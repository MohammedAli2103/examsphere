# ExamSphere — Role User Guides

---

## 1. Administrator User Guide

1. **Sign In:** Log in at `/login` using the bootstrapped Administrator credentials (`EXAMSPHERE_ADMIN_USERNAME` / `EXAMSPHERE_ADMIN_PASSWORD`). You are routed to `/admin/dashboard`.
2. **User Management (`/admin/users`):**
   - Provision individual **Faculty**, **Student**, or **Admin** accounts.
   - Use **Bulk CSV Registration** (`username,email,fullName,password,institutionalCode,designationOrAdmissionYear`) to import cohorts.
   - Activate, deactivate, lock, or unlock accounts. (Self-lock/self-deactivation is blocked.)
3. **Academic Structure (`/admin/academic`):**
   - Create Departments -> Courses -> Semesters -> Sections -> Subjects.
   - Assign Students to Sections and Faculty to Departments.
4. **Faculty Assignments (`/admin/assignments`) & Student Enrollments (`/admin/enrollments`):**
   - Assign Faculty to `(Subject, Section)` pairs (validates matching semester).
   - Enroll individual students or entire sections into subjects.
5. **Security Policies (`/admin/policies`) & Monitoring (`/admin/monitoring`):**
   - Configure warning thresholds, auto-submit violation thresholds, fullscreen enforcement, clipboard/tab/focus tracking, rapid-answering interval, and heartbeat intervals.
   - Monitor active attempts, policy terminations, and institutional security telemetry.
6. **Reports & Audit Logs (`/admin/reports`, `/admin/audit`, `/admin/support`):**
   - Download Institutional Summary PDF, Security Incidents CSV, and Faculty Assignments CSV.
   - Search system audit trails, review login history, and respond to support tickets.

---

## 2. Faculty User Guide

1. **Sign In:** Log in at `/login` (demo account in `dev`: `faculty1` / `Faculty@2026`).
2. **Assigned Subjects & Students (`/faculty/assignments`):**
   - View only your assigned subjects, sections, and enrolled students.
3. **Question Bank (`/faculty/questions`):**
   - Create **Single-Choice MCQs**, **Multiple-Choice MCQs** (with optional negative & partial marking), and **Descriptive Questions** (with grading rubrics and optional word limits).
   - Upload optional attachments or bulk-import questions via CSV.
4. **Question Paper Builder (`/faculty/papers`):**
   - Create a draft paper for an assigned subject, add active questions, reorder items (`Up`/`Down`), customize per-item marks, and click **Finalize Paper** once total marks are verified.
5. **Examination Scheduling & Direct Publishing (`/faculty/exams`):**
   - Schedule an exam from a finalized paper, set start/end windows, duration, passing marks, eligibility (`ALL_ENROLLED` or `SECTION_ONLY`), and security policy.
   - Preview the paper and click **Publish Now** directly (no admin approval required).
6. **Live Monitoring (`/faculty/monitoring`):**
   - Track active candidates, remaining time, violation scores, warning counts, observed IPs, and timestamped security signals (auto-refreshing every 8 seconds).
7. **Evaluation, Result Publication & Reports (`/faculty/evaluations`, `/faculty/reports`):**
   - MCQs are auto-evaluated upon submission.
   - Grade descriptive responses against rubrics with marks validation (`0 <= marks <= maxMarks`) and remarks.
   - Click **Publish Results Directly** to release scorecards and notify students.
   - Export exam performance as **PDF** or **CSV**.

---

## 3. Student User Guide

1. **Sign In:** Log in at `/login` (demo account in `dev`: `student1` / `Student@2026`).
2. **Enrolled Subjects (`/student/subjects`):**
   - View your section, semester, enrolled subjects, and assigned faculty.
3. **Examinations (`/student/exams`):**
   - View eligible published exams, read instructions (`/student/exams/{id}/instructions`), and click **Start Examination Now** (or **Resume Examination** if recovering from a disconnect).
   - Inside the Exam Runner:
     - Monitor the server-authoritative countdown timer.
     - Navigate via **Previous / Next** or the **Question Palette** (green = answered, amber = marked for review).
     - Answers auto-save automatically; if connectivity drops momentarily, drafts buffer locally and re-sync without penalty.
     - Click **Submit Examination** when finished (or the server auto-submits automatically at deadline).
4. **Published Results & Analytics (`/student/results`):**
   - View published scorecards, percentage, grade, pass/fail status, subject-wise averages, strengths, and focus areas.
   - Download official PDF scorecards.
5. **Notifications & Support (`/notifications`, `/student/support`):**
   - Read exam/result alerts and raise categorized support tickets.
