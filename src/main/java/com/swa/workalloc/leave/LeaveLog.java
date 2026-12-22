package com.swa.workalloc.leave;

import com.swa.workalloc.employee.Availability;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "leave_log")
@Getter
@Setter
@NoArgsConstructor
public class LeaveLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long organizationId;
    private Long employeeId;

    @Enumerated(EnumType.STRING)
    private Availability newStatus;

    private Long changedBy;
    private Instant changedAt;
}
