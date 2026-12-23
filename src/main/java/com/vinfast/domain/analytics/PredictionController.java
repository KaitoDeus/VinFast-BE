package com.vinfast.domain.analytics;

import com.vinfast.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for AI-powered failure predictions.
 */
@RestController
@RequestMapping("/api/v1/ai")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'EVM_STAFF', 'SC_STAFF', 'SC_TECHNICIAN', 'FLEET_MANAGER')")
@RequiredArgsConstructor
public class PredictionController {

    private final FailurePredictionService predictionService;

    @GetMapping("/predict/{vehicleId}")
    public ResponseEntity<ApiResponse<List<PredictionResult>>> predictFailures(@PathVariable Long vehicleId) {
        List<PredictionResult> results = predictionService.predictFailures(vehicleId);
        return ResponseEntity.ok(ApiResponse.success(results));
    }
}
