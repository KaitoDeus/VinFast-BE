package com.vinfast.domain.user.dto;

import com.vinfast.domain.user.Role;
import com.vinfast.domain.user.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserDTO {
    private Long id;
    private String username;
    private String fullName;
    private String email;
    private String phone;
    private String serviceCenter;
    private String avatarUrl;
    private Boolean active;
    private List<String> roles;
    private LocalDateTime createdAt;
    private LocalDateTime lastLogin;

    public static AdminUserDTO fromEntity(User u) {
        if (u == null) return null;
        return AdminUserDTO.builder()
                .id(u.getId())
                .username(u.getUsername())
                .fullName(u.getFullName())
                .email(u.getEmail())
                .phone(u.getPhone())
                .serviceCenter(u.getServiceCenter())
                .avatarUrl(u.getAvatarUrl())
                .active(u.getActive())
                .roles(u.getRoles() != null ? u.getRoles().stream().map(Role::getName).sorted().toList() : List.of())
                .createdAt(u.getCreatedAt())
                .lastLogin(u.getLastLogin())
                .build();
    }
}
