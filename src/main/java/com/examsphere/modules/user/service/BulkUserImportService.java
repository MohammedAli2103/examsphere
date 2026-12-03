package com.examsphere.modules.user.service;

import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.user.dto.CreateUserRequest;
import com.examsphere.modules.user.enums.Role;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Bulk CSV registration service for Student and Faculty accounts using Java I/O streams.
 * Expected CSV columns: username,email,fullName,password,institutionalCode,designationOrYear
 */
@Service
public class BulkUserImportService {

    public record BulkImportReport(int createdCount, int skippedCount, List<String> errors) {
    }

    private final UserService userService;

    public BulkUserImportService(UserService userService) {
        this.userService = userService;
    }

    public BulkImportReport importUsers(MultipartFile file, Role targetRole) {
        if (file == null || file.isEmpty()) {
            throw new ValidationException("CSV file must not be empty.");
        }
        if (targetRole == Role.ADMIN) {
            throw new ValidationException("Bulk CSV import is restricted to FACULTY and STUDENT accounts.");
        }

        int created = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int rowNum = 0;
            while ((line = reader.readLine()) != null) {
                rowNum++;
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (rowNum == 1 && trimmed.toLowerCase().startsWith("username,")) {
                    continue;
                }
                String[] cols = trimmed.split(",", -1);
                if (cols.length < 5) {
                    skipped++;
                    errors.add("Row " + rowNum + ": expected at least 5 comma-separated fields.");
                    continue;
                }
                try {
                    String username = cols[0].trim();
                    String email = cols[1].trim();
                    String fullName = cols[2].trim();
                    String password = cols[3].trim();
                    String code = cols[4].trim();
                    String extra = cols.length > 5 ? cols[5].trim() : "";

                    Integer admissionYear = (targetRole == Role.STUDENT && !extra.isBlank())
                            ? Integer.parseInt(extra) : null;
                    String designation = (targetRole == Role.FACULTY && !extra.isBlank()) ? extra : null;

                    userService.createUser(new CreateUserRequest(
                            username, email, fullName, password, targetRole,
                            code, designation, admissionYear, null, null, null, null
                    ));
                    created++;
                } catch (Exception ex) {
                    skipped++;
                    errors.add("Row " + rowNum + ": " + ex.getMessage());
                }
            }
        } catch (IOException ex) {
            throw new ValidationException("Failed to read CSV upload: " + ex.getMessage());
        }

        return new BulkImportReport(created, skipped, errors);
    }
}
