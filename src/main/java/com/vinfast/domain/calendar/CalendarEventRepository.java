package com.vinfast.domain.calendar;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CalendarEventRepository extends JpaRepository<CalendarEvent, Long> {

    @Query("SELECT e FROM CalendarEvent e WHERE e.startDate <= :endDate AND e.endDate >= :startDate ORDER BY e.startDate ASC")
    List<CalendarEvent> findInRange(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    Optional<CalendarEvent> findByEventCode(String eventCode);
}
