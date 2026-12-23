package com.vinfast.domain.analytics;

import com.vinfast.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'FLEET_MANAGER', 'EVM_STAFF', 'SC_STAFF', 'DISPATCHER')")
@Tag(name = "Reports API", description = "Endpoints for dashboard statistics and analytics")
public class ReportsRestController {

    private final ReportService reportService;
    private final AIPredictionService aiService;
    private final PerformanceService performanceService;

    public ReportsRestController(ReportService reportService,
                                 AIPredictionService aiService,
                                 PerformanceService performanceService) {
        this.reportService = reportService;
        this.aiService = aiService;
        this.performanceService = performanceService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get overall dashboard statistics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboardStats() {
        return ResponseEntity.ok(ApiResponse.success(reportService.getDashboardStats()));
    }

    @GetMapping("/claims/status")
    @Operation(summary = "Get claim count breakdown by status")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getClaimStats() {
        return ResponseEntity.ok(ApiResponse.success(reportService.getClaimStatsByStatus()));
    }

    @GetMapping("/ai/root-causes")
    @Operation(summary = "AI analysis of root causes for failures")
    public ResponseEntity<ApiResponse<Map<String, Double>>> getRootCauses() {
        return ResponseEntity.ok(ApiResponse.success(aiService.analyzeRootCauses()));
    }

    @GetMapping("/ai/forecast-costs")
    @Operation(summary = "AI forecast of warranty costs for next 6 months")
    public ResponseEntity<ApiResponse<Map<String, BigDecimal>>> getCostForecast() {
        return ResponseEntity.ok(ApiResponse.success(aiService.forecastWarrantyCosts()));
    }

    @GetMapping("/performance/technicians")
    @Operation(summary = "Technician efficiency and performance metrics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getTechPerformance() {
        return ResponseEntity.ok(ApiResponse.success(performanceService.getTechnicianPerformance()));
    }

    @GetMapping("/performance/turnaround")
    @Operation(summary = "Service Center turnaround time average (in hours)")
    public ResponseEntity<ApiResponse<Map<String, Double>>> getTurnaroundTime() {
        return ResponseEntity.ok(ApiResponse.success(performanceService.getServiceCenterTurnaroundTime()));
    }

    @GetMapping("/ai/risk-score")
    @Operation(summary = "Calculate risk score for a vehicle model")
    public ResponseEntity<ApiResponse<Double>> getModelRisk(@RequestParam String model) {
        return ResponseEntity.ok(ApiResponse.success(aiService.calculateModelRiskScore(model)));
    }
}
