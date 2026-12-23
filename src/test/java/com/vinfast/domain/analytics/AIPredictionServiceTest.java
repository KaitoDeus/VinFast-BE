package com.vinfast.domain.analytics;



import com.vinfast.domain.analytics.AIPredictionService;
import com.vinfast.domain.vehicle.Vehicle;
import com.vinfast.domain.vehicle.VehicleRepository;
import com.vinfast.domain.claim.WarrantyClaim;
import com.vinfast.domain.claim.WarrantyClaimRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AIPredictionServiceTest {

    @Mock
    private WarrantyClaimRepository claimRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @InjectMocks
    private AIPredictionService aiPredictionService;

    @Test
    void analyzeRootCauses_Success() {
        WarrantyClaim claim1 = new WarrantyClaim();
        claim1.setDiagnosisNotes("The BATTERY is dead.");

        WarrantyClaim claim2 = new WarrantyClaim();
        claim2.setFailureDescription("MOTOR failure detected.");

        when(claimRepository.findByStatus(WarrantyClaim.ClaimStatus.COMPLETED))
                .thenReturn(Arrays.asList(claim1, claim2));

        Map<String, Double> results = aiPredictionService.analyzeRootCauses();

        assertNotNull(results);
        assertTrue(results.containsKey("BATTERY"));
        assertTrue(results.containsKey("MOTOR"));
        assertEquals(50.0, results.get("BATTERY"));
    }

    @Test
    void forecastWarrantyCosts_WithData_Success() {
        WarrantyClaim claim = new WarrantyClaim();
        claim.setTotalCost(new BigDecimal("1000.00"));

        when(claimRepository.findAll()).thenReturn(Arrays.asList(claim));

        Map<String, BigDecimal> forecast = aiPredictionService.forecastWarrantyCosts();

        assertNotNull(forecast);
        assertEquals(6, forecast.size());
        assertTrue(forecast.containsKey("Month +1"));
    }

    @Test
    void calculateModelRiskScore_Success() {
        Vehicle vehicle = new Vehicle();
        vehicle.setModel("Model 3");

        WarrantyClaim claim = new WarrantyClaim();
        claim.setVehicle(vehicle);

        when(vehicleRepository.countByModelNameOrModel("Model 3")).thenReturn(10L);
        when(claimRepository.findAll()).thenReturn(Arrays.asList(claim));

        double score = aiPredictionService.calculateModelRiskScore("Model 3");

        // failureRate = 1 / 10 = 0.1 -> 0.1 * 100 * 2.5 = 25.0
        assertEquals(25.0, score);
    }
}
