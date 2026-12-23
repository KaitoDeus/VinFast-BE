package com.vinfast.domain.claim;

import com.vinfast.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * REST Controller for uploading, downloading, listing, and deleting claim attachments.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Claim Attachments", description = "REST APIs for Managing Diagnostic Photos, Videos, and Invoices")
public class AttachmentController {

    private final AttachmentService attachmentService;

    public AttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @PostMapping(value = "/claims/{claimId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    @PreAuthorize("hasAnyRole('SC_STAFF', 'SC_TECHNICIAN', 'EVM_STAFF', 'ADMIN')")
    @Operation(summary = "Upload Claim Attachment")
    public ResponseEntity<ApiResponse<Map<String, Object>>> uploadAttachment(
            @PathVariable Long claimId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "attachmentType", required = false) ClaimAttachment.AttachmentType attachmentType,
            @RequestParam(value = "description", required = false) String description,
            Authentication authentication) {

        String username = authentication != null ? authentication.getName() : null;
        ClaimAttachment attachment = attachmentService.uploadAttachment(claimId, file, attachmentType, description, username);
        return ResponseEntity.ok(ApiResponse.success("Tải tệp đính kèm thành công", toMap(attachment)));
    }

    @GetMapping("/attachments/{id}/download")
    @Operation(summary = "Download Attachment File")
    public ResponseEntity<Resource> downloadFile(@PathVariable Long id) {
        ClaimAttachment attachment = attachmentService.getAttachmentById(id);
        Resource resource = attachmentService.downloadAttachmentFile(id);
        String contentType = attachment.getFileType() != null ? attachment.getFileType() : "application/octet-stream";

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + attachment.getFileName() + "\"")
                .body(resource);
    }

    @GetMapping("/claims/{claimId}/attachments")
    @Transactional(readOnly = true)
    @Operation(summary = "List Claim Attachments")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getAttachmentsByClaim(@PathVariable Long claimId) {
        List<ClaimAttachment> attachments = attachmentService.getAttachmentsByClaimId(claimId);
        return ResponseEntity.ok(ApiResponse.success(attachments.stream().map(this::toMap).toList()));
    }

    @DeleteMapping("/attachments/{id}")
    @PreAuthorize("hasAnyRole('SC_STAFF', 'EVM_STAFF', 'ADMIN')")
    @Operation(summary = "Delete Attachment")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteAttachment(@PathVariable Long id) {
        attachmentService.deleteAttachment(id);
        return ResponseEntity.ok(ApiResponse.success("Đã xóa tệp đính kèm", Map.of("id", id)));
    }

    private Map<String, Object> toMap(ClaimAttachment a) {
        return Map.of(
                "id", a.getId(),
                "claimId", a.getWarrantyClaim().getId(),
                "fileName", a.getFileName() != null ? a.getFileName() : "",
                "fileType", a.getFileType() != null ? a.getFileType() : "",
                "fileSize", a.getFileSize() != null ? a.getFileSize() : 0L,
                "attachmentType", a.getAttachmentType() != null ? a.getAttachmentType().name() : "OTHER",
                "description", a.getDescription() != null ? a.getDescription() : "",
                "uploadedBy", a.getUploadedBy() != null ? a.getUploadedBy().getUsername() : "",
                "uploadedAt", a.getUploadedAt() != null ? a.getUploadedAt().toString() : ""
        );
    }
}
