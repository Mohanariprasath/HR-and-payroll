package com.tactive.erp.hr.dto;

import java.util.List;

public record AttendanceCsvImportResult(
        int totalRows,
        int importedCount,
        int skippedCount,
        List<String> errors
) {
}
