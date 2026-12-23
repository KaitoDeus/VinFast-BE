package com.vinfast.domain.claim;

import com.vinfast.common.dto.ApiResponse;
import com.vinfast.domain.user.User;
import com.vinfast.domain.user.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for EVM Staff to review and approve/reject warranty claims.
 */
@RestController
@RequestMapping("/api/v1/evm/claims")
@Tag(name = "Manufacturer Claim Review REST API", description = "Operations for EV Manufacturer staff to review and approve/reject warranty claims")
public class EvmClaimController {

    private final WarrantyClaimService claimService;
    private final UserService userService;

    public EvmClaimController(WarrantyClaimService claimService, UserService userService) {
        this.claimService = claimService;
        this.userService = userService;
    }

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "List claims for review", description = "Retrieve a paginated list of warranty claims for manufacturer review")
    public ResponseEntity<ApiResponse<List<WarrantyClaimResponseDTO>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status) {
        Page<WarrantyClaim> claims;
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status.trim())) {
            try {
                WarrantyClaim.ClaimStatus parsedStatus = WarrantyClaim.ClaimStatus.valueOf(status.trim().toUpperCase());
                claims = claimService.findByStatuses(
                        List.of(parsedStatus),
                        PageRequest.of(page, size, Sort.by("createdAt").descending())
                );
            } catch (IllegalArgumentException e) {
                claims = claimService.findAll(PageRequest.of(page, size, Sort.by("createdAt").descending()));
            }
        } else {
            claims = claimService.findAll(PageRequest.of(page, size, Sort.by("createdAt").descending()));
        }
        return ResponseEntity.ok(ApiResponse.paginated(claims, WarrantyClaimResponseDTO::fromEntity));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    @Operation(summary = "Get claim details", description = "Retrieve claim details by ID")
    public ResponseEntity<ApiResponse<WarrantyClaimResponseDTO>> getById(@PathVariable Long id) {
        WarrantyClaim claim = claimService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found"));
        return ResponseEntity.ok(ApiResponse.success(WarrantyClaimResponseDTO.fromEntity(claim)));
    }

    @PostMapping("/{id}/approve")
    @Transactional
    @Operation(summary = "Approve claim", description = "Approve a warranty claim for payment and repair")
    public ResponseEntity<ApiResponse<WarrantyClaimResponseDTO>> approve(@PathVariable Long id, Authentication auth) {
        Long reviewerId = userService.findByUsername(auth.getName()).map(User::getId).orElse(null);
        WarrantyClaim approved = claimService.approveClaim(id, reviewerId);
        return ResponseEntity.ok(ApiResponse.success("Duyệt yêu cầu bảo hành thành công", WarrantyClaimResponseDTO.fromEntity(approved)));
    }

    @PostMapping("/{id}/reject")
    @Transactional
    @Operation(summary = "Reject claim", description = "Reject a warranty claim with a specified reason")
    public ResponseEntity<ApiResponse<WarrantyClaimResponseDTO>> reject(
            @PathVariable Long id,
            @RequestParam String rejectionReason,
            Authentication auth) {
        Long reviewerId = userService.findByUsername(auth.getName()).map(User::getId).orElse(null);
        WarrantyClaim rejected = claimService.rejectClaim(id, reviewerId, rejectionReason);
        return ResponseEntity.ok(ApiResponse.success("Đã từ chối yêu cầu bảo hành", WarrantyClaimResponseDTO.fromEntity(rejected)));
    }
}
