package com.swa.workalloc.employee;

import com.swa.workalloc.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
@Tag(name = "User: Profile")
public class EmployeeUserController {

    private final EmployeeService employeeService;

    public EmployeeUserController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping("/me")
    @Operation(summary = "Own profile: name, age, availability, queue place")
    public UserProfileResponse me() {
        CurrentUser user = CurrentUser.get();
        return employeeService.ownProfile(user.organizationId(), user.userId());
    }
}
