package com.examsphere.modules.report.controller;

import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.service.ExaminationService;
import com.examsphere.modules.report.service.AnalyticsService;
import com.examsphere.modules.report.service.ReportExportService;
import com.examsphere.modules.result.entity.ExamResult;
import com.examsphere.modules.result.repository.ExamResultRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/faculty/reports")
@PreAuthorize("hasRole('FACULTY')")
public class FacultyReportController {

    private final ExaminationService examinationService;
    private final AnalyticsService analyticsService;
    private final ReportExportService exportService;
    private final ExamResultRepository resultRepository;

    public FacultyReportController(ExaminationService examinationService,
                                   AnalyticsService analyticsService,
                                   ReportExportService exportService,
                                   ExamResultRepository resultRepository) {
        this.examinationService = examinationService;
        this.analyticsService = analyticsService;
        this.exportService = exportService;
        this.resultRepository = resultRepository;
    }

    @GetMapping
    public String reportsPage(Authentication authentication, Model model) {
        List<Examination> exams = examinationService.listFacultyExams(authentication.getName());
        List<AnalyticsService.ExamAnalytics> examAnalytics = exams.stream()
                .map(analyticsService::computeExamAnalytics)
                .toList();
        model.addAttribute("examAnalytics", examAnalytics);
        return "faculty/reports";
    }

    @GetMapping("/exam/{examId}/pdf")
    public ResponseEntity<byte[]> exportExamPdf(@PathVariable Long examId, Authentication authentication) {
        Examination exam = examinationService.getOwnedExam(authentication.getName(), examId);
        List<ExamResult> results = resultRepository.findByAttemptExaminationIdOrderByTotalObtainedMarksDesc(examId);
        byte[] pdf = exportService.generateExamPerformancePdf(exam, results);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=exam-" + examId + "-report.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/exam/{examId}/csv")
    public ResponseEntity<byte[]> exportExamCsv(@PathVariable Long examId, Authentication authentication) {
        Examination exam = examinationService.getOwnedExam(authentication.getName(), examId);
        List<ExamResult> results = resultRepository.findByAttemptExaminationIdOrderByTotalObtainedMarksDesc(examId);
        byte[] csv = exportService.generateExamPerformanceCsv(exam, results);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=exam-" + examId + "-report.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
