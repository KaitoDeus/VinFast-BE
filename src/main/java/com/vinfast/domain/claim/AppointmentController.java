package com.vinfast.domain.claim;

import com.vinfast.common.dto.ApiResponse;
import com.vinfast.common.exception.ResourceNotFoundException;
import com.vinfast.domain.campaign.ServiceCampaign;
import com.vinfast.domain.campaign.ServiceCampaignRepository;
import com.vinfast.domain.vehicle.Vehicle;
import com.vinfast.domain.vehicle.VehicleRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/appointments")
@PreAuthorize("isAuthenticated()")
@Tag(name = "Service Appointments API", description = "Quản lý lịch hẹn bảo hành/bảo dưỡng tại trung tâm dịch vụ")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final AppointmentRepository appointmentRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceCampaignRepository campaignRepository;

    public AppointmentController(AppointmentService appointmentService,
                                 AppointmentRepository appointmentRepository,
                                 VehicleRepository vehicleRepository,
                                 ServiceCampaignRepository campaignRepository) {
        this.appointmentService = appointmentService;
        this.appointmentRepository = appointmentRepository;
        this.vehicleRepository = vehicleRepository;
        this.campaignRepository = campaignRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "List appointments")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> list(
            @RequestParam(required = false) String serviceCenter) {
        List<Appointment> items = (serviceCenter != null && !serviceCenter.isBlank())
                ? appointmentService.getForServiceCenter(serviceCenter)
                : appointmentRepository.findAll();
        return ResponseEntity.ok(ApiResponse.success(items.stream().map(this::toDto).toList()));
    }

    @PostMapping
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'EVM_STAFF', 'SC_STAFF', 'FLEET_MANAGER')")
    @Operation(summary = "Schedule appointment")
    public ResponseEntity<ApiResponse<Map<String, Object>>> create(@RequestBody CreateAppointmentRequest req) {
        Vehicle vehicle = vehicleRepository.findById(req.getVehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + req.getVehicleId()));
        ServiceCampaign campaign = req.getCampaignId() != null
                ? campaignRepository.findById(req.getCampaignId()).orElse(null)
                : null;
        Appointment appt = Appointment.builder()
                .vehicle(vehicle)
                .campaign(campaign)
                .appointmentDate(req.getAppointmentDate() != null ? req.getAppointmentDate() : LocalDateTime.now().plusDays(1))
                .serviceCenter(req.getServiceCenter() != null ? req.getServiceCenter() : "SC-HANOI-01")
                .notes(req.getNotes())
                .status(Appointment.AppointmentStatus.SCHEDULED)
                .build();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Đặt lịch hẹn thành công", toDto(appointmentService.schedule(appt))));
    }

    @PatchMapping("/{id}/status")
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'EVM_STAFF', 'SC_STAFF', 'SC_TECHNICIAN', 'FLEET_MANAGER')")
    @Operation(summary = "Update appointment status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateStatus(
            @PathVariable Long id,
            @RequestParam Appointment.AppointmentStatus status) {
        Appointment updated = appointmentService.updateStatus(id, status);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật trạng thái lịch hẹn thành công", toDto(updated)));
    }

    private Map<String, Object> toDto(Appointment a) {
        return Map.of(
                "id", a.getId(),
                "vehicleId", a.getVehicle() != null ? a.getVehicle().getId() : 0L,
                "vehicleVin", a.getVehicle() != null && a.getVehicle().getVin() != null ? a.getVehicle().getVin() : "",
                "vehicleModel", a.getVehicle() != null && a.getVehicle().getModel() != null ? a.getVehicle().getModel() : "",
                "campaignId", a.getCampaign() != null ? a.getCampaign().getId() : 0L,
                "campaignTitle", a.getCampaign() != null && a.getCampaign().getTitle() != null ? a.getCampaign().getTitle() : "",
                "appointmentDate", a.getAppointmentDate() != null ? a.getAppointmentDate().toString() : "",
                "status", a.getStatus() != null ? a.getStatus().name() : "SCHEDULED",
                "serviceCenter", a.getServiceCenter() != null ? a.getServiceCenter() : "",
                "notes", a.getNotes() != null ? a.getNotes() : ""
        );
    }

    @Data
    public static class CreateAppointmentRequest {
        @NotNull
        private Long vehicleId;
        private Long campaignId;
        private LocalDateTime appointmentDate;
        private String serviceCenter;
        private String notes;
    }
}
