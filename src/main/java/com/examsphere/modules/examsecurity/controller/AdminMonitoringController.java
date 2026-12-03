package com.examsphere.modules.examsecurity.controller;

import com.examsphere.modules.exam.repository.ExaminationRepository;
import com.examsphere.modules.examsecurity.repository.SecurityEventRepository;
import com.examsphere.modules.execution.enums.AttemptStatus;
import com.examsphere.modules.execution.repository.ExamAttemptRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/monitoring")
@PreAuthorize("hasRole('ADMIN')")
public class AdminMonitoringController {

    private final ExaminationRepository examinationRepository;
    private final ExamAttemptRepository attemptRepository;
    private final SecurityEventRepository eventRepository;

    public AdminMonitoringController(ExaminationRepository examinationRepository,
                                     ExamAttemptRepository attemptRepository,
                                     SecurityEventRepository eventRepository) {
        this.examinationRepository = examinationRepository;
        this.attemptRepository = attemptRepository;
        this.eventRepository = eventRepository;
    }

    @GetMapping
    public String adminMonitoring(Model model) {
        model.addAttribute("exams", examinationRepository.findAllByOrderByWindowStartDesc());
        model.addAttribute("inProgressCount", attemptRepository.countByStatus(AttemptStatus.IN_PROGRESS));
        model.addAttribute("terminatedCount", attemptRepository.countByStatus(AttemptStatus.TERMINATED_BY_POLICY));
        model.addAttribute("recentEvents", eventRepository.findTop50ByOrderByOccurredAtDesc());
        return "admin/monitoring";
    }
}
