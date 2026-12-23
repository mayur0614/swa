package com.swa.workalloc.faculty;

import com.swa.workalloc.account.AccountStatus;
import com.swa.workalloc.security.CurrentUser;
import com.swa.workalloc.superadmin.ResetPasswordRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/faculty")
@Tag(name = "Admin: Faculty")
public class FacultyAdminController {

    private final FacultyService service;

    public FacultyAdminController(FacultyService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<FacultyResponse> create(@Valid @RequestBody FacultyCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(CurrentUser.get().organizationId(), request));
    }

    @GetMapping
    public List<FacultyResponse> list() {
        return service.list(CurrentUser.get().organizationId());
    }

    @PutMapping("/{id}")
    public FacultyResponse update(@PathVariable Long id, @Valid @RequestBody FacultyUpdateRequest request) {
        return service.update(CurrentUser.get().organizationId(), id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        service.setStatus(CurrentUser.get().organizationId(), id, AccountStatus.DISABLED);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/activate")
    public ResponseEntity<Void> activate(@PathVariable Long id) {
        service.setStatus(CurrentUser.get().organizationId(), id, AccountStatus.ACTIVE);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<Void> resetPassword(@PathVariable Long id,
                                              @Valid @RequestBody ResetPasswordRequest request) {
        service.resetPassword(CurrentUser.get().organizationId(), id, request.newPassword());
        return ResponseEntity.noContent().build();
    }
}
