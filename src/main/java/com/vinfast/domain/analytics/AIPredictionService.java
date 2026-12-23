package com.vinfast.domain.analytics;

import com.vinfast.domain.claim.WarrantyClaim;
import com.vinfast.domain.claim.WarrantyClaimRepository;
import com.vinfast.domain.vehicle.VehicleRepository;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * AI Prediction Service for Warranty Analysis and Forecasting.
 * Computes analysis of failure rates and cost projections from persisted records.
 */
@Service
public class AIPredictionService {

    private final WarrantyClaimRepository claimRepository;
    private final VehicleRepository vehicleRepository;

    public AIPredictionService(WarrantyClaimRepository claimRepository,
                               VehicleRepository vehicleRepository) {
        this.claimRepository = claimRepository;
        this.vehicleRepository = vehicleRepository;
    }

    /**
     * Predicts common failure causes based on diagnosis notes.
     */
    public Map<String, Double> analyzeRootCauses() {
        List<WarrantyClaim> completedClaims = claimRepository.findByStatus(WarrantyClaim.ClaimStatus.COMPLETED);
        Map<String, Integer> keywordCounts = new HashMap<>();
        String[] keywords = { "BATTERY", "MOTOR", "SOFTWARE", "BMS", "CHARGER", "WIRING", "SENSOR" };

        for (WarrantyClaim claim : completedClaims) {
            String notes = (claim.getDiagnosisNotes() != null ? claim.getDiagnosisNotes().toUpperCase() : "") +
                    (claim.getFailureDescription() != null ? claim.getFailureDescription().toUpperCase() : "");

            for (String kw : keywords) {
                if (notes.contains(kw)) {
                    keywordCounts.put(kw, keywordCounts.getOrDefault(kw, 0) + 1);
                }
            }
        }

        int totalMatches = keywordCounts.values().stream().mapToInt(Integer::intValue).sum();
        if (totalMatches == 0) {
            return new HashMap<>();
        }

        return keywordCounts.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> (double) e.getValue() / totalMatches * 100.0));
    }

    /**
     * Forecasts warranty costs for the next 6 months.
     */
    public Map<String, BigDecimal> forecastWarrantyCosts() {
        List<WarrantyClaim> recentClaims = claimRepository.findAll();
        BigDecimal currentAvg = recentClaims.stream()
                .filter(c -> c.getTotalCost() != null)
                .map(WarrantyClaim::getTotalCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (recentClaims.isEmpty()) {
            return new HashMap<>();
        }

        BigDecimal avgPerClaim = currentAvg.divide(new BigDecimal(recentClaims.size()), 2, RoundingMode.HALF_UP);
        Map<String, BigDecimal> forecast = new LinkedHashMap<>();
        double growthRate = 1.05;

        BigDecimal baseClaims = new BigDecimal(recentClaims.size());
        for (int i = 1; i <= 6; i++) {
            BigDecimal predictedCount = baseClaims.multiply(new BigDecimal(Math.pow(growthRate, i)));
            BigDecimal predictedCost = predictedCount.multiply(avgPerClaim).setScale(2, RoundingMode.HALF_UP);
            forecast.put("Month +" + i, predictedCost);
        }

        return forecast;
    }

    /**
     * Calculates the Risk Score for a specific vehicle model.
     */
    public double calculateModelRiskScore(String model) {
        if (model == null || model.isBlank()) {
            return 0.0;
        }
        long totalVehiclesOfModel = vehicleRepository.countByModelNameOrModel(model.trim());
        if (totalVehiclesOfModel == 0) {
            return 0.0;
        }
        long totalClaimsOfModel = claimRepository.findAll().stream()
                .filter(c -> c.getVehicle() != null && (
                        model.equalsIgnoreCase(c.getVehicle().getModel())
                                || model.equalsIgnoreCase(c.getVehicle().getModelName())))
                .count();

        double failureRate = (double) totalClaimsOfModel / totalVehiclesOfModel;
        return Math.min(Math.round(failureRate * 100.0 * 2.5 * 10.0) / 10.0, 100.0);
    }
}


