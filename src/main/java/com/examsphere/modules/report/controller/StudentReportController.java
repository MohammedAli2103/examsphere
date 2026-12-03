package com.examsphere.modules.report.controller;

import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.common.exception.UnauthorizedAccessException;
import com.examsphere.modules.report.service.ReportExportService;
import com.examsphere.modules.result.entity.ExamResult;
import com.examsphere.modules.result.repository.ExamResultRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/student/reports")
@PreAuthorize("hasRole('STUDENT')")
public class StudentReportController {

    private final ExamResultRepository resultRepository;
    private final ReportExportService exportService;

    public StudentReportController(ExamResultRepository resultRepository, ReportExportService exportService) {
        this.resultRepository = resultRepository;
        this.exportService = exportService;
    }

    @GetMapping("/result/{resultId}/pdf")
    public ResponseEntity<byte[]> downloadResultPdf(@PathVariable Long resultId, Authentication authentication) {
        ExamResult result = resultRepository.findById(resultId)
                .orElseThrow(() -> new ResourceNotFoundException("ExamResult", resultId));
        if (!result.getAttempt().getStudent().getUser().getUsername().equalsIgnoreCase(authentication.getName())) {
            throw new UnauthorizedAccessException("You cannot download another student's result scorecard.");
        }
        if (!result.isPublished()) {
            throw new UnauthorizedAccessException("Results for this examination are not published yet.");
        }
        byte[] pdf = exportService.generateStudentResultPdf(result);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=scorecard-" + resultId + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
