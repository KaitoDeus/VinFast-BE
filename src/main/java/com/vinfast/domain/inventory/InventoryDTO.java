package com.vinfast.domain.inventory;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryDTO {
    private Long id;
    private String serviceCenter;
    private Integer quantity;
    private Integer quantityOnHand;
    private Integer quantityReserved;
    private Integer quantityOnOrder;
    private Integer availableQuantity;
    private Integer minThreshold;
    private Integer reorderPoint;
    private boolean needsReorder;
    private String location;
    private LocalDateTime lastRestockDate;
    private PartDTO part;

    public static InventoryDTO fromEntity(Inventory inv) {
        if (inv == null) return null;
        return InventoryDTO.builder()
                .id(inv.getId())
                .serviceCenter(inv.getServiceCenter())
                .quantity(inv.getQuantityOnHand())
                .quantityOnHand(inv.getQuantityOnHand())
                .quantityReserved(inv.getQuantityReserved())
                .quantityOnOrder(inv.getQuantityOnOrder())
                .availableQuantity(inv.getAvailableQuantity())
                .minThreshold(inv.getReorderPoint())
                .reorderPoint(inv.getReorderPoint())
                .needsReorder(inv.needsReorder())
                .location(inv.getLocation())
                .lastRestockDate(inv.getLastRestockDate())
                .part(PartDTO.fromEntity(inv.getPart()))
                .build();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PartDTO {
        private Long id;
        private String partNumber;
        private String name;
        private String description;
        private String category;
        private BigDecimal price;
        private BigDecimal unitPrice;
        private Integer warrantyMonths;
        private String manufacturer;
        private String modelCompatibility;
        private Boolean active;
        private Integer minStockLevel;

        public static PartDTO fromEntity(Part p) {
            if (p == null) return null;
            return PartDTO.builder()
                    .id(p.getId())
                    .partNumber(p.getPartNumber())
                    .name(p.getName())
                    .description(p.getDescription())
                    .category(p.getCategory() != null ? p.getCategory().name() : null)
                    .price(p.getPrice())
                    .unitPrice(p.getPrice())
                    .warrantyMonths(p.getWarrantyMonths())
                    .manufacturer(p.getManufacturer())
                    .modelCompatibility(p.getModelCompatibility())
                    .active(p.getIsActive())
                    .minStockLevel(p.getMinStockLevel())
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AllocationDTO {
        private Long id;
        private Long partId;
        private String partNumber;
        private String partName;
        private String serviceCenter;
        private Integer quantity;
        private String status;
        private String trackingNumber;
        private LocalDateTime requestedAt;
        private LocalDateTime shippedAt;
        private LocalDateTime receivedAt;

        public static AllocationDTO fromEntity(PartAllocation a) {
            if (a == null) return null;
            return AllocationDTO.builder()
                    .id(a.getId())
                    .partId(a.getPart() != null ? a.getPart().getId() : null)
                    .partNumber(a.getPart() != null ? a.getPart().getPartNumber() : null)
                    .partName(a.getPart() != null ? a.getPart().getName() : null)
                    .serviceCenter(a.getServiceCenter())
                    .quantity(a.getQuantity())
                    .status(a.getStatus() != null ? a.getStatus().name() : null)
                    .trackingNumber(a.getTrackingNumber())
                    .requestedAt(a.getRequestedAt())
                    .shippedAt(a.getShippedAt())
                    .receivedAt(a.getReceivedAt())
                    .build();
        }
    }
}
