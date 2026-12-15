package com.workpulse.erp.leave.repository;

import com.workpulse.erp.leave.entity.HolidayCalendar;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface HolidayCalendarRepository extends JpaRepository<HolidayCalendar, Long> {
    boolean existsByHolidayDate(LocalDate holidayDate);
    List<HolidayCalendar> findByHolidayDateBetween(LocalDate startDate, LocalDate endDate);
}
