package com.vinfast.domain.inventory;

import com.vinfast.common.dto.ApiResponse;
import com.vinfast.domain.user.User;
import com.vinfast.domain.user.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST Controller for Inventory management (/api/v1/sc/inventory).
 */
@RestController
@RequestMapping("/api/v1/sc/inventory")
@Tag(name = "Inventory Management REST API", description = "Operations for tracking and adjusting part stock at Service Centers")
public class InventoryController {

    private final InventoryService inventoryService;
    private final PartService partService;
    private final UserService userService;

    public InventoryController(InventoryService inventoryService,
                               PartService partService,
                               UserService userService) {
        this.inventoryService = inventoryService;
        this.partService = partService;
        this.userService = userService;
    }

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "List inventory", description = "View available parts and stock levels at the current service center")
    public ResponseEntity<ApiResponse<Map<String, Object>>> list(Authentication auth) {
        User user = userService.findByUsername(auth.getName()).orElse(null);
        List<Inventory> inventory;
        List<Inventory> lowStock;

        if (user != null && user.getServiceCenter() != null) {
            inventory = inventoryService.findByServiceCenter(user.getServiceCenter());
            lowStock = inventoryService.findLowStockItemsByServiceCenter(user.getServiceCenter());
        } else {
            inventory = inventoryService.findAll();
            lowStock = inventoryService.findLowStockItems();
        }

        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "inventory", inventory.stream().map(InventoryDTO::fromEntity).toList(),
                "lowStockItems", lowStock.stream().map(InventoryDTO::fromEntity).toList(),
                "activeParts", partService.findAllActive().stream().map(InventoryDTO.PartDTO::fromEntity).toList()
        )));
    }

    @PostMapping("/add")
    @Transactional
    @Operation(summary = "Add stock", description = "Increase inventory level for a specific part")
    public ResponseEntity<ApiResponse<InventoryDTO>> addStock(
            @RequestParam Long partId,
            @RequestParam int quantity,
            @RequestParam(required = false) String serviceCenter,
            Authentication auth) {
        User user = userService.findByUsername(auth.getName()).orElse(null);
        String resolvedCenter = (serviceCenter != null && !serviceCenter.isBlank())
                ? serviceCenter
                : (user != null && user.getServiceCenter() != null ? user.getServiceCenter() : "SC-HANOI-01");
        Inventory inventory = inventoryService.createOrUpdateInventory(partId, resolvedCenter, quantity);
        return ResponseEntity.ok(ApiResponse.success("Đã cập nhật tồn kho linh kiện", InventoryDTO.fromEntity(inventory)));
    }

    @PostMapping("/{id}/adjust")
    @Transactional
    @Operation(summary = "Adjust stock level", description = "Adjust stock quantity for an inventory record")
    public ResponseEntity<ApiResponse<InventoryDTO>> adjustStock(
            @PathVariable Long id,
            @RequestParam int adjustment,
            Authentication auth) {
        boolean isGlobal = auth != null && auth.getAuthorities().stream().anyMatch(a -> {
            String role = a.getAuthority();
            return "ROLE_ADMIN".equals(role) || "ROLE_SUPER_ADMIN".equals(role) || "ROLE_EVM_STAFF".equals(role);
        });
        if (!isGlobal) {
            User user = auth != null ? userService.findByUsername(auth.getName()).orElse(null) : null;
            Inventory existing = inventoryService.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Inventory not found"));
            if (user == null || user.getServiceCenter() == null
                    || !user.getServiceCenter().equalsIgnoreCase(existing.getServiceCenter())) {
                throw new AccessDeniedException("Không có quyền điều chỉnh tồn kho của trung tâm dịch vụ khác");
            }
        }
        Inventory inventory = inventoryService.adjustStock(id, adjustment);
        return ResponseEntity.ok(ApiResponse.success("Đã điều chỉnh số lượng tồn kho", InventoryDTO.fromEntity(inventory)));
    }
}
