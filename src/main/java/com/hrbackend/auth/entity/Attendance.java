package com.hrbackend.auth.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Attendance entity for tracking employee clock-in/clock-out.
 * Each record = one work session per day.
 */
@Entity
@Table(name = "attendance", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"employee_id", "attendance_date"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate date;

    @Column(name = "clock_in", nullable = false)
    private LocalDateTime clockIn;

    @Column(name = "clock_out")
    private LocalDateTime clockOut;

    @Column(name = "total_hours")
    private Double totalHours;

    @Enumerated(EnumType.STRING)
    @Column(name = "attendance_status", nullable = false, length = 15)
    @Builder.Default
    private AttendanceStatus status = AttendanceStatus.CLOCKED_IN;

    @Column(name = "notes", length = 255)
    private String notes;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    /**
     * Calculate total working hours from clock-in to clock-out.
     */
    public void calculateTotalHours() {
        if (this.clockIn != null && this.clockOut != null) {
            Duration duration = Duration.between(this.clockIn, this.clockOut);
            // Round to 2 decimal places
            this.totalHours = Math.round(duration.toMinutes() / 60.0 * 100.0) / 100.0;
        }
    }
}
