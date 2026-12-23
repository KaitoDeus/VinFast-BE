package com.vinfast.domain.audit;

import com.vinfast.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/audit")
@Tag(name = "Audit API", description = "REST Endpoints for System Audit Logs and Activity History")
public class AuditLogRestController {

    private final AuditLogService auditLogService;

    public AuditLogRestController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping("/logs")
    @PreAuthorize("hasAnyRole('ADMIN', 'EVM_STAFF')")
    @Operation(summary = "Get Paginated Audit Logs")
    public ResponseEntity<ApiResponse<List<AuditLogDTO>>> getAllAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<AuditLog> logs = auditLogService.findAll(PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.paginated(logs, AuditLogDTO::fromEntity));
    }

    @GetMapping("/resource/{type}/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EVM_STAFF', 'SC_STAFF')")
    @Operation(summary = "Get Resource Audit Trail")
    public ResponseEntity<ApiResponse<List<AuditLogDTO>>> getResourceLogs(@PathVariable String type, @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(
                auditLogService.getLogsForResource(type, id).stream().map(AuditLogDTO::fromEntity).toList()));
    }

    @GetMapping("/user/{username}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EVM_STAFF')")
    @Operation(summary = "Get User Audit Activity")
    public ResponseEntity<ApiResponse<List<AuditLogDTO>>> getUserLogs(@PathVariable String username) {
        return ResponseEntity.ok(ApiResponse.success(
                auditLogService.getLogsForUser(username).stream().map(AuditLogDTO::fromEntity).toList()));
    }
}
