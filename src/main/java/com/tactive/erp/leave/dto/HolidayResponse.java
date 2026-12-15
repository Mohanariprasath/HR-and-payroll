package com.tactive.erp.leave.dto;

import com.tactive.erp.leave.entity.HolidayCalendar;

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
