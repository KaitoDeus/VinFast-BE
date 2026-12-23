package com.vinfast.domain.analytics;

import com.vinfast.common.enums.InvoiceStatus;
import com.vinfast.common.enums.PaymentMethod;
import com.vinfast.domain.claim.WarrantyClaim;
import com.vinfast.domain.claim.WarrantyClaimRepository;
import com.vinfast.domain.financial.Invoice;
import com.vinfast.domain.financial.InvoiceRepository;
import com.vinfast.domain.user.User;
import com.vinfast.domain.vehicle.Vehicle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PdfReportServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private WarrantyClaimRepository claimRepository;

    @InjectMocks
    private PdfReportService pdfReportService;

    @Test
    void generateInvoicePdf_returnsValidPdfBytes() {
        Invoice inv = Invoice.builder()
                .id(1L)
                .invoiceNumber("INV-2026-DEMO-01")
                .amount(new BigDecimal("3500000.00"))
                .status(InvoiceStatus.PENDING)
                .paymentMethod(PaymentMethod.VNPAY)
                .dueDate(LocalDate.of(2026, 12, 31))
                .client(User.builder().fullName("Nguyễn Văn A").email("a@vinfast.vn").build())
                .build();
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(inv));

        byte[] pdf = pdfReportService.generateInvoicePdf(1L);

        assertThat(pdf).hasSizeGreaterThan(500);
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }

    @Test
    void generateWarrantyClaimPdf_returnsValidPdfBytes() {
        WarrantyClaim claim = WarrantyClaim.builder()
                .id(7L)
                .claimNumber("WC-2026-007")
                .serviceCenter("SC-HANOI-01")
                .status(WarrantyClaim.ClaimStatus.COMPLETED)
                .failureDescription("Suy giảm dung lượng pin")
                .laborCost(new BigDecimal("500000"))
                .partsCost(new BigDecimal("2500000"))
                .totalCost(new BigDecimal("3000000"))
                .createdAt(LocalDateTime.of(2026, 12, 1, 9, 0))
                .vehicle(Vehicle.builder().model("VF8 Plus").vin("VF8E003400123456789").licensePlate("30K-888.88").build())
                .build();
        when(claimRepository.findById(7L)).thenReturn(Optional.of(claim));

        byte[] pdf = pdfReportService.generateWarrantyClaimPdf(7L);

        assertThat(pdf).hasSizeGreaterThan(500);
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }

    @Test
    @SuppressWarnings("unchecked")
    void getBranchAndMonthlyComparison_aggregatesRealData() {
        WarrantyClaim c1 = WarrantyClaim.builder()
                .serviceCenter("SC-HANOI-01")
                .status(WarrantyClaim.ClaimStatus.COMPLETED)
                .totalCost(new BigDecimal("2000000"))
                .createdAt(LocalDateTime.of(2026, 12, 5, 10, 0))
                .build();
        WarrantyClaim c2 = WarrantyClaim.builder()
                .serviceCenter("SC-HCMC-01")
                .status(WarrantyClaim.ClaimStatus.APPROVED)
                .totalCost(new BigDecimal("5000000"))
                .createdAt(LocalDateTime.of(2026, 12, 10, 10, 0))
                .build();
        Invoice i1 = Invoice.builder()
                .amount(new BigDecimal("8750000"))
                .createdAt(LocalDateTime.of(2026, 12, 15, 10, 0))
                .build();

        when(claimRepository.findAll()).thenReturn(List.of(c1, c2));
        when(invoiceRepository.findAll()).thenReturn(List.of(i1));

        Map<String, Object> result = pdfReportService.getBranchAndMonthlyComparison();
        List<Map<String, Object>> branches = (List<Map<String, Object>>) result.get("branches");
        List<Map<String, Object>> monthly = (List<Map<String, Object>>) result.get("monthly");

        assertThat(branches).hasSize(2);
        assertThat(branches.get(0).get("serviceCenter")).isEqualTo("SC-HCMC-01");
        assertThat(monthly).hasSize(1);
        assertThat(monthly.get(0).get("month")).isEqualTo("2026-12");
        assertThat(monthly.get(0).get("revenueVnd")).isEqualTo(new BigDecimal("8750000"));
        assertThat(monthly.get(0).get("warrantyCostVnd")).isEqualTo(new BigDecimal("7000000"));
    }
}
