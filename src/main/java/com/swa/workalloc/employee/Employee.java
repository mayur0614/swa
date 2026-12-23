package com.swa.workalloc.employee;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.Period;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "employee")
@Getter
@Setter
@NoArgsConstructor
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long organizationId;
    private Long accountId;
    private String fullName;
    private boolean canHeavy;
    private boolean canLight;
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    private Availability availability;

    @Enumerated(EnumType.STRING)
    private WorkState workState;

    /** Age in whole years, as of today. Recomputed on every read, never stored. */
    @Transient
    public int getAge() {
        return Period.between(dateOfBirth, LocalDate.now()).getYears();
    }
}
