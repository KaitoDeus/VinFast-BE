package com.vinfast.domain.analytics;

import com.vinfast.domain.vehicle.Vehicle;
import com.vinfast.domain.claim.WarrantyClaim;
import com.vinfast.domain.vehicle.VehicleRepository;
import com.vinfast.domain.claim.WarrantyClaimRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FailurePredictionServiceImpl implements FailurePredictionService {

    private final VehicleRepository vehicleRepository;
    private final WarrantyClaimRepository warrantyClaimRepository;

    @Override
    public List<PredictionResult> predictFailures(Long vehicleId) {
        Vehicle targetVehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new RuntimeException("Vehicle not found: " + vehicleId));

        List<Vehicle> similarVehicles = vehicleRepository.findByModel(targetVehicle.getModel());

        if (similarVehicles.isEmpty()) {
            return Collections.emptyList();
        }

        List<WarrantyClaim> historicalClaims = similarVehicles.stream()
                .flatMap(v -> warrantyClaimRepository.findByVehicleId(v.getId()).stream())
                .collect(Collectors.toList());

        Map<String, List<WarrantyClaim>> claimsByPart = historicalClaims.stream()
                .filter(wc -> wc.getVehiclePart() != null && wc.getVehiclePart().getPart() != null)
                .collect(Collectors.groupingBy(wc -> wc.getVehiclePart().getPart().getName()));

        double fleetSize = similarVehicles.size();
        List<PredictionResult> predictions = new ArrayList<>();

        claimsByPart.forEach((partName, claims) -> {
            long count = claims.size();
            double avgMileageAtFailure = claims.stream()
                    .filter(c -> c.getMileageAtClaim() != null)
                    .mapToInt(WarrantyClaim::getMileageAtClaim)
                    .average()
                    .orElse(0.0);

            double baseProbability = (double) count / fleetSize;
            double riskMultiplier = 1.0;
            String anomalyNote = "";

            if (targetVehicle.getMileage() != null) {
                if (targetVehicle.getMileage() > avgMileageAtFailure * 0.8
                        && targetVehicle.getMileage() < avgMileageAtFailure) {
                    riskMultiplier *= 1.4;
                    anomalyNote = " (Sắp đến ngưỡng hỏng hóc định kỳ)";
                }

                long specificVehicleFailures = targetVehicle.getWarrantyClaims().stream()
                        .filter(c -> c.getVehiclePart() != null
                                && c.getVehiclePart().getPart().getName().equals(partName))
                        .count();

                if (specificVehicleFailures > 0) {
                    riskMultiplier *= 2.0;
                    anomalyNote = " (Phát hiện lỗi lặp lại)";
                }
            }

            double finalProbability = Math.min(0.99, baseProbability * riskMultiplier);

            if (finalProbability > 0.05) {
                predictions.add(PredictionResult.builder()
                        .partName(partName + anomalyNote)
                        .failureProbability(finalProbability)
                        .riskLevel(determineRiskLevel(finalProbability))
                        .recommendedAction(generateRecommendation(partName, finalProbability))
                        .build());
            }
        });

        predictions.sort(Comparator.comparing(PredictionResult::getFailureProbability).reversed());
        return predictions;
    }

    private PredictionResult.RiskLevel determineRiskLevel(double probability) {
        if (probability > 0.6) return PredictionResult.RiskLevel.CRITICAL;
        if (probability > 0.35) return PredictionResult.RiskLevel.HIGH;
        if (probability > 0.15) return PredictionResult.RiskLevel.MEDIUM;
        return PredictionResult.RiskLevel.LOW;
    }

    private String generateRecommendation(String partName, double probability) {
        if (probability > 0.6) {
            return "NGUY CẤP: " + partName + " có dấu hiệu hỏng hóc bất thường. Yêu cầu kiểm tra chẩn đoán ngay lập tức.";
        } else if (probability > 0.35) {
            return "CẢNH BÁO: Xác suất hỏng " + partName + " cao dựa trên lịch sử dòng xe. Cần kiểm tra trong lần bảo dưỡng tới.";
        } else if (probability > 0.15) {
            return "KHUYẾN NGHỊ: Theo dõi hiệu suất của " + partName + ". Dữ liệu cho thấy có dấu hiệu hao mòn trung bình.";
        } else {
            return "Khuyến nghị giám sát định kỳ cho " + partName + ".";
        }
    }
}
