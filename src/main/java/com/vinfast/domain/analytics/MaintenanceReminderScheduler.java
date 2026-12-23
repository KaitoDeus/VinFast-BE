package com.vinfast.domain.analytics;

import com.vinfast.common.enums.InvoiceStatus;
import com.vinfast.domain.financial.Invoice;
import com.vinfast.domain.financial.InvoiceRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Daily reminder scheduler notifying clients about overdue PENDING invoices.
 */
@Service
@Slf4j
public class MaintenanceReminderScheduler {

    private final InvoiceRepository invoiceRepository;
    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final boolean enabled;

    public MaintenanceReminderScheduler(
            InvoiceRepository invoiceRepository,
            JavaMailSender mailSender,
            @Value("${app.mail.from:no-reply@vinfast.vn}") String fromAddress,
            @Value("${app.reminders.enabled:false}") boolean enabled) {
        this.invoiceRepository = invoiceRepository;
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.enabled = enabled;
    }

    @Scheduled(cron = "${app.reminders.cron:0 0 8 * * *}")
    @Transactional(readOnly = true)
    public int sendOverdueInvoiceReminders() {
        if (!enabled) return 0;

        LocalDate today = LocalDate.now();
        List<Invoice> allInvoices = invoiceRepository.findAll();
        int sent = 0;

        for (Invoice inv : allInvoices) {
            if (inv.getStatus() == InvoiceStatus.PENDING
                    && inv.getDueDate() != null
                    && inv.getDueDate().isBefore(today)
                    && inv.getClient() != null
                    && inv.getClient().getEmail() != null
                    && !inv.getClient().getEmail().isBlank()) {
                try {
                    SimpleMailMessage msg = new SimpleMailMessage();
                    msg.setFrom(fromAddress);
                    msg.setTo(inv.getClient().getEmail());
                    msg.setSubject("Nhắc thanh toán hóa đơn VinFast: " + inv.getInvoiceNumber());
                    msg.setText("Xin chào " + inv.getClient().getFullName()
                            + ",\n\nHóa đơn " + inv.getInvoiceNumber()
                            + " (đến hạn " + inv.getDueDate() + ") hiện đang chờ thanh toán."
                            + "\nVui lòng kiểm tra và hoàn tất trên hệ thống VinFast.\n\nTrân trọng,\nVinFast");
                    mailSender.send(msg);
                    sent++;
                } catch (Exception ex) {
                    log.warn("Could not send overdue reminder for {}: {}", inv.getInvoiceNumber(), ex.getMessage());
                }
            }
        }

        if (sent > 0) {
            log.info("Dispatched {} overdue invoice reminder email(s)", sent);
        }
        return sent;
    }
}
