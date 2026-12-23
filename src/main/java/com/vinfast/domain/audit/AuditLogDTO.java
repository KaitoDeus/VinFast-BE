package com.vinfast.domain.audit;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogDTO {
    private Long id;
    private String username;
    private String action;
    private String resourceType;
    private Long resourceId;
    private String details;
    private LocalDateTime createdAt;

    public static AuditLogDTO fromEntity(AuditLog a) {
        if (a == null) return null;
        return AuditLogDTO.builder()
                .id(a.getId())
                .username(a.getUsername())
                .action(a.getAction())
                .resourceType(a.getResourceType())
                .resourceId(a.getResourceId())
                .details(a.getDetails())
                .createdAt(a.getCreatedAt())
                .build();
    }
}
