package com.vinfast.domain.inventory;

import com.vinfast.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for Part catalog management (/api/v1/evm/parts).
 */
@RestController
@RequestMapping("/api/v1/evm/parts")
@Tag(name = "Part Catalog REST API", description = "Operations for managing the master catalog of vehicle parts and components")
public class PartController {

    private final PartService partService;

    public PartController(PartService partService) {
        this.partService = partService;
    }

    @GetMapping
    @Operation(summary = "List parts", description = "View a paginated list of all parts in the master catalog")
    public ResponseEntity<ApiResponse<List<InventoryDTO.PartDTO>>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search) {
        Page<Part> parts = partService.searchParts(
                search, PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.paginated(parts, InventoryDTO.PartDTO::fromEntity));
    }

    @PostMapping
    @Operation(summary = "Create part", description = "Add a new part to the master catalog")
    public ResponseEntity<ApiResponse<InventoryDTO.PartDTO>> create(@Valid @RequestBody Part part) {
        Part created = partService.createPart(part);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Thêm linh kiện mới thành công", InventoryDTO.PartDTO.fromEntity(created)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get part details", description = "Retrieve part details by ID")
    public ResponseEntity<ApiResponse<InventoryDTO.PartDTO>> getById(@PathVariable Long id) {
        Part part = partService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Part not found"));
        return ResponseEntity.ok(ApiResponse.success(InventoryDTO.PartDTO.fromEntity(part)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update part", description = "Update an existing part in the catalog")
    public ResponseEntity<ApiResponse<InventoryDTO.PartDTO>> update(@PathVariable Long id, @Valid @RequestBody Part part) {
        Part updated = partService.updatePart(id, part);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật linh kiện thành công", InventoryDTO.PartDTO.fromEntity(updated)));
    }

    @PostMapping("/{id}/toggle")
    @Operation(summary = "Toggle part status", description = "Enable or disable a part in the catalog")
    public ResponseEntity<ApiResponse<Void>> toggleStatus(@PathVariable Long id) {
        partService.togglePartStatus(id);
        return ResponseEntity.ok(ApiResponse.success("Đã cập nhật trạng thái linh kiện", null));
    }
}
