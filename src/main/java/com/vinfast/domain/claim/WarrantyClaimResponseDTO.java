package com.vinfast.domain.claim;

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
public class WarrantyClaimResponseDTO {
    private Long id;
    private String claimNumber;
    private String status;
    private String failureDescription;
    private String diagnosisNotes;
    private String repairDescription;
    private String rejectionReason;
    private String serviceCenter;
    private Integer mileageAtClaim;
    private Double laborHours;
    private BigDecimal laborCost;
    private BigDecimal partsCost;
    private BigDecimal totalCost;
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private VehicleRef vehicle;
    private UserRef submittedBy;
    private UserRef technician;
    private UserRef reviewedBy;
    private Integer attachmentCount;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VehicleRef {
        private Long id;
        private String vin;
        private String model;
        private String licensePlate;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserRef {
        private Long id;
        private String username;
        private String fullName;
    }

    public static WarrantyClaimResponseDTO fromEntity(WarrantyClaim c) {
        if (c == null) return null;
        return WarrantyClaimResponseDTO.builder()
                .id(c.getId())
                .claimNumber(c.getClaimNumber())
                .status(c.getStatus() != null ? c.getStatus().name() : null)
                .failureDescription(c.getFailureDescription())
                .diagnosisNotes(c.getDiagnosisNotes())
                .repairDescription(c.getRepairDescription())
                .rejectionReason(c.getRejectionReason())
                .serviceCenter(c.getServiceCenter())
                .mileageAtClaim(c.getMileageAtClaim())
                .laborHours(c.getLaborHours())
                .laborCost(c.getLaborCost())
                .partsCost(c.getPartsCost())
                .totalCost(c.getTotalCost())
                .submittedAt(c.getSubmittedAt())
                .reviewedAt(c.getReviewedAt())
                .completedAt(c.getCompletedAt())
                .createdAt(c.getCreatedAt())
                .vehicle(c.getVehicle() != null ? VehicleRef.builder()
                        .id(c.getVehicle().getId())
                        .vin(c.getVehicle().getVin())
                        .model(c.getVehicle().getModel())
                        .licensePlate(c.getVehicle().getLicensePlate())
                        .build() : null)
                .submittedBy(c.getSubmittedBy() != null ? UserRef.builder()
                        .id(c.getSubmittedBy().getId())
                        .username(c.getSubmittedBy().getUsername())
                        .fullName(c.getSubmittedBy().getFullName())
                        .build() : null)
                .technician(c.getTechnician() != null ? UserRef.builder()
                        .id(c.getTechnician().getId())
                        .username(c.getTechnician().getUsername())
                        .fullName(c.getTechnician().getFullName())
                        .build() : null)
                .reviewedBy(c.getReviewedBy() != null ? UserRef.builder()
                        .id(c.getReviewedBy().getId())
                        .username(c.getReviewedBy().getUsername())
                        .fullName(c.getReviewedBy().getFullName())
                        .build() : null)
                .attachmentCount(c.getAttachments() != null ? c.getAttachments().size() : 0)
                .build();
    }
}
