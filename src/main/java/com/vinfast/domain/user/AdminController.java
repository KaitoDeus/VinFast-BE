package com.vinfast.domain.user;

import com.vinfast.common.dto.ApiResponse;
import com.vinfast.domain.analytics.ReportService;
import com.vinfast.domain.audit.AuditLog;
import com.vinfast.domain.audit.AuditLogDTO;
import com.vinfast.domain.audit.AuditLogService;
import com.vinfast.domain.campaign.ServiceCampaign;
import com.vinfast.domain.campaign.ServiceCampaignDTO;
import com.vinfast.domain.campaign.ServiceCampaignService;
import com.vinfast.domain.claim.WarrantyClaim;
import com.vinfast.domain.claim.WarrantyClaimResponseDTO;
import com.vinfast.domain.claim.WarrantyClaimService;
import com.vinfast.domain.customer.Customer;
import com.vinfast.domain.customer.CustomerService;
import com.vinfast.domain.inventory.InventoryDTO;
import com.vinfast.domain.inventory.InventoryService;
import com.vinfast.domain.inventory.Part;
import com.vinfast.domain.inventory.PartService;
import com.vinfast.domain.user.dto.AdminUserDTO;
import com.vinfast.domain.vehicle.Vehicle;
import com.vinfast.domain.vehicle.VehicleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure REST Controller for Admin operations (/api/v1/admin/*), standardized with ApiResponse & DTOs.
 */
@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin REST API", description = "REST APIs for system administration, user management, and global domain administration")
public class AdminController {

    private final UserService userService;
    private final RoleRepository roleRepository;
    private final ServiceCampaignService campaignService;
    private final WarrantyClaimService claimService;
    private final VehicleService vehicleService;
    private final CustomerService customerService;
    private final PartService partService;
    private final InventoryService inventoryService;
    private final ReportService reportService;
    private final AuditLogService auditLogService;

    public AdminController(UserService userService,
                           RoleRepository roleRepository,
                           ServiceCampaignService campaignService,
                           WarrantyClaimService claimService,
                           VehicleService vehicleService,
                           CustomerService customerService,
                           PartService partService,
                           InventoryService inventoryService,
                           ReportService reportService,
                           AuditLogService auditLogService) {
        this.userService = userService;
        this.roleRepository = roleRepository;
        this.campaignService = campaignService;
        this.claimService = claimService;
        this.vehicleService = vehicleService;
        this.customerService = customerService;
        this.partService = partService;
        this.inventoryService = inventoryService;
        this.reportService = reportService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/stats")
    @Operation(summary = "Admin dashboard statistics", description = "Retrieve global system statistics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAdminStats() {
        Map<String, Object> stats = new HashMap<>(reportService.getDashboardStats());
        stats.put("claimStats", reportService.getClaimStatsByStatus());
        stats.put("campaignStats", reportService.getCampaignStatsByStatus());
        stats.put("vehicleStats", reportService.getVehicleStatsByStatus());
        return ResponseEntity.ok(ApiResponse.success(stats));
    }

    // ==========================================
    // USER MANAGEMENT
    // ==========================================

    @GetMapping("/users")
    @Operation(summary = "List users", description = "Retrieve a paginated list of all system users")
    public ResponseEntity<ApiResponse<List<AdminUserDTO>>> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search) {
        Page<User> users = userService.searchUsers(
                search != null ? search : "",
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.paginated(users, AdminUserDTO::fromEntity));
    }

    @GetMapping("/roles")
    @Operation(summary = "List roles", description = "Retrieve available system roles")
    public ResponseEntity<ApiResponse<List<String>>> listRoles() {
        return ResponseEntity.ok(ApiResponse.success(roleRepository.findAll().stream().map(Role::getName).sorted().toList()));
    }

    @PostMapping("/users")
    @Operation(summary = "Create user", description = "Create a new system user with specified roles")
    public ResponseEntity<ApiResponse<AdminUserDTO>> createUser(
            @Valid @RequestBody User user,
            @RequestParam(required = false) List<String> roleNames) {
        Set<String> roles = roleNames != null ? new HashSet<>(roleNames) : new HashSet<>();
        User createdUser = userService.createUser(user, roles);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo người dùng thành công", AdminUserDTO.fromEntity(createdUser)));
    }

    @GetMapping("/users/{id}")
    @Operation(summary = "Get user details", description = "Retrieve a user by ID")
    public ResponseEntity<ApiResponse<AdminUserDTO>> getUser(@PathVariable Long id) {
        User user = userService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return ResponseEntity.ok(ApiResponse.success(AdminUserDTO.fromEntity(user)));
    }

    @PutMapping("/users/{id}")
    @Operation(summary = "Update user", description = "Update user profile details")
    public ResponseEntity<ApiResponse<AdminUserDTO>> updateUser(@PathVariable Long id, @Valid @RequestBody User user) {
        User updatedUser = userService.updateUser(id, user);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật người dùng thành công", AdminUserDTO.fromEntity(updatedUser)));
    }

    @PostMapping("/users/{id}/toggle")
    @Operation(summary = "Toggle user active status", description = "Enable or disable a user account")
    public ResponseEntity<ApiResponse<Void>> toggleUserStatus(@PathVariable Long id) {
        userService.toggleUserStatus(id);
        return ResponseEntity.ok(ApiResponse.success("Đã cập nhật trạng thái tài khoản", null));
    }

    @DeleteMapping("/users/{id}")
    @Operation(summary = "Delete user", description = "Delete a user account by ID")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(ApiResponse.success("Đã xóa tài khoản", null));
    }

    // ==========================================
    // CAMPAIGN MANAGEMENT (/api/v1/admin/campaigns)
    // ==========================================

    @GetMapping("/campaigns")
    public ResponseEntity<ApiResponse<List<ServiceCampaignDTO>>> listCampaigns(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search) {
        Page<ServiceCampaign> campaigns = campaignService.searchCampaigns(
                search, PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.paginated(campaigns, ServiceCampaignDTO::fromEntity));
    }

    @PostMapping("/campaigns")
    public ResponseEntity<ApiResponse<ServiceCampaignDTO>> createCampaign(
            @Valid @RequestBody ServiceCampaign campaign,
            Authentication auth) {
        Long createdById = userService.findByUsername(auth.getName()).map(User::getId).orElse(null);
        ServiceCampaign created = campaignService.createCampaign(campaign, createdById);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo chiến dịch thành công", ServiceCampaignDTO.fromEntity(created)));
    }

    @GetMapping("/campaigns/{id}")
    public ResponseEntity<ApiResponse<ServiceCampaignDTO>> getCampaign(@PathVariable Long id) {
        ServiceCampaign campaign = campaignService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Campaign not found"));
        return ResponseEntity.ok(ApiResponse.success(ServiceCampaignDTO.fromEntity(campaign)));
    }

    @PutMapping("/campaigns/{id}")
    public ResponseEntity<ApiResponse<ServiceCampaignDTO>> updateCampaign(
            @PathVariable Long id,
            @Valid @RequestBody ServiceCampaign campaign) {
        ServiceCampaign updated = campaignService.updateCampaign(id, campaign);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật chiến dịch thành công", ServiceCampaignDTO.fromEntity(updated)));
    }

    // ==========================================
    // CLAIMS MANAGEMENT (/api/v1/admin/claims)
    // ==========================================

    @GetMapping("/claims")
    public ResponseEntity<ApiResponse<List<WarrantyClaimResponseDTO>>> listClaims(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<WarrantyClaim> claims = claimService.findAll(PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.paginated(claims, WarrantyClaimResponseDTO::fromEntity));
    }

    @GetMapping("/claims/{id}")
    public ResponseEntity<ApiResponse<WarrantyClaimResponseDTO>> getClaim(@PathVariable Long id) {
        WarrantyClaim claim = claimService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Claim not found"));
        return ResponseEntity.ok(ApiResponse.success(WarrantyClaimResponseDTO.fromEntity(claim)));
    }

    @PostMapping("/claims/{id}/approve")
    public ResponseEntity<ApiResponse<WarrantyClaimResponseDTO>> approveClaim(@PathVariable Long id, Authentication auth) {
        Long reviewerId = userService.findByUsername(auth.getName()).map(User::getId).orElse(null);
        WarrantyClaim claim = claimService.approveClaim(id, reviewerId);
        return ResponseEntity.ok(ApiResponse.success("Duyệt yêu cầu thành công", WarrantyClaimResponseDTO.fromEntity(claim)));
    }

    @PostMapping("/claims/{id}/reject")
    public ResponseEntity<ApiResponse<WarrantyClaimResponseDTO>> rejectClaim(
            @PathVariable Long id,
            @RequestParam String rejectionReason,
            Authentication auth) {
        Long reviewerId = userService.findByUsername(auth.getName()).map(User::getId).orElse(null);
        WarrantyClaim claim = claimService.rejectClaim(id, reviewerId, rejectionReason);
        return ResponseEntity.ok(ApiResponse.success("Đã từ chối yêu cầu", WarrantyClaimResponseDTO.fromEntity(claim)));
    }

    // ==========================================
    // VEHICLE & CUSTOMER SUMMARY
    // ==========================================

    @GetMapping("/vehicles")
    public ResponseEntity<ApiResponse<List<Vehicle>>> listVehicles(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search) {
        Page<Vehicle> vehicles = vehicleService.searchVehicles(
                search != null ? search : "",
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.paginated(vehicles, v -> v));
    }

    @GetMapping("/vehicles/{id}")
    public ResponseEntity<ApiResponse<Vehicle>> getVehicle(@PathVariable Long id) {
        Vehicle vehicle = vehicleService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found"));
        return ResponseEntity.ok(ApiResponse.success(vehicle));
    }

    @GetMapping("/customers")
    public ResponseEntity<ApiResponse<List<Customer>>> listCustomers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search) {
        Page<Customer> customers = customerService.searchCustomers(
                search != null ? search : "",
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.paginated(customers, c -> c));
    }

    // ==========================================
    // PARTS, INVENTORY & AUDIT LOGS
    // ==========================================

    @GetMapping("/parts")
    public ResponseEntity<ApiResponse<List<InventoryDTO.PartDTO>>> listParts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search) {
        Page<Part> parts = partService.searchParts(search, PageRequest.of(page, size, Sort.by("name")));
        return ResponseEntity.ok(ApiResponse.paginated(parts, InventoryDTO.PartDTO::fromEntity));
    }

    @GetMapping("/inventory")
    public ResponseEntity<ApiResponse<List<InventoryDTO>>> listInventory() {
        return ResponseEntity.ok(ApiResponse.success(
                inventoryService.findAll().stream().map(InventoryDTO::fromEntity).toList()));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<List<AuditLogDTO>>> listAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<AuditLog> auditLogs = auditLogService.findAll(PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.paginated(auditLogs, AuditLogDTO::fromEntity));
    }
}
