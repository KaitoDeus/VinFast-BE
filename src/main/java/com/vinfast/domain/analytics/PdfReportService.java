package com.vinfast.domain.analytics;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.vinfast.domain.claim.WarrantyClaim;
import com.vinfast.domain.claim.WarrantyClaimRepository;
import com.vinfast.domain.financial.Invoice;
import com.vinfast.domain.financial.InvoiceRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

@Service
public class PdfReportService {

    private static final Color BRAND_BLUE = new Color(20, 100, 244);
    private static final Color HEADER_BG = new Color(241, 245, 249);
    private static final Color BORDER_GRAY = new Color(203, 213, 225);
    private static final Color TEXT_MUTED = new Color(71, 85, 105);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final String[] UNICODE_FONT_CANDIDATES = {
            "/usr/share/fonts/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:\\Windows\\Fonts\\arial.ttf"
    };

    private final InvoiceRepository invoiceRepository;
    private final WarrantyClaimRepository claimRepository;

    public PdfReportService(InvoiceRepository invoiceRepository,
                            WarrantyClaimRepository claimRepository) {
        this.invoiceRepository = invoiceRepository;
        this.claimRepository = claimRepository;
    }

    @Transactional(readOnly = true)
    public byte[] generateInvoicePdf(Long invoiceId) {
        Invoice inv = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new EntityNotFoundException("Invoice not found: " + invoiceId));

