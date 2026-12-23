package com.vinfast.domain.calendar;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "calendar_events")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalendarEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_code", nullable = false, unique = true, length = 50)
    private String eventCode;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 40)
    @Builder.Default
    private String type = "MAINTENANCE";

    @Column(nullable = false, length = 40)
    @Builder.Default
    private String status = "CONFIRMED";

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "start_time", length = 20)
    @Builder.Default
    private String startTime = "09:00 AM";

    @Column(name = "end_time", length = 20)
    @Builder.Default
    private String endTime = "05:00 PM";

    @Column(name = "vehicle_id")
    private Long vehicleId;

    @Column(name = "vehicle_name", length = 150)
    private String vehicleName;

    @Column(name = "customer_name", length = 150)
    private String customerName;

    @Column(name = "driver_name", length = 150)
    private String driverName;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(length = 20)
    @Builder.Default
    private String color = "#0055A5";

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
