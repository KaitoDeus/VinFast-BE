package com.vinfast.domain.inventory;

import com.vinfast.common.dto.ApiResponse;
import com.vinfast.common.exception.ResourceNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/evm/allocations")
@Tag(name = "Supply Chain Allocations API", description = "Điều phối và phân bổ linh kiện từ hãng đến trung tâm dịch vụ")
public class SupplyChainController {

    private final SupplyChainService supplyChainService;
    private final PartAllocationRepository allocationRepository;
    private final PartRepository partRepository;

    public SupplyChainController(SupplyChainService supplyChainService,
                                 PartAllocationRepository allocationRepository,
                                 PartRepository partRepository) {
        this.supplyChainService = supplyChainService;
        this.allocationRepository = allocationRepository;
        this.partRepository = partRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'EVM_STAFF', 'SC_STAFF', 'FLEET_MANAGER')")
    @Operation(summary = "List part allocations")
    public ResponseEntity<ApiResponse<List<InventoryDTO.AllocationDTO>>> list(
            @RequestParam(required = false) String status) {
        List<PartAllocation> list = (status != null && status.equalsIgnoreCase("PENDING"))
                ? supplyChainService.getPendingAllocations()
                : allocationRepository.findAll();
        return ResponseEntity.ok(ApiResponse.success(list.stream().map(InventoryDTO.AllocationDTO::fromEntity).toList()));
    }

    @PostMapping
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'EVM_STAFF', 'SC_STAFF', 'FLEET_MANAGER')")
    @Operation(summary = "Request part allocation")
    public ResponseEntity<ApiResponse<InventoryDTO.AllocationDTO>> create(@RequestBody AllocationRequest req) {
        Part part = partRepository.findById(req.getPartId())
                .orElseThrow(() -> new ResourceNotFoundException("Part not found: " + req.getPartId()));
        PartAllocation allocation = PartAllocation.builder()
                .part(part)
                .serviceCenter(req.getServiceCenter())
                .quantity(req.getQuantity())
                .build();
        PartAllocation saved = supplyChainService.createRequest(allocation);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo yêu cầu cấp phát linh kiện thành công", InventoryDTO.AllocationDTO.fromEntity(saved)));
    }

    @PostMapping("/{id}/ship")
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'EVM_STAFF')")
    @Operation(summary = "Mark allocation as shipped")
    public ResponseEntity<ApiResponse<InventoryDTO.AllocationDTO>> ship(
            @PathVariable Long id,
            @RequestParam String trackingNumber) {
        PartAllocation shipped = supplyChainService.ship(id, trackingNumber);
        return ResponseEntity.ok(ApiResponse.success("Đã xuất kho vận chuyển linh kiện", InventoryDTO.AllocationDTO.fromEntity(shipped)));
    }

    @PostMapping("/{id}/receive")
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'SC_STAFF', 'EVM_STAFF')")
    @Operation(summary = "Confirm allocation received")
    public ResponseEntity<ApiResponse<InventoryDTO.AllocationDTO>> receive(@PathVariable Long id) {
        PartAllocation received = supplyChainService.receive(id);
        return ResponseEntity.ok(ApiResponse.success("Đã xác nhận nhận linh kiện", InventoryDTO.AllocationDTO.fromEntity(received)));
    }

    @Data
    public static class AllocationRequest {
        @NotNull
        private Long partId;
        @NotBlank
        private String serviceCenter;
        @NotNull
        @Min(1)
        private Integer quantity;
    }
}
