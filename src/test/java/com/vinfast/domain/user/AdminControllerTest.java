package com.vinfast.domain.user;

import com.vinfast.common.config.SecurityConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminController.class)
@Import(SecurityConfig.class)
public class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private RoleRepository roleRepository;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private com.vinfast.common.config.JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private com.vinfast.domain.campaign.ServiceCampaignService campaignService;

    @MockitoBean
    private com.vinfast.domain.claim.WarrantyClaimService claimService;

    @MockitoBean
    private com.vinfast.domain.vehicle.VehicleService vehicleService;

    @MockitoBean
    private com.vinfast.domain.customer.CustomerService customerService;

    @MockitoBean
    private com.vinfast.domain.inventory.PartService partService;

    @MockitoBean
    private com.vinfast.domain.inventory.InventoryService inventoryService;

    @MockitoBean
    private com.vinfast.domain.analytics.ReportService reportService;

    @MockitoBean
    private com.vinfast.domain.audit.AuditLogService auditLogService;

    @BeforeEach
    void setUp() {
        when(userService.searchUsers(anyString(), any())).thenReturn(new org.springframework.data.domain.PageImpl<>(java.util.Collections.emptyList(), org.springframework.data.domain.PageRequest.of(0, 10), 0));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminAccess_WithAdminRole_Success() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    @WithMockUser(roles = "USER")
    void adminAccess_WithUserRole_Forbidden() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminAccess_Anonymous_Unauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isUnauthorized());
    }
}
