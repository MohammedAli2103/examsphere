package com.examsphere.modules.report.service;

import com.examsphere.modules.academic.repository.SubjectRepository;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.repository.ExaminationRepository;
import com.examsphere.modules.examsecurity.repository.SecurityEventRepository;
import com.examsphere.modules.execution.enums.AttemptStatus;
import com.examsphere.modules.execution.repository.ExamAttemptRepository;
import com.examsphere.modules.result.entity.ExamResult;
import com.examsphere.modules.result.repository.ExamResultRepository;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.modules.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    public record InstitutionalAnalytics(
            long totalStudents,
            long totalFaculty,
            long totalSubjects,
            long totalExaminations,
            long totalAttempts,
            long completedAttempts,
            BigDecimal averagePercentage,
            long securityIncidents
    ) {
    }

    public record ExamAnalytics(
            Long examId,
            String examTitle,
            String subjectCode,
            long submissions,
            long passedCount,
            BigDecimal passPercentage,
            BigDecimal averageMarks,
            BigDecimal highestMarks,
            BigDecimal lowestMarks
    ) {
    }

    public record StudentPerformanceSummary(
            List<String> strengths,
            List<String> needsAttention,
            Map<String, BigDecimal> subjectAverages
    ) {
    }

    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final ExaminationRepository examinationRepository;
    private final ExamAttemptRepository attemptRepository;
    private final ExamResultRepository resultRepository;
    private final SecurityEventRepository securityEventRepository;

    public AnalyticsService(UserRepository userRepository,
                            SubjectRepository subjectRepository,
                            ExaminationRepository examinationRepository,
                            ExamAttemptRepository attemptRepository,
                            ExamResultRepository resultRepository,
                            SecurityEventRepository securityEventRepository) {
        this.userRepository = userRepository;
        this.subjectRepository = subjectRepository;
        this.examinationRepository = examinationRepository;
        this.attemptRepository = attemptRepository;
        this.resultRepository = resultRepository;
        this.securityEventRepository = securityEventRepository;
    }

    @Transactional(readOnly = true)
    public InstitutionalAnalytics getInstitutionalAnalytics() {
        long students = userRepository.countByRole(Role.STUDENT);
        long faculty = userRepository.countByRole(Role.FACULTY);
        long subjects = subjectRepository.count();
        long exams = examinationRepository.count();
        long totalAttempts = attemptRepository.count();
        long inProgress = attemptRepository.countByStatus(AttemptStatus.IN_PROGRESS);
        long completed = Math.max(0L, totalAttempts - inProgress);

        List<ExamResult> published = resultRepository.findByPublishedTrueOrderByPublishedAtDesc();
        double avgPct = published.stream()
                .mapToDouble(r -> r.getPercentage().doubleValue())
                .average()
                .orElse(0.0);

        long incidents = securityEventRepository.countByWeightAppliedGreaterThan(0);

        return new InstitutionalAnalytics(
                students, faculty, subjects, exams, totalAttempts, completed,
                BigDecimal.valueOf(avgPct).setScale(2, RoundingMode.HALF_UP),
                incidents
        );
    }

    @Transactional(readOnly = true)
    public ExamAnalytics computeExamAnalytics(Examination exam) {
        List<ExamResult> results = resultRepository
                .findByAttemptExaminationIdOrderByTotalObtainedMarksDesc(exam.getId());
        if (results.isEmpty()) {
            return new ExamAnalytics(exam.getId(), exam.getTitle(), exam.getSubject().getCode(),
                    0, 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }

        DoubleSummaryStatistics stats = results.stream()
                .mapToDouble(r -> r.getTotalObtainedMarks().doubleValue())
                .summaryStatistics();

        long passed = results.stream().filter(ExamResult::isPassed).count();
        BigDecimal passPct = BigDecimal.valueOf(passed * 100.0 / results.size())
                .setScale(2, RoundingMode.HALF_UP);

        return new ExamAnalytics(
                exam.getId(),
                exam.getTitle(),
                exam.getSubject().getCode(),
                results.size(),
                passed,
                passPct,
                BigDecimal.valueOf(stats.getAverage()).setScale(2, RoundingMode.HALF_UP),
                BigDecimal.valueOf(stats.getMax()).setScale(2, RoundingMode.HALF_UP),
                BigDecimal.valueOf(stats.getMin()).setScale(2, RoundingMode.HALF_UP)
        );
    }

    public StudentPerformanceSummary summarizeStudentResults(List<ExamResult> results) {
        if (results.isEmpty()) {
            return new StudentPerformanceSummary(List.of(), List.of(), Map.of());
        }
        Map<String, BigDecimal> subjectAverages = results.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getAttempt().getExamination().getSubject().getCode()
                                + " - " + r.getAttempt().getExamination().getSubject().getName(),
                        Collectors.collectingAndThen(
                                Collectors.averagingDouble(r -> r.getPercentage().doubleValue()),
                                avg -> BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP)
                        )
                ));

        List<String> strengths = subjectAverages.entrySet().stream()
                .filter(e -> e.getValue().compareTo(BigDecimal.valueOf(75)) >= 0)
                .map(Map.Entry::getKey)
                .toList();

        List<String> needsAttention = subjectAverages.entrySet().stream()
                .filter(e -> e.getValue().compareTo(BigDecimal.valueOf(50)) < 0)
                .map(Map.Entry::getKey)
                .toList();

        return new StudentPerformanceSummary(strengths, needsAttention, subjectAverages);
    }
}
