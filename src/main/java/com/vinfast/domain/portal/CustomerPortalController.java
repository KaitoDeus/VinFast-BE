package com.vinfast.domain.portal;

import com.vinfast.common.dto.ApiResponse;
import com.vinfast.common.exception.ResourceNotFoundException;
import com.vinfast.domain.claim.*;
import com.vinfast.domain.preorder.PreOrder;
import com.vinfast.domain.preorder.PreOrderRepository;
import com.vinfast.domain.vehicle.Vehicle;
import com.vinfast.domain.vehicle.VehicleRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/portal")
@Tag(name = "Customer Portal (Public)", description = "Cổng khách hàng tự tra cứu bảo hành theo VIN, xem tiến độ claim và đặt lịch bảo dưỡng")
public class CustomerPortalController {

    private final VehicleRepository vehicleRepository;
    private final WarrantyClaimRepository claimRepository;
    private final WarrantyPolicyRepository policyRepository;
    private final AppointmentService appointmentService;
    private final PreOrderRepository preOrderRepository;

    public CustomerPortalController(VehicleRepository vehicleRepository,
                                    WarrantyClaimRepository claimRepository,
                                    WarrantyPolicyRepository policyRepository,
                                    AppointmentService appointmentService,
                                    PreOrderRepository preOrderRepository) {
        this.vehicleRepository = vehicleRepository;
        this.claimRepository = claimRepository;
        this.policyRepository = policyRepository;
        this.appointmentService = appointmentService;
        this.preOrderRepository = preOrderRepository;
    }

    @GetMapping("/warranty-lookup")
    @Transactional(readOnly = true)
    @Operation(summary = "Tra cứu bảo hành & tiến độ claim theo VIN (không lộ PII chủ xe)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> lookupByVin(@RequestParam String vin) {
        String cleanVin = vin == null ? "" : vin.trim().toUpperCase();
        if (cleanVin.length() < 5) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Vui lòng nhập tối thiểu 5 ký tự số VIN.", "INVALID_VIN"));
        }

        Vehicle vehicle = vehicleRepository.findByVin(cleanVin)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy xe với số VIN: " + cleanVin));

        String modelHint = (vehicle.getModelName() != null ? vehicle.getModelName() : vehicle.getModel() != null ? vehicle.getModel() : "").toLowerCase();

