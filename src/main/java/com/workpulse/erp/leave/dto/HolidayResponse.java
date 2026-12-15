package com.workpulse.erp.leave.dto;

import com.workpulse.erp.leave.entity.HolidayCalendar;

import java.time.LocalDate;

public record HolidayResponse(
        Long id,
        LocalDate holidayDate,
        String name
) {
    public static HolidayResponse from(HolidayCalendar holiday) {
        return new HolidayResponse(
                holiday.getId(),
                holiday.getHolidayDate(),
                holiday.getName()
        );
    }
}
