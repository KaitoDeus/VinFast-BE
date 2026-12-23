package com.vinfast.domain.claim;

import com.vinfast.common.dto.ApiResponse;
import com.vinfast.common.exception.ResourceNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/policies")
@Tag(name = "Warranty Policies API", description = "Quản lý chính sách bảo hành theo dòng xe và linh kiện")
public class WarrantyPolicyController {

    private final WarrantyPolicyRepository policyRepository;

    public WarrantyPolicyController(WarrantyPolicyRepository policyRepository) {
        this.policyRepository = policyRepository;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List warranty policies")
    public ResponseEntity<ApiResponse<List<WarrantyPolicy>>> list(
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        List<WarrantyPolicy> items = activeOnly
                ? policyRepository.findByIsActiveTrue()
                : policyRepository.findAll();
        return ResponseEntity.ok(ApiResponse.success(items));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EVM_STAFF')")
    @Operation(summary = "Create warranty policy")
    public ResponseEntity<ApiResponse<WarrantyPolicy>> create(@Valid @RequestBody WarrantyPolicy policy) {
        WarrantyPolicy saved = policyRepository.save(policy);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo chính sách bảo hành thành công", saved));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EVM_STAFF')")
    @Operation(summary = "Update warranty policy")
    public ResponseEntity<ApiResponse<WarrantyPolicy>> update(
            @PathVariable Long id,
            @Valid @RequestBody WarrantyPolicy req) {
        WarrantyPolicy existing = policyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warranty policy not found: " + id));
        existing.setName(req.getName());
        existing.setDescription(req.getDescription());
        existing.setDurationMonths(req.getDurationMonths());
        existing.setMileageLimit(req.getMileageLimit());
        existing.setCoverageType(req.getCoverageType());
        existing.setApplicableModels(req.getApplicableModels());
        existing.setApplicableParts(req.getApplicableParts());
        existing.setDeductibleAmount(req.getDeductibleAmount());
        if (req.getIsActive() != null) existing.setIsActive(req.getIsActive());
        return ResponseEntity.ok(ApiResponse.success("Cập nhật chính sách bảo hành thành công", policyRepository.save(existing)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete warranty policy")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        if (!policyRepository.existsById(id)) {
            throw new ResourceNotFoundException("Warranty policy not found: " + id);
        }
        policyRepository.deleteById(id);
        return ResponseEntity.ok(ApiResponse.success("Đã xóa chính sách bảo hành", null));
    }
}