        List<Map<String, Object>> policies = policyRepository.findByIsActiveTrue().stream()
                .filter(p -> {
                    if (p.getApplicableModels() == null || p.getApplicableModels().isBlank()) return true;
                    String models = p.getApplicableModels().toLowerCase();
                    return models.contains("all") || (!modelHint.isEmpty() && models.contains(modelHint.split(" ")[0]));
                })
                .map(p -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", p.getId());
                    m.put("name", p.getName());
                    m.put("coverageType", p.getCoverageType() != null ? p.getCoverageType().name() : "");
                    m.put("durationMonths", p.getDurationMonths());
                    m.put("mileageLimit", p.getMileageLimit() != null ? p.getMileageLimit() : 0);
                    m.put("description", p.getDescription() != null ? p.getDescription() : "");
                    return m;
                })
                .toList();

        List<Map<String, Object>> claims = claimRepository.findByVehicleId(vehicle.getId()).stream()
                .sorted(Comparator.comparing(WarrantyClaim::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("claimNumber", c.getClaimNumber());
                    m.put("status", c.getStatus() != null ? c.getStatus().name() : "DRAFT");
                    m.put("serviceCenter", c.getServiceCenter() != null ? c.getServiceCenter() : "");
                    m.put("failureDescription", c.getFailureDescription() != null ? c.getFailureDescription() : "");
                    m.put("totalCost", c.getTotalCost() != null ? c.getTotalCost() : 0);
                    m.put("submittedAt", c.getSubmittedAt() != null ? c.getSubmittedAt().toString() : "");
                    m.put("completedAt", c.getCompletedAt() != null ? c.getCompletedAt().toString() : "");
                    return m;
                })
                .toList();

        Map<String, Object> vSummary = new LinkedHashMap<>();
        vSummary.put("vin", vehicle.getVin());
        vSummary.put("brand", vehicle.getBrand() != null ? vehicle.getBrand() : vehicle.getMake());
        vSummary.put("model", vehicle.getModelName() != null && !vehicle.getModelName().isBlank() ? vehicle.getModelName() : vehicle.getModel());
        vSummary.put("carType", vehicle.getCarType() != null ? vehicle.getCarType().name() : "SUV");
        vSummary.put("year", vehicle.getYear());
        vSummary.put("color", vehicle.getColor());
        vSummary.put("licensePlate", vehicle.getLicensePlate());
        vSummary.put("mileage", vehicle.getMileage() != null ? vehicle.getMileage() : 0);
        vSummary.put("warrantyStartDate", vehicle.getWarrantyStartDate() != null ? vehicle.getWarrantyStartDate().toString() : "");
        vSummary.put("warrantyEndDate", vehicle.getWarrantyEndDate() != null ? vehicle.getWarrantyEndDate().toString() : "");
        vSummary.put("underWarranty", vehicle.isUnderWarranty());
        vSummary.put("heroImageUrl", vehicle.getHeroImageUrl() != null ? vehicle.getHeroImageUrl() : "/cars/vf8.jpg");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("vehicle", vSummary);
        payload.put("policies", policies);
        payload.put("claims", claims);
        return ResponseEntity.ok(ApiResponse.success(payload));
    }

    @GetMapping("/preorder-lookup")
    @Transactional(readOnly = true)
    @Operation(summary = "Tra cứu trạng thái đơn đặt cọc B2C bằng mã đơn và email")
    public ResponseEntity<ApiResponse<Map<String, Object>>> lookupPreOrder(
            @RequestParam String code,
            @RequestParam String email) {
        PreOrder po = preOrderRepository.findByPreorderCode(code.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt cọc: " + code));
        if (po.getEmail() == null || !po.getEmail().equalsIgnoreCase(email.trim())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Email không khớp với mã đơn đặt cọc.", "PREORDER_EMAIL_MISMATCH"));
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("preorderCode", po.getPreorderCode());
        m.put("numericId", po.getId());
        m.put("fullName", po.getFullName());
        m.put("scooterModel", po.getScooterModel());
        m.put("color", po.getColor());
        m.put("depositAmount", po.getDepositAmount());
        m.put("status", po.getStatus());
        m.put("createdAt", po.getCreatedAt() != null ? po.getCreatedAt().toString() : "");
        return ResponseEntity.ok(ApiResponse.success(m));
    }

    @PostMapping("/appointments")
    @Transactional
    @Operation(summary = "Khách hàng tự đặt lịch bảo dưỡng/bảo hành theo số VIN")
    public ResponseEntity<ApiResponse<Map<String, Object>>> bookAppointment(@Valid @RequestBody PortalAppointmentRequest req) {
        String cleanVin = req.getVin().trim().toUpperCase();
        Vehicle vehicle = vehicleRepository.findByVin(cleanVin)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy xe với số VIN: " + cleanVin));

        LocalDateTime apptDate = req.getAppointmentDate() != null
                ? req.getAppointmentDate()
                : LocalDateTime.now().plusDays(2).withHour(9).withMinute(0).withSecond(0).withNano(0);

        String combinedNotes = String.format("[Portal] %s%s",
                req.getContactPhone() != null && !req.getContactPhone().isBlank() ? "SĐT: " + req.getContactPhone().trim() + " — " : "",
                req.getNotes() != null ? req.getNotes().trim() : "Đăng ký bảo dưỡng định kỳ");

        Appointment saved = appointmentService.schedule(Appointment.builder()
                .vehicle(vehicle)
                .appointmentDate(apptDate)
                .serviceCenter(req.getServiceCenter() != null && !req.getServiceCenter().isBlank() ? req.getServiceCenter().trim() : "SC-HANOI-01")
                .notes(combinedNotes)
                .status(Appointment.AppointmentStatus.SCHEDULED)
                .build());

        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", saved.getId());
        dto.put("vin", vehicle.getVin());
        dto.put("serviceCenter", saved.getServiceCenter());
        dto.put("appointmentDate", saved.getAppointmentDate().toString());
        dto.put("status", saved.getStatus().name());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Đặt lịch bảo dưỡng thành công", dto));
    }

    @Data
    public static class PortalAppointmentRequest {
        @NotBlank(message = "VIN is required")
        private String vin;

        @Size(max = 60)
        private String serviceCenter;

        private LocalDateTime appointmentDate;

        @Size(max = 30)
        private String contactPhone;

        @Size(max = 500)
        private String notes;
    }
}
