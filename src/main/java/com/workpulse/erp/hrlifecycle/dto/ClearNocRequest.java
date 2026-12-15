package com.workpulse.erp.hrlifecycle.dto;

import jakarta.validation.constraints.Size;

public record ClearNocRequest(
        @Size(max = 500) String remarks
) {
}
