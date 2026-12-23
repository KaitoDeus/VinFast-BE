package com.vinfast.domain.campaign;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceCampaignDTO {
    private Long id;
    private String campaignNumber;
    private String campaignCode;
    private String title;
    private String description;
    private String campaignType;
    private String status;
    private String severityLevel;
    private String affectedModels;
    private String affectedVins;
    private String affectedParts;
    private String remedyDescription;
    private Double estimatedRepairTime;
    private Integer totalAffected;
    private Integer completedCount;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDateTime createdAt;

    public static ServiceCampaignDTO fromEntity(ServiceCampaign s) {
        if (s == null) return null;
        return ServiceCampaignDTO.builder()
                .id(s.getId())
                .campaignNumber(s.getCampaignNumber())
                .campaignCode(s.getCampaignNumber())
                .title(s.getTitle())
                .description(s.getDescription())
                .campaignType(s.getCampaignType() != null ? s.getCampaignType().name() : null)
                .status(s.getStatus() != null ? s.getStatus().name() : null)
                .severityLevel(s.getSeverityLevel() != null ? s.getSeverityLevel().name() : null)
                .affectedModels(s.getAffectedModels())
                .affectedVins(s.getAffectedVins())
                .affectedParts(s.getAffectedParts())
                .remedyDescription(s.getRemedyDescription())
                .estimatedRepairTime(s.getEstimatedRepairTime())
                .totalAffected(s.getTotalAffected())
                .completedCount(s.getCompletedCount())
                .startDate(s.getStartDate())
                .endDate(s.getEndDate())
                .createdAt(s.getCreatedAt())
                .build();
    }
}
