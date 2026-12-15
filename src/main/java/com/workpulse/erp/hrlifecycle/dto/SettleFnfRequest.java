package com.workpulse.erp.hrlifecycle.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SettleFnfRequest(
        @NotNull @PositiveOrZero BigDecimal fnfAmount,
        @Size(max = 500) String remarks
) {
}
