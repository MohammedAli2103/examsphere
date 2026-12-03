package com.examsphere.modules.report.controller;

import com.examsphere.modules.assignment.service.FacultyAssignmentService;
import com.examsphere.modules.examsecurity.repository.SecurityEventRepository;
import com.examsphere.modules.report.service.AnalyticsService;
import com.examsphere.modules.report.service.ReportExportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
public class AdminReportController {

    private final AnalyticsService analyticsService;
    private final ReportExportService exportService;
    private final SecurityEventRepository eventRepository;
    private final FacultyAssignmentService assignmentService;

    public AdminReportController(AnalyticsService analyticsService,
                                 ReportExportService exportService,
                                 SecurityEventRepository eventRepository,
                                 FacultyAssignmentService assignmentService) {
        this.analyticsService = analyticsService;
        this.exportService = exportService;
        this.eventRepository = eventRepository;
        this.assignmentService = assignmentService;
    }

    @GetMapping
    public String reportsPage(Model model) {
        model.addAttribute("analytics", analyticsService.getInstitutionalAnalytics());
        return "admin/reports";
    }

    @GetMapping("/institutional/pdf")
    public ResponseEntity<byte[]> exportInstitutionalPdf() {
        byte[] pdf = exportService.generateInstitutionalSummaryPdf(analyticsService.getInstitutionalAnalytics());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=examsphere-institutional-report.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/security-incidents/csv")
    public ResponseEntity<byte[]> exportSecurityIncidentsCsv() {
        byte[] csv = exportService.generateSecurityIncidentsCsv(eventRepository.findTop50ByOrderByOccurredAtDesc());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=examsphere-security-incidents.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/faculty/csv")
    public ResponseEntity<byte[]> exportFacultyCsv() {
        byte[] csv = exportService.generateFacultyAssignmentsCsv(assignmentService.listAllAssignments());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=examsphere-faculty-report.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
