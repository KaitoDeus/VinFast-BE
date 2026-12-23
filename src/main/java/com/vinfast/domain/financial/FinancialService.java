package com.vinfast.domain.financial;

import com.vinfast.common.config.CacheConfig;
import com.vinfast.common.enums.ExpenseCategory;
import com.vinfast.common.enums.InvoiceStatus;
import com.vinfast.common.enums.PaymentMethod;
import com.vinfast.domain.booking.Booking;
import com.vinfast.domain.booking.BookingRepository;
import com.vinfast.domain.user.User;
import com.vinfast.domain.user.UserRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@Transactional
public class FinancialService {

    private static final Locale VI_LOCALE = Locale.forLanguageTag("vi-VN");

    private final InvoiceRepository invoiceRepository;
    private final ExpenseRepository expenseRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;

    public FinancialService(InvoiceRepository invoiceRepository,
                            ExpenseRepository expenseRepository,
                            BookingRepository bookingRepository,
                            UserRepository userRepository) {
        this.invoiceRepository = invoiceRepository;
        this.expenseRepository = expenseRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
    }

    public static String formatVnd(BigDecimal amount) {
        BigDecimal safe = amount != null ? amount : BigDecimal.ZERO;
        NumberFormat nf = NumberFormat.getNumberInstance(VI_LOCALE);
        nf.setMaximumFractionDigits(0);
        return nf.format(safe) + " ₫";
    }

    @Cacheable(value = CacheConfig.CACHE_FINANCIAL_OVERVIEW)
    @Transactional(readOnly = true)
    public FinancialDTO.OverviewResponse getFinancialOverview() {
        BigDecimal totalRevenue = invoiceRepository.sumTotalCompletedRevenue();
        BigDecimal totalExpenses = expenseRepository.sumTotalExpenses();
        BigDecimal netProfit = totalRevenue.subtract(totalExpenses);
        BigDecimal pendingPayments = invoiceRepository.sumTotalPendingPayments();

        // Real 12-month aggregation from PostgreSQL (zero synthetic curves)
        YearMonth currentMonth = YearMonth.now();
        YearMonth startMonth = currentMonth.minusMonths(11);
        LocalDate startDate = startMonth.atDay(1);
        LocalDate endDate = currentMonth.atEndOfMonth();

        Map<YearMonth, BigDecimal> revenueByMonth = new LinkedHashMap<>();
        Map<YearMonth, BigDecimal> expensesByMonth = new LinkedHashMap<>();
        for (int i = 0; i < 12; i++) {
            YearMonth ym = startMonth.plusMonths(i);
            revenueByMonth.put(ym, BigDecimal.ZERO);
            expensesByMonth.put(ym, BigDecimal.ZERO);
        }

        List<Invoice> completedInvoices = invoiceRepository.findCompletedBetween(startDate, endDate);
        for (Invoice inv : completedInvoices) {
            LocalDate effectiveDate = inv.getPaidDate() != null ? inv.getPaidDate() : inv.getDueDate();
            if (effectiveDate != null && inv.getAmount() != null) {
                YearMonth ym = YearMonth.from(effectiveDate);
                if (revenueByMonth.containsKey(ym)) {
                    revenueByMonth.put(ym, revenueByMonth.get(ym).add(inv.getAmount()));
                }
            }
        }

        List<Expense> periodExpenses = expenseRepository.findBetween(startDate, endDate);
        for (Expense exp : periodExpenses) {
            if (exp.getExpenseDate() != null && exp.getAmount() != null) {
                YearMonth ym = YearMonth.from(exp.getExpenseDate());
                if (expensesByMonth.containsKey(ym)) {
                    expensesByMonth.put(ym, expensesByMonth.get(ym).add(exp.getAmount()));
                }
            }
        }

        DateTimeFormatter monthFmt = DateTimeFormatter.ofPattern("MM/yyyy");
        List<FinancialDTO.MonthlyChartPoint> chart = new ArrayList<>();
        for (Map.Entry<YearMonth, BigDecimal> entry : revenueByMonth.entrySet()) {
            YearMonth ym = entry.getKey();
            double rev = entry.getValue().doubleValue();
            double exp = expensesByMonth.getOrDefault(ym, BigDecimal.ZERO).doubleValue();
            chart.add(new FinancialDTO.MonthlyChartPoint(ym.format(monthFmt), rev, exp));
        }

        // Real Category breakdown (no fabricated fallback numbers)
        List<FinancialDTO.CategoryBreakdown> breakdowns = new ArrayList<>();
        List<Object[]> rawCategories = expenseRepository.sumExpensesGroupedByCategory();
        double totalExpVal = totalExpenses.doubleValue();

        if (totalExpVal > 0) {
            for (Object[] row : rawCategories) {
                ExpenseCategory cat = (ExpenseCategory) row[0];
                BigDecimal amt = (BigDecimal) row[1];
                double pct = Math.round((amt.doubleValue() / totalExpVal * 100.0) * 10.0) / 10.0;
                breakdowns.add(new FinancialDTO.CategoryBreakdown(cat.name(), amt.doubleValue(), pct));
            }
        }

        return FinancialDTO.OverviewResponse.builder()
                .totalRevenue(formatVnd(totalRevenue))
                .totalRevenueValue(totalRevenue.doubleValue())
                .totalExpenses(formatVnd(totalExpenses))
                .totalExpensesValue(totalExpenses.doubleValue())
                .netProfit(formatVnd(netProfit))
                .netProfitValue(netProfit.doubleValue())
                .pendingPayments(formatVnd(pendingPayments))
                .pendingPaymentsValue(pendingPayments.doubleValue())
                .monthlyRevenueChart(chart)
                .expensesByCategory(breakdowns)
                .build();
    }

