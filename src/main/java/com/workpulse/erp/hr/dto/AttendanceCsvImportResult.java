package com.workpulse.erp.hr.dto;

import java.util.List;

/**
 * Summary response returned after bulk-importing an attendance CSV file.
 */
public record AttendanceCsvImportResult(
        int totalRows,
        int importedCount,
        int skippedCount,
        List<String> errors
) {
}
