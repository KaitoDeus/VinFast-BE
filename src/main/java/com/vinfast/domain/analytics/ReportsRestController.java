package com.vinfast.domain.analytics;

import com.vinfast.common.dto.ApiResponse;
import com.vinfast.domain.user.User;
import com.vinfast.domain.user.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'FLEET_MANAGER', 'EVM_STAFF', 'SC_STAFF', 'DISPATCHER')")
@Tag(name = "Reports API", description = "Endpoints for dashboard statistics, branch comparisons, and PDF exports")
public class ReportsRestController {

    private final ReportService reportService;
    private final AIPredictionService aiService;
    private final PerformanceService performanceService;
    private final PdfReportService pdfReportService;
    private final UserService userService;

    public ReportsRestController(ReportService reportService,
                                 AIPredictionService aiService,
                                 PerformanceService performanceService,
                                 PdfReportService pdfReportService,
                                 UserService userService) {
        this.reportService = reportService;
        this.aiService = aiService;
        this.performanceService = performanceService;
        this.pdfReportService = pdfReportService;
        this.userService = userService;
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

    @GetMapping("/branch-comparison")
    @Operation(summary = "Compare claims and revenue across service centers and months")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getBranchComparison() {
        return ResponseEntity.ok(ApiResponse.success(pdfReportService.getBranchAndMonthlyComparison()));
    }

    @GetMapping(value = "/invoices/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'FINANCE_OFFICER', 'DISPATCHER', 'SC_STAFF')")
    @Operation(summary = "Download server-generated VAT Invoice PDF")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable Long id) {
        byte[] pdf = pdfReportService.generateInvoicePdf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("vinfast-invoice-" + id + ".pdf").build().toString())
                .body(pdf);
    }

    @GetMapping(value = "/claims/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'EVM_STAFF', 'SC_STAFF', 'SC_TECHNICIAN', 'FLEET_MANAGER')")
    @Operation(summary = "Download server-generated Warranty Claim Report PDF")
    public ResponseEntity<byte[]> downloadClaimPdf(@PathVariable Long id, Authentication auth) {
        boolean globalAccess = auth != null && auth.getAuthorities().stream().anyMatch(a -> {
            String role = a.getAuthority();
            return "ROLE_ADMIN".equals(role)
                    || "ROLE_SUPER_ADMIN".equals(role)
                    || "ROLE_EVM_STAFF".equals(role)
                    || "ROLE_FLEET_MANAGER".equals(role);
        });
        if (!globalAccess) {
            User user = auth != null ? userService.findByUsername(auth.getName()).orElse(null) : null;
            String center = pdfReportService.getClaimServiceCenter(id);
            if (user == null || user.getServiceCenter() == null || center == null
                    || !user.getServiceCenter().equalsIgnoreCase(center)) {
                throw new AccessDeniedException("Không có quyền tải biên bản của trung tâm dịch vụ khác");
            }
        }
        byte[] pdf = pdfReportService.generateWarrantyClaimPdf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("vinfast-warranty-claim-" + id + ".pdf").build().toString())
                .body(pdf);
    }
}