    @Transactional(readOnly = true)
    public Page<FinancialDTO.InvoiceResponse> getInvoices(String statusStr, Pageable pageable) {
        InvoiceStatus status = null;
        if (statusStr != null && !statusStr.equalsIgnoreCase("ALL") && !statusStr.isBlank()) {
            try {
                status = InvoiceStatus.valueOf(statusStr.toUpperCase());
            } catch (Exception ignored) {}
        }
        return invoiceRepository.findByStatusWithPagination(status, pageable)
                .map(this::toInvoiceResponse);
    }

    @CacheEvict(value = CacheConfig.CACHE_FINANCIAL_OVERVIEW, allEntries = true)
    public FinancialDTO.InvoiceResponse createInvoice(FinancialDTO.CreateInvoiceRequest request) {
        Booking booking = null;
        if (request.getBookingId() != null) {
            booking = bookingRepository.findById(request.getBookingId()).orElse(null);
        }

        User client = null;
        if (request.getClientId() != null) {
            client = userRepository.findById(request.getClientId()).orElse(null);
        } else if (booking != null) {
            client = booking.getClient();
        }

        PaymentMethod method = PaymentMethod.VNPAY;
        if (request.getPaymentMethod() != null) {
            try {
                method = PaymentMethod.valueOf(request.getPaymentMethod().toUpperCase());
            } catch (Exception ignored) {}
        }

        InvoiceStatus status = InvoiceStatus.PENDING;
        if (request.getStatus() != null) {
            try {
                status = InvoiceStatus.valueOf(request.getStatus().toUpperCase());
            } catch (Exception ignored) {}
        }

        String invoiceNumber = "INV-" + LocalDate.now().getYear() + "-" + String.format("%04d", invoiceRepository.count() + 1);

        Invoice invoice = Invoice.builder()
                .invoiceNumber(invoiceNumber)
                .booking(booking)
                .client(client)
                .amount(request.getAmount())
                .dueDate(request.getDueDate() != null ? request.getDueDate() : LocalDate.now().plusDays(7))
                .status(status)
                .paymentMethod(method)
                .build();

        Invoice saved = invoiceRepository.save(invoice);
        return toInvoiceResponse(saved);
    }

    @CacheEvict(value = CacheConfig.CACHE_FINANCIAL_OVERVIEW, allEntries = true)
    public FinancialDTO.InvoiceResponse markInvoicePaid(Long id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found with ID: " + id));

        invoice.setStatus(InvoiceStatus.COMPLETED);
        invoice.setPaidDate(LocalDate.now());
        return toInvoiceResponse(invoiceRepository.save(invoice));
    }

