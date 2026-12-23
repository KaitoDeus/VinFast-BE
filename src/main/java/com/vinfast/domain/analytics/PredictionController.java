package com.vinfast.domain.analytics;

import com.vinfast.domain.inventory.Part;

import com.vinfast.domain.vehicle.Vehicle;

import com.vinfast.domain.analytics.PredictionResult;
import com.vinfast.domain.analytics.FailurePredictionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for AI-powered failure predictions.
 */
@RestController
@RequestMapping("/api/v1/ai")
@org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'EVM_STAFF', 'SC_STAFF', 'SC_TECHNICIAN', 'FLEET_MANAGER')")
@RequiredArgsConstructor
public class PredictionController {

    private final FailurePredictionService predictionService;

    /**
     * Get predicted part failures for a specific vehicle.
     * 
     * @param vehicleId ID of the vehicle
     * @return List of prediction results
     */
    @GetMapping("/predict/{vehicleId}")
    public ResponseEntity<List<PredictionResult>> predictFailures(@PathVariable Long vehicleId) {
        List<PredictionResult> results = predictionService.predictFailures(vehicleId);
        return ResponseEntity.ok(results);
    }
}




