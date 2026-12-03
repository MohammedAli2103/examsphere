package com.examsphere.modules.report.service;

import com.examsphere.common.exception.StorageException;
import com.examsphere.modules.assignment.entity.FacultyAssignment;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.examsecurity.entity.SecurityEvent;
import com.examsphere.modules.result.entity.ExamResult;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Generates structured PDF reports using OpenPDF and CSV reports using Java I/O streams.
 */
@Service
public class ReportExportService {

    private static final Font TITLE_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(15, 23, 42));
    private static final Font SUB_FONT = FontFactory.getFont(FontFactory.HELVETICA, 11, new Color(71, 85, 105));
    private static final Font HEADER_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
    private static final Font CELL_FONT = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);

    public byte[] generateStudentResultPdf(ExamResult result) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, out);
            doc.open();

            doc.add(new Paragraph("ExamSphere — Official Examination Scorecard", TITLE_FONT));
            doc.add(new Paragraph(" ", SUB_FONT));
            doc.add(new Paragraph("Candidate: " + result.getAttempt().getStudent().getUser().getFullName()
                    + " (" + result.getAttempt().getStudent().getRollNumber() + ")", CELL_FONT));
            doc.add(new Paragraph("Examination: " + result.getAttempt().getExamination().getTitle(), CELL_FONT));
            doc.add(new Paragraph("Subject: " + result.getAttempt().getExamination().getSubject().getCode()
                    + " - " + result.getAttempt().getExamination().getSubject().getName(), CELL_FONT));
            doc.add(new Paragraph("Published At (UTC): " + result.getPublishedAt(), SUB_FONT));
            doc.add(new Paragraph(" ", SUB_FONT));

            PdfPTable table = new PdfPTable(4);
            table.setWidthPercentage(100);
            addHeaderRow(table, List.of("Obtained Marks", "Maximum Marks", "Percentage", "Grade / Outcome"));
            addBodyRow(table, List.of(
                    result.getTotalObtainedMarks().toPlainString(),
                    result.getTotalMaxMarks().toPlainString(),
                    result.getPercentage().toPlainString() + "%",
                    result.getGrade() + " (" + (result.isPassed() ? "PASSED" : "FAILED") + ")"
            ));
            doc.add(table);
            doc.close();
            return out.toByteArray();
        } catch (DocumentException | IOException ex) {
            throw new StorageException("Failed to generate student result PDF.", ex);
        }
    }

    public byte[] generateExamPerformancePdf(Examination exam, List<ExamResult> results) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, out);
            doc.open();

            doc.add(new Paragraph("ExamSphere — Examination Performance Report", TITLE_FONT));
            doc.add(new Paragraph("Examination: " + exam.getTitle()
                    + " | Subject: " + exam.getSubject().getCode() + " - " + exam.getSubject().getName(), SUB_FONT));
            doc.add(new Paragraph("Total Marks: " + exam.getTotalMarks()
                    + " | Passing Marks: " + exam.getPassingMarks(), SUB_FONT));
            doc.add(new Paragraph(" ", SUB_FONT));

            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            addHeaderRow(table, List.of("Roll #", "Student Name", "Obtained", "Percentage", "Outcome"));
            for (ExamResult r : results) {
                addBodyRow(table, List.of(
                        r.getAttempt().getStudent().getRollNumber(),
                        r.getAttempt().getStudent().getUser().getFullName(),
                        r.getTotalObtainedMarks() + "/" + r.getTotalMaxMarks(),
                        r.getPercentage() + "%",
                        r.getGrade() + " - " + (r.isPassed() ? "PASS" : "FAIL")
                ));
            }
            doc.add(table);
            doc.close();
            return out.toByteArray();
        } catch (DocumentException | IOException ex) {
            throw new StorageException("Failed to generate exam performance PDF.", ex);
        }
    }

    public byte[] generateInstitutionalSummaryPdf(AnalyticsService.InstitutionalAnalytics stats) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, out);
            doc.open();

            doc.add(new Paragraph("ExamSphere — Institutional Analytics Report", TITLE_FONT));
            doc.add(new Paragraph("Summary of platform utilization, outcomes, and security events", SUB_FONT));
            doc.add(new Paragraph(" ", SUB_FONT));

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            addHeaderRow(table, List.of("Metric", "Observed Value"));
            addBodyRow(table, List.of("Total Students", String.valueOf(stats.totalStudents())));
            addBodyRow(table, List.of("Total Faculty", String.valueOf(stats.totalFaculty())));
            addBodyRow(table, List.of("Total Subjects", String.valueOf(stats.totalSubjects())));
            addBodyRow(table, List.of("Total Examinations", String.valueOf(stats.totalExaminations())));
            addBodyRow(table, List.of("Total / Completed Attempts", stats.totalAttempts() + " / " + stats.completedAttempts()));
            addBodyRow(table, List.of("Mean Published Percentage", stats.averagePercentage() + "%"));
            addBodyRow(table, List.of("Weighted Security Signals", String.valueOf(stats.securityIncidents())));

            doc.add(table);
            doc.close();
            return out.toByteArray();
        } catch (DocumentException | IOException ex) {
            throw new StorageException("Failed to generate institutional summary PDF.", ex);
        }
    }

    public byte[] generateExamPerformanceCsv(Examination exam, List<ExamResult> results) {
        return writeCsv(writer -> {
            writer.write("ExamTitle,SubjectCode,RollNumber,StudentName,ObtainedMarks,MaxMarks,Percentage,Grade,Outcome");
            writer.newLine();
            for (ExamResult r : results) {
                writer.write(String.join(",",
                        csvCell(exam.getTitle()),
                        csvCell(exam.getSubject().getCode()),
                        csvCell(r.getAttempt().getStudent().getRollNumber()),
                        csvCell(r.getAttempt().getStudent().getUser().getFullName()),
                        r.getTotalObtainedMarks().toPlainString(),
                        r.getTotalMaxMarks().toPlainString(),
                        r.getPercentage().toPlainString(),
                        csvCell(r.getGrade()),
                        r.isPassed() ? "PASSED" : "FAILED"
                ));
                writer.newLine();
            }
        });
    }

    public byte[] generateSecurityIncidentsCsv(List<SecurityEvent> events) {
        return writeCsv(writer -> {
            writer.write("OccurredAt,ExamTitle,RollNumber,EventType,Severity,Weight,ObservedIP,Details");
            writer.newLine();
            for (SecurityEvent ev : events) {
                writer.write(String.join(",",
                        csvCell(String.valueOf(ev.getOccurredAt())),
                        csvCell(ev.getAttempt().getExamination().getTitle()),
                        csvCell(ev.getAttempt().getStudent().getRollNumber()),
                        csvCell(ev.getEventType().name()),
                        csvCell(ev.getSeverity().name()),
                        String.valueOf(ev.getWeightApplied()),
                        csvCell(ev.getObservedIp()),
                        csvCell(ev.getDetails())
                ));
                writer.newLine();
            }
        });
    }

    public byte[] generateFacultyAssignmentsCsv(List<FacultyAssignment> assignments) {
        return writeCsv(writer -> {
            writer.write("EmployeeCode,FacultyName,SubjectCode,SubjectName,Section,Active");
            writer.newLine();
            for (FacultyAssignment a : assignments) {
                writer.write(String.join(",",
                        csvCell(a.getFaculty().getEmployeeCode()),
                        csvCell(a.getFaculty().getUser().getFullName()),
                        csvCell(a.getSubject().getCode()),
                        csvCell(a.getSubject().getName()),
                        csvCell(a.getSection().getName()),
                        String.valueOf(a.isActive())
                ));
                writer.newLine();
            }
        });
    }

    @FunctionalInterface
    private interface CsvWriterCallback {
        void writeRows(BufferedWriter writer) throws IOException;
    }

    private byte[] writeCsv(CsvWriterCallback callback) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8))) {
            callback.writeRows(writer);
            writer.flush();
            return out.toByteArray();
        } catch (IOException ex) {
            throw new StorageException("Failed to generate CSV report.", ex);
        }
    }

    private void addHeaderRow(PdfPTable table, List<String> headers) {
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, HEADER_FONT));
            cell.setBackgroundColor(new Color(30, 41, 59));
            cell.setPadding(7f);
            table.addCell(cell);
        }
    }

    private void addBodyRow(PdfPTable table, List<String> values) {
        for (String v : values) {
            PdfPCell cell = new PdfPCell(new Phrase(v == null ? "" : v, CELL_FONT));
            cell.setPadding(6f);
            table.addCell(cell);
        }
    }

    private String csvCell(String val) {
        if (val == null) {
            return "\"\"";
        }
        return "\"" + val.replace("\"", "\"\"") + "\"";
    }
}