        FontSet fonts = loadFonts();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 42, 42, 42, 42);
            PdfWriter.getInstance(doc, out);
            doc.open();

            addBrandHeader(doc, fonts, "HÓA ĐƠN GIÁ TRỊ GIA TĂNG (VAT)",
                    "Mã hóa đơn: " + safe(inv.getInvoiceNumber()));

            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setSpacingBefore(14);
            meta.setWidths(new float[]{1.1f, 1.9f});

            String clientName = inv.getClient() != null ? safe(inv.getClient().getFullName()) : "Khách hàng VinFast";
            String clientEmail = inv.getClient() != null ? safe(inv.getClient().getEmail()) : "—";
            String bookingCode = inv.getBooking() != null ? safe(inv.getBooking().getBookingCode()) : "—";
            String vehicleDesc = (inv.getBooking() != null && inv.getBooking().getVehicle() != null)
                    ? safe(inv.getBooking().getVehicle().getModel()) + " (" + safe(inv.getBooking().getVehicle().getLicensePlate()) + ")"
                    : "—";

            addRow(meta, fonts, "Khách hàng", clientName);
            addRow(meta, fonts, "Email liên hệ", clientEmail);
            addRow(meta, fonts, "Mã đặt xe", bookingCode);
            addRow(meta, fonts, "Phương tiện", vehicleDesc);
            addRow(meta, fonts, "Phương thức thanh toán", inv.getPaymentMethod() != null ? inv.getPaymentMethod().name() : "—");
            addRow(meta, fonts, "Trạng thái", inv.getStatus() != null ? inv.getStatus().name() : "—");
            addRow(meta, fonts, "Hạn thanh toán", inv.getDueDate() != null ? inv.getDueDate().format(DATE_FMT) : "—");
            addRow(meta, fonts, "Ngày thanh toán", inv.getPaidDate() != null ? inv.getPaidDate().format(DATE_FMT) : "Chưa thanh toán");
            doc.add(meta);

            BigDecimal total = inv.getAmount() != null ? inv.getAmount() : BigDecimal.ZERO;
            BigDecimal preTax = total.divide(new BigDecimal("1.10"), 0, java.math.RoundingMode.HALF_UP);
            BigDecimal vat = total.subtract(preTax);

            PdfPTable totals = new PdfPTable(2);
            totals.setWidthPercentage(100);
            totals.setSpacingBefore(18);
            totals.setWidths(new float[]{2.2f, 1.0f});
            addHeaderCell(totals, fonts, "Nội dung thanh toán");
            addHeaderCell(totals, fonts, "Số tiền (VNĐ)");
            addRow(totals, fonts, "Giá trị dịch vụ trước thuế (VAT 10%)", formatVnd(preTax));
            addRow(totals, fonts, "Thuế giá trị gia tăng (VAT 10%)", formatVnd(vat));
            addRow(totals, fonts, "TỔNG THANH TOÁN", formatVnd(total), true);
            doc.add(totals);

            addSignatureFooter(doc, fonts, "Đại diện khách hàng", "Đại diện VinFast");
            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate invoice PDF", ex);
        }
    }

    @Transactional(readOnly = true)
    public String getClaimServiceCenter(Long claimId) {
        return claimRepository.findById(claimId)
                .map(WarrantyClaim::getServiceCenter)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public byte[] generateWarrantyClaimPdf(Long claimId) {
        WarrantyClaim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new EntityNotFoundException("Warranty claim not found: " + claimId));

        FontSet fonts = loadFonts();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 42, 42, 42, 42);
            PdfWriter.getInstance(doc, out);
            doc.open();

            addBrandHeader(doc, fonts, "BIÊN BẢN BẢO HÀNH DỊCH VỤ",
                    "Mã hồ sơ: " + safe(claim.getClaimNumber()));

            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setSpacingBefore(14);
            meta.setWidths(new float[]{1.2f, 1.8f});

            String model = claim.getVehicle() != null ? safe(claim.getVehicle().getModel()) : "—";
            String vin = claim.getVehicle() != null ? safe(claim.getVehicle().getVin()) : "—";
            String plate = claim.getVehicle() != null ? safe(claim.getVehicle().getLicensePlate()) : "—";
            String techName = claim.getTechnician() != null ? safe(claim.getTechnician().getFullName()) : "Chưa phân công";

            addRow(meta, fonts, "Dòng xe", model);
            addRow(meta, fonts, "Số khung (VIN)", vin);
            addRow(meta, fonts, "Biển số", plate);
            addRow(meta, fonts, "Trung tâm dịch vụ", safe(claim.getServiceCenter()));
            addRow(meta, fonts, "Số km ghi nhận", claim.getMileageAtClaim() != null ? claim.getMileageAtClaim() + " km" : "—");
            addRow(meta, fonts, "Kỹ thuật viên phụ trách", techName);
            addRow(meta, fonts, "Trạng thái hồ sơ", claim.getStatus() != null ? claim.getStatus().name() : "—");
            addRow(meta, fonts, "Ngày tạo", claim.getCreatedAt() != null ? claim.getCreatedAt().format(DATETIME_FMT) : "—");
            addRow(meta, fonts, "Ngày hoàn tất", claim.getCompletedAt() != null ? claim.getCompletedAt().format(DATETIME_FMT) : "Đang xử lý");
            doc.add(meta);

            Paragraph descTitle = new Paragraph("Chi tiết kỹ thuật", fonts.section);
            descTitle.setSpacingBefore(16);
            descTitle.setSpacingAfter(6);
            doc.add(descTitle);

            PdfPTable notes = new PdfPTable(2);
            notes.setWidthPercentage(100);
            notes.setWidths(new float[]{1.2f, 1.8f});
            addRow(notes, fonts, "Mô tả sự cố", safe(claim.getFailureDescription()));
            addRow(notes, fonts, "Ghi chú chẩn đoán", safe(claim.getDiagnosisNotes()));
            addRow(notes, fonts, "Phương án sửa chữa", safe(claim.getRepairDescription()));
            if (claim.getRejectionReason() != null && !claim.getRejectionReason().isBlank()) {
                addRow(notes, fonts, "Lý do từ chối", claim.getRejectionReason());
            }
            doc.add(notes);

            BigDecimal labor = claim.getLaborCost() != null ? claim.getLaborCost() : BigDecimal.ZERO;
            BigDecimal parts = claim.getPartsCost() != null ? claim.getPartsCost() : BigDecimal.ZERO;
            BigDecimal total = claim.getTotalCost() != null ? claim.getTotalCost() : labor.add(parts);

            PdfPTable costs = new PdfPTable(2);
            costs.setWidthPercentage(100);
            costs.setSpacingBefore(16);
            costs.setWidths(new float[]{2.2f, 1.0f});
            addHeaderCell(costs, fonts, "Hạng mục chi phí bảo hành");
            addHeaderCell(costs, fonts, "Số tiền (VNĐ)");
            addRow(costs, fonts, "Chi phí nhân công", formatVnd(labor));
            addRow(costs, fonts, "Chi phí linh kiện thay thế", formatVnd(parts));
            addRow(costs, fonts, "TỔNG CHI PHÍ BẢO HÀNH", formatVnd(total), true);
            doc.add(costs);

            addSignatureFooter(doc, fonts, "Kỹ thuật viên / SC", "Quản lý trung tâm / Khách hàng");
            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate warranty claim PDF", ex);
        }
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getBranchAndMonthlyComparison() {
        List<WarrantyClaim> claims = claimRepository.findAll();
        List<Invoice> invoices = invoiceRepository.findAll();

        Map<String, BranchAgg> branchMap = new TreeMap<>();
        Map<String, MonthAgg> monthMap = new TreeMap<>();

        for (WarrantyClaim c : claims) {
            String branch = (c.getServiceCenter() == null || c.getServiceCenter().isBlank())
                    ? "UNASSIGNED"
                    : c.getServiceCenter();
            BranchAgg b = branchMap.computeIfAbsent(branch, k -> new BranchAgg(k));
            b.claimCount++;
            if (c.getStatus() == WarrantyClaim.ClaimStatus.COMPLETED || c.getStatus() == WarrantyClaim.ClaimStatus.CLOSED) {
                b.completedCount++;
            }
            if (c.getStatus() == WarrantyClaim.ClaimStatus.APPROVED || c.getStatus() == WarrantyClaim.ClaimStatus.IN_PROGRESS) {
                b.approvedCount++;
            }
            if (c.getTotalCost() != null) {
                b.totalCostVnd = b.totalCostVnd.add(c.getTotalCost());
            }

            if (c.getCreatedAt() != null) {
                String ym = c.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM"));
                MonthAgg m = monthMap.computeIfAbsent(ym, MonthAgg::new);
                m.claimCount++;
                if (c.getTotalCost() != null) {
                    m.warrantyCostVnd = m.warrantyCostVnd.add(c.getTotalCost());
                }
            }
        }

        for (Invoice i : invoices) {
            if (i.getCreatedAt() != null) {
                String ym = i.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM"));
                MonthAgg m = monthMap.computeIfAbsent(ym, MonthAgg::new);
                m.invoiceCount++;
                if (i.getAmount() != null) {
                    m.revenueVnd = m.revenueVnd.add(i.getAmount());
                }
            }
        }

        List<Map<String, Object>> branches = new ArrayList<>();
        branchMap.values().stream()
                .sorted(Comparator.comparing((BranchAgg b) -> b.totalCostVnd).reversed())
                .forEach(b -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("serviceCenter", b.serviceCenter);
                    row.put("claimCount", b.claimCount);
                    row.put("approvedCount", b.approvedCount);
                    row.put("completedCount", b.completedCount);
                    row.put("totalCostVnd", b.totalCostVnd);
                    branches.add(row);
                });

        List<Map<String, Object>> monthly = new ArrayList<>();
        for (MonthAgg m : monthMap.values()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("month", m.month);
            row.put("invoiceCount", m.invoiceCount);
            row.put("revenueVnd", m.revenueVnd);
            row.put("claimCount", m.claimCount);
            row.put("warrantyCostVnd", m.warrantyCostVnd);
            monthly.add(row);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("branches", branches);
        out.put("monthly", monthly);
        return out;
    }

    private void addBrandHeader(Document doc, FontSet fonts, String title, String subtitle) throws Exception {
        Paragraph brand = new Paragraph("VINFAST", fonts.brand);
        doc.add(brand);
        Paragraph heading = new Paragraph(title, fonts.title);
        heading.setSpacingBefore(4);
        doc.add(heading);
        Paragraph sub = new Paragraph(subtitle, fonts.muted);
        sub.setSpacingAfter(8);
        doc.add(sub);

        PdfPTable line = new PdfPTable(1);
        line.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell(new Phrase(""));
        cell.setFixedHeight(2f);
        cell.setBackgroundColor(BRAND_BLUE);
        cell.setBorder(PdfPCell.NO_BORDER);
        line.addCell(cell);
        doc.add(line);
    }

    private void addHeaderCell(PdfPTable table, FontSet fonts, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, fonts.bold));
        cell.setBackgroundColor(HEADER_BG);
        cell.setBorderColor(BORDER_GRAY);
        cell.setPadding(8);
        table.addCell(cell);
    }

    private void addRow(PdfPTable table, FontSet fonts, String label, String value) {
        addRow(table, fonts, label, value, false);
    }

    private void addRow(PdfPTable table, FontSet fonts, String label, String value, boolean highlight) {
        Font fLabel = highlight ? fonts.bold : fonts.regular;
        Font fVal = highlight ? fonts.bold : fonts.regular;

        PdfPCell c1 = new PdfPCell(new Phrase(label, fLabel));
        c1.setBorderColor(BORDER_GRAY);
        c1.setPadding(7);
        if (highlight) c1.setBackgroundColor(HEADER_BG);
        table.addCell(c1);

        PdfPCell c2 = new PdfPCell(new Phrase(value, fVal));
        c2.setBorderColor(BORDER_GRAY);
        c2.setPadding(7);
        if (highlight) c2.setBackgroundColor(HEADER_BG);
        table.addCell(c2);
    }

    private void addSignatureFooter(Document doc, FontSet fonts, String leftLabel, String rightLabel) throws Exception {
        PdfPTable sig = new PdfPTable(2);
        sig.setWidthPercentage(100);
        sig.setSpacingBefore(36);

        PdfPCell left = new PdfPCell();
        left.setBorder(PdfPCell.NO_BORDER);
        Paragraph lp = new Paragraph(leftLabel + "\n(Ký, ghi rõ họ tên)", fonts.muted);
        lp.setAlignment(Element.ALIGN_CENTER);
        left.addElement(lp);
        sig.addCell(left);

        PdfPCell right = new PdfPCell();
        right.setBorder(PdfPCell.NO_BORDER);
        Paragraph rp = new Paragraph(rightLabel + "\n(Ký, đóng dấu)", fonts.muted);
        rp.setAlignment(Element.ALIGN_CENTER);
        right.addElement(rp);
        sig.addCell(right);

        doc.add(sig);
    }

    private FontSet loadFonts() {
        for (String path : UNICODE_FONT_CANDIDATES) {
            File f = new File(path);
            if (f.exists()) {
                try {
                    BaseFont bf = BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                    return new FontSet(
                            new Font(bf, 18, Font.BOLD, BRAND_BLUE),
                            new Font(bf, 15, Font.BOLD, Color.BLACK),
                            new Font(bf, 12, Font.BOLD, Color.BLACK),
                            new Font(bf, 10, Font.BOLD, Color.BLACK),
                            new Font(bf, 10, Font.NORMAL, Color.BLACK),
                            new Font(bf, 9, Font.NORMAL, TEXT_MUTED)
                    );
                } catch (Exception ignored) {
                    // try next font candidate
                }
            }
        }
        return new FontSet(
                new Font(Font.HELVETICA, 18, Font.BOLD, BRAND_BLUE),
                new Font(Font.HELVETICA, 15, Font.BOLD, Color.BLACK),
                new Font(Font.HELVETICA, 12, Font.BOLD, Color.BLACK),
                new Font(Font.HELVETICA, 10, Font.BOLD, Color.BLACK),
                new Font(Font.HELVETICA, 10, Font.NORMAL, Color.BLACK),
                new Font(Font.HELVETICA, 9, Font.NORMAL, TEXT_MUTED)
        );
    }

    private static String safe(String val) {
        return (val == null || val.isBlank()) ? "—" : val;
    }

    private static String formatVnd(BigDecimal amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"));
        symbols.setGroupingSeparator('.');
        DecimalFormat df = new DecimalFormat("#,##0", symbols);
        return df.format(amount) + " VND";
    }

    private record FontSet(Font brand, Font title, Font section, Font bold, Font regular, Font muted) {}

    private static class BranchAgg {
        final String serviceCenter;
        int claimCount;
        int approvedCount;
        int completedCount;
        BigDecimal totalCostVnd = BigDecimal.ZERO;
        BranchAgg(String sc) { this.serviceCenter = sc; }
    }

    private static class MonthAgg {
        final String month;
        int invoiceCount;
        BigDecimal revenueVnd = BigDecimal.ZERO;
        int claimCount;
        BigDecimal warrantyCostVnd = BigDecimal.ZERO;
        MonthAgg(String m) { this.month = m; }
    }
}
