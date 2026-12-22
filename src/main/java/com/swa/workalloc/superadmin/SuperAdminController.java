package com.swa.workalloc.superadmin;

import com.swa.workalloc.account.AccountStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/super")
@Tag(name = "Super admin: Admins")
public class SuperAdminController {

    private final SuperAdminService service;

    public SuperAdminController(SuperAdminService service) {
        this.service = service;
    }

    @GetMapping("/organizations")
    @Operation(summary = "List organizations (to pick the organizationId when adding an admin)")
    public List<OrganizationSummary> organizations() {
        return service.listOrganizations();
    }

    @PostMapping("/organizations")
    @Operation(summary = "Add an organization (needed before its first admin can be added)")
    public ResponseEntity<OrganizationSummary> createOrganization(
            @Valid @RequestBody CreateOrganizationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createOrganization(request));
    }

    @PostMapping("/admins")
    @Operation(summary = "Add an admin to an organization (email and temporary password)")
    public ResponseEntity<AdminAccountResponse> create(@Valid @RequestBody CreateAdminRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping("/admins")
    @Operation(summary = "List admins of all organizations. Optional filters: organizationId, status")
    public List<AdminAccountResponse> list(@RequestParam(required = false) Long organizationId,
                                           @RequestParam(required = false) AccountStatus status) {
        return service.list(organizationId, status);
    }

    @GetMapping("/admins/{id}")
    @Operation(summary = "View one admin")
    public AdminAccountResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/admins/{id}")
    @Operation(summary = "Change an admin's email")
    public AdminAccountResponse update(@PathVariable Long id, @Valid @RequestBody UpdateAdminRequest request) {
        return service.updateEmail(id, request);
    }

    @PatchMapping("/admins/{id}/status")
    @Operation(summary = "Set ACTIVE or DISABLED (a disabled admin cannot log in). "
            + "The last active admin of an organization cannot be disabled.")
    public AdminAccountResponse setStatus(@PathVariable Long id, @Valid @RequestBody AdminStatusRequest request) {
        return service.setStatus(id, request.status());
    }

    @DeleteMapping("/admins/{id}")
    @Operation(summary = "Deactivate an admin (same as status DISABLED; the account is kept)")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        service.setStatus(id, AccountStatus.DISABLED);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/admins/{id}/password")
    @Operation(summary = "Reset an admin's password")
    public ResponseEntity<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request) {
        service.resetPassword(id, request);
        return ResponseEntity.noContent().build();
    }
}
