package com.vinfast.domain.claim;

import com.vinfast.common.dto.ApiResponse;
import com.vinfast.domain.user.User;
import com.vinfast.domain.user.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for Warranty Claims in Service Centers (/api/v1/sc/claims).
 */
@RestController
@RequestMapping("/api/v1/sc/claims")
@Tag(name = "Warranty Claim Management REST API", description = "Operations for handling warranty claims in Service Centers")
public class WarrantyClaimController {

    private final WarrantyClaimService claimService;
    private final UserService userService;

    public WarrantyClaimController(WarrantyClaimService claimService, UserService userService) {
        this.claimService = claimService;
        this.userService = userService;
    }

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "List warranty claims", description = "Retrieve a paginated list of warranty claims filtered by service center permissions")
    public ResponseEntity<ApiResponse<List<WarrantyClaimResponseDTO>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            Authentication auth) {
        User user = userService.findByUsername(auth.getName()).orElse(null);
        Page<WarrantyClaim> claims;

        boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_SUPER_ADMIN"));
        boolean isEvmStaff = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_EVM_STAFF"));

        if (isAdmin || isEvmStaff) {
            claims = claimService.searchClaims(search, PageRequest.of(page, size, Sort.by("createdAt").descending()));
        } else if (user != null && user.getServiceCenter() != null) {
            claims = claimService.findByServiceCenter(
                    user.getServiceCenter(),
                    PageRequest.of(page, size, Sort.by("createdAt").descending()));
        } else {
            claims = Page.empty(PageRequest.of(page, size));
        }
        return ResponseEntity.ok(ApiResponse.paginated(claims, WarrantyClaimResponseDTO::fromEntity));
    }

    @GetMapping("/technicians")
    @Transactional(readOnly = true)
    @Operation(summary = "List available technicians safely (no admin PII)")
    public ResponseEntity<ApiResponse<List<java.util.Map<String, Object>>>> listTechnicians(Authentication auth) {
        User currentUser = userService.findByUsername(auth.getName()).orElse(null);
        boolean globalAccess = hasGlobalCenterAccess(auth);
        String scopedCenter = (!globalAccess && currentUser != null) ? currentUser.getServiceCenter() : null;

        List<java.util.Map<String, Object>> list = userService.findByRole("SC_TECHNICIAN").stream()
                .filter(u -> scopedCenter == null || scopedCenter.isBlank() || scopedCenter.equalsIgnoreCase(u.getServiceCenter()))
                .map(u -> {
                    java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("fullName", u.getFullName() != null ? u.getFullName() : u.getUsername());
                    m.put("username", u.getUsername());
                    m.put("serviceCenter", u.getServiceCenter() != null ? u.getServiceCenter() : "");
                    return m;
                })
                .toList();
        return ResponseEntity.ok(ApiResponse.success(list));
    }

    @PostMapping
    @Transactional
    @Operation(summary = "Create claim", description = "Register a new warranty claim")
    public ResponseEntity<ApiResponse<WarrantyClaimResponseDTO>> create(
            @Valid @RequestBody WarrantyClaim claim,
            @RequestParam Long vehicleId,
            @RequestParam(required = false) Long vehiclePartId,
            Authentication auth) {
        User user = userService.findByUsername(auth.getName()).orElse(null);
        Long userId = user != null ? user.getId() : null;
        if (claim.getServiceCenter() == null || claim.getServiceCenter().isBlank()) {
            claim.setServiceCenter(user != null && user.getServiceCenter() != null ? user.getServiceCenter() : "SC-HANOI-01");
        }

        WarrantyClaim created = claimService.createClaim(claim, vehicleId, vehiclePartId, userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo yêu cầu bảo hành thành công", WarrantyClaimResponseDTO.fromEntity(created)));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get claim details", description = "Retrieve warranty claim details by ID")
    public ResponseEntity<ApiResponse<WarrantyClaimResponseDTO>> getById(@PathVariable Long id, Authentication auth) {
        WarrantyClaim claim = claimService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found"));
        assertServiceCenterAccess(claim, auth);
        return ResponseEntity.ok(ApiResponse.success(WarrantyClaimResponseDTO.fromEntity(claim)));
    }

    @PutMapping("/{id}")
    @Transactional
    @Operation(summary = "Update claim", description = "Update an existing warranty claim")
    public ResponseEntity<ApiResponse<WarrantyClaimResponseDTO>> update(
            @PathVariable Long id,
            @Valid @RequestBody WarrantyClaim claim,
            Authentication auth) {
        WarrantyClaim existing = claimService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found"));
        assertServiceCenterAccess(existing, auth);
        WarrantyClaim updated = claimService.updateClaim(id, claim);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật yêu cầu bảo hành thành công", WarrantyClaimResponseDTO.fromEntity(updated)));
    }

    @PostMapping("/{id}/submit")
    @Transactional
    @Operation(summary = "Submit claim", description = "Submit a draft warranty claim for review by manufacturer")
    public ResponseEntity<ApiResponse<WarrantyClaimResponseDTO>> submit(@PathVariable Long id, Authentication auth) {
        WarrantyClaim existing = claimService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found"));
        assertServiceCenterAccess(existing, auth);
        WarrantyClaim submitted = claimService.submitClaim(id);
        return ResponseEntity.ok(ApiResponse.success("Gửi yêu cầu bảo hành thành công", WarrantyClaimResponseDTO.fromEntity(submitted)));
    }

    @PostMapping("/{id}/assign")
    @Transactional
    @Operation(summary = "Assign technician", description = "Assign a technician to perform work on the claim")
    public ResponseEntity<ApiResponse<WarrantyClaimResponseDTO>> assignTechnician(
            @PathVariable Long id,
            @RequestParam Long technicianId,
            Authentication auth) {
        WarrantyClaim existing = claimService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found"));
        assertServiceCenterAccess(existing, auth);
        WarrantyClaim assigned = claimService.assignTechnician(id, technicianId);
        return ResponseEntity.ok(ApiResponse.success("Phân công kỹ thuật viên thành công", WarrantyClaimResponseDTO.fromEntity(assigned)));
    }

    @PostMapping("/{id}/complete")
    @Transactional
    @Operation(summary = "Complete claim", description = "Mark a warranty claim as completed after repair work")
    public ResponseEntity<ApiResponse<WarrantyClaimResponseDTO>> complete(@PathVariable Long id, Authentication auth) {
        WarrantyClaim existing = claimService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found"));
        assertServiceCenterAccess(existing, auth);
        WarrantyClaim completed = claimService.completeClaim(id);
        return ResponseEntity.ok(ApiResponse.success("Hoàn tất bảo hành thành công", WarrantyClaimResponseDTO.fromEntity(completed)));
    }

    private boolean hasGlobalCenterAccess(Authentication auth) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> {
            String role = a.getAuthority();
            return "ROLE_ADMIN".equals(role)
                    || "ROLE_SUPER_ADMIN".equals(role)
                    || "ROLE_EVM_STAFF".equals(role)
                    || "ROLE_FLEET_MANAGER".equals(role);
        });
    }

    private void assertServiceCenterAccess(WarrantyClaim claim, Authentication auth) {
        if (hasGlobalCenterAccess(auth)) return;
        User user = auth != null ? userService.findByUsername(auth.getName()).orElse(null) : null;
        if (user == null || user.getServiceCenter() == null || claim.getServiceCenter() == null
                || !user.getServiceCenter().equalsIgnoreCase(claim.getServiceCenter())) {
            throw new AccessDeniedException("Không có quyền truy cập hồ sơ của trung tâm dịch vụ khác");
        }
    }
}