    @CacheEvict(value = CacheConfig.CACHE_FINANCIAL_OVERVIEW, allEntries = true)
    public FinancialDTO.InvoiceResponse updateInvoice(Long id, FinancialDTO.CreateInvoiceRequest request) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invoice not found with ID: " + id));
        if (request.getAmount() != null) invoice.setAmount(request.getAmount());
        if (request.getDueDate() != null) invoice.setDueDate(request.getDueDate());
        if (request.getPaymentMethod() != null) {
            try { invoice.setPaymentMethod(PaymentMethod.valueOf(request.getPaymentMethod().toUpperCase())); } catch (Exception ignored) {}
        }
        if (request.getStatus() != null) {
            try { invoice.setStatus(InvoiceStatus.valueOf(request.getStatus().toUpperCase())); } catch (Exception ignored) {}
        }
        return toInvoiceResponse(invoiceRepository.save(invoice));
    }

    @CacheEvict(value = CacheConfig.CACHE_FINANCIAL_OVERVIEW, allEntries = true)
    public void deleteInvoice(Long id) {
        if (!invoiceRepository.existsById(id)) {
            throw new IllegalArgumentException("Invoice not found with ID: " + id);
        }
        invoiceRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public Page<FinancialDTO.ExpenseResponse> getExpenses(String categoryStr, Pageable pageable) {
        ExpenseCategory category = null;
        if (categoryStr != null && !categoryStr.equalsIgnoreCase("ALL") && !categoryStr.isBlank()) {
            try {
                category = ExpenseCategory.valueOf(categoryStr.toUpperCase());
            } catch (Exception ignored) {}
        }
        return expenseRepository.findByCategoryWithPagination(category, pageable)
                .map(this::toExpenseResponse);
    }

    @CacheEvict(value = CacheConfig.CACHE_FINANCIAL_OVERVIEW, allEntries = true)
    public FinancialDTO.ExpenseResponse createExpense(FinancialDTO.CreateExpenseRequest request) {
        ExpenseCategory category = ExpenseCategory.OTHER;
        if (request.getCategory() != null) {
            try {
                category = ExpenseCategory.valueOf(request.getCategory().toUpperCase());
            } catch (Exception ignored) {}
        }

        Expense expense = Expense.builder()
                .title(request.getTitle())
                .category(category)
                .amount(request.getAmount())
                .expenseDate(request.getExpenseDate() != null ? request.getExpenseDate() : LocalDate.now())
                .recipientName(request.getRecipientName())
                .paymentMethod(request.getPaymentMethod())
                .description(request.getDescription())
                .build();

        Expense saved = expenseRepository.save(expense);
        return toExpenseResponse(saved);
    }

    @CacheEvict(value = CacheConfig.CACHE_FINANCIAL_OVERVIEW, allEntries = true)
    public FinancialDTO.ExpenseResponse updateExpense(Long id, FinancialDTO.CreateExpenseRequest request) {
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Expense not found with ID: " + id));
        if (request.getTitle() != null) expense.setTitle(request.getTitle());
        if (request.getCategory() != null) {
            try { expense.setCategory(ExpenseCategory.valueOf(request.getCategory().toUpperCase())); } catch (Exception ignored) {}
        }
        if (request.getAmount() != null) expense.setAmount(request.getAmount());
        if (request.getExpenseDate() != null) expense.setExpenseDate(request.getExpenseDate());
        if (request.getRecipientName() != null) expense.setRecipientName(request.getRecipientName());
        if (request.getPaymentMethod() != null) expense.setPaymentMethod(request.getPaymentMethod());
        if (request.getDescription() != null) expense.setDescription(request.getDescription());
        return toExpenseResponse(expenseRepository.save(expense));
    }

    @CacheEvict(value = CacheConfig.CACHE_FINANCIAL_OVERVIEW, allEntries = true)
    public void deleteExpense(Long id) {
        if (!expenseRepository.existsById(id)) {
            throw new IllegalArgumentException("Expense not found with ID: " + id);
        }
        expenseRepository.deleteById(id);
    }

    public FinancialDTO.InvoiceResponse toInvoiceResponse(Invoice inv) {
        if (inv == null) return null;

        String clientName = inv.getClient() != null ? inv.getClient().getFullName() : "Khách hàng";
        String clientEmail = inv.getClient() != null ? inv.getClient().getEmail() : "customer@vinfast.vn";
        String bookingCode = inv.getBooking() != null ? inv.getBooking().getBookingCode() : "N/A";
        String invDate = inv.getCreatedAt() != null
                ? inv.getCreatedAt().toLocalDate().format(DateTimeFormatter.ISO_DATE)
                : LocalDate.now().format(DateTimeFormatter.ISO_DATE);

        return FinancialDTO.InvoiceResponse.builder()
                .id(inv.getInvoiceNumber())
                .numericId(inv.getId())
                .bookingCode(bookingCode)
                .clientName(clientName)
                .clientEmail(clientEmail)
                .amount(formatVnd(inv.getAmount()))
                .amountValue(inv.getAmount() != null ? inv.getAmount().doubleValue() : 0.0)
                .dueDate(inv.getDueDate())
                .paidDate(inv.getPaidDate())
                .status(inv.getStatus() != null ? capitalize(inv.getStatus().name()) : "Pending")
                .paymentMethod(inv.getPaymentMethod() != null ? inv.getPaymentMethod().name() : "VNPAY")
                .invoiceDate(invDate)
                .build();
    }

    public FinancialDTO.ExpenseResponse toExpenseResponse(Expense exp) {
        if (exp == null) return null;

        return FinancialDTO.ExpenseResponse.builder()
                .id(exp.getId())
                .title(exp.getTitle())
                .category(exp.getCategory() != null ? exp.getCategory().name() : "OTHER")
                .amount(formatVnd(exp.getAmount()))
                .amountValue(exp.getAmount() != null ? exp.getAmount().doubleValue() : 0.0)
                .expenseDate(exp.getExpenseDate())
                .recipientName(exp.getRecipientName())
                .paymentMethod(exp.getPaymentMethod())
                .description(exp.getDescription())
                .build();
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) return "";
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }
}
