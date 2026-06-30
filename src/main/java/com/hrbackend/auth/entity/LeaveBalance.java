package com.hrbackend.auth.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Tracks leave balance per employee per leave type.
 * Default allocation: CASUAL=12, SICK=10, EARNED=15 per year.
 */
@Entity
@Table(name = "leave_balances", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"employee_id", "leave_type", "year_value"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveBalance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @Column(name = "leave_type", nullable = false, length = 15)
    private LeaveType leaveType;

    @Column(name = "year_value", nullable = false)
    private Integer year;

    @Column(name = "total_allocated", nullable = false)
    private Integer totalAllocated;

    @Column(name = "total_used", nullable = false)
    @Builder.Default
    private Integer totalUsed = 0;

    /**
     * Get remaining balance.
     */
    public Integer getRemaining() {
        return totalAllocated - totalUsed;
    }
}
