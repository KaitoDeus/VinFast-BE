package com.vinfast.domain.campaign;

import com.vinfast.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/campaigns")
@Tag(name = "Campaign API", description = "Endpoints for managing service campaigns (recalls)")
public class CampaignRestController {

    private final ServiceCampaignService campaignService;

    public CampaignRestController(ServiceCampaignService campaignService) {
        this.campaignService = campaignService;
    }

    @GetMapping
    @Operation(summary = "Get all campaigns with pagination")
    public ResponseEntity<ApiResponse<List<ServiceCampaignDTO>>> getAllCampaigns(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<ServiceCampaign> campaigns = campaignService.findAll(
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return ResponseEntity.ok(ApiResponse.paginated(campaigns, ServiceCampaignDTO::fromEntity));
    }

    @GetMapping("/active")
    @Operation(summary = "Get active campaigns")
    public ResponseEntity<ApiResponse<List<ServiceCampaignDTO>>> getActiveCampaigns() {
        List<ServiceCampaignDTO> list = campaignService.findActiveCampaigns().stream()
                .map(ServiceCampaignDTO::fromEntity).toList();
        return ResponseEntity.ok(ApiResponse.success(list));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get campaign by ID")
    public ResponseEntity<ApiResponse<ServiceCampaignDTO>> getCampaignById(@PathVariable Long id) {
        return campaignService.findById(id)
                .map(c -> ResponseEntity.ok(ApiResponse.success(ServiceCampaignDTO.fromEntity(c))))
                .orElse(ResponseEntity.notFound().build());
    }
}
