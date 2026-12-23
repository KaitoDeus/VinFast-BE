package com.vinfast.common.service;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/**
 * Transactional email service supporting Mailpit (local dev) and standard SMTP providers.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${app.mail.from:no-reply@vinfast.vn}")
    private String fromAddress;

    @Value("${spring.mail.host:}")
    private String mailHost;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public boolean sendPasswordResetOtpEmail(String toEmail, String otpCode, int validMinutes) {
        if (mailHost == null || mailHost.isBlank()) {
            log.warn("SMTP host not configured; skipping email dispatch for OTP reset to {}", toEmail);
            return false;
        }

        String subject = "VinFast - Mã xác thực OTP đặt lại mật khẩu";
        String html = """
                <!DOCTYPE html>
                <html lang="vi">
                <body style="font-family: Arial, sans-serif; background-color: #f4f6f9; padding: 24px; color: #111827;">
                  <div style="max-width: 520px; margin: 0 auto; background: #ffffff; border-radius: 16px; padding: 32px; border: 1px solid #e5e7eb;">
                    <h1 style="margin: 0 0 12px; font-size: 22px; color: #1464f4; letter-spacing: 0.08em;">VINFAST</h1>
                    <h2 style="margin: 0 0 16px; font-size: 18px; color: #111827;">Xác thực đặt lại mật khẩu</h2>
                    <p style="margin: 0 0 16px; font-size: 14px; line-height: 1.6; color: #374151;">
                      Bạn vừa yêu cầu đặt lại mật khẩu cho tài khoản VinFast. Vui lòng sử dụng mã OTP dưới đây trong vòng <strong>%d phút</strong>:
                    </p>
                    <div style="text-align: center; margin: 24px 0; padding: 16px; background: #eff6ff; border-radius: 12px; border: 1px dashed #1464f4;">
                      <span style="font-size: 30px; font-weight: 800; letter-spacing: 0.25em; color: #1d4ed8;">%s</span>
                    </div>
                    <p style="margin: 0; font-size: 12px; color: #6b7280; line-height: 1.5;">
                      Nếu bạn không thực hiện yêu cầu này, vui lòng bỏ qua email. Không chia sẻ mã OTP với bất kỳ ai.
                    </p>
                  </div>
                </body>
                </html>
                """.formatted(validMinutes, otpCode);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("Dispatched password reset OTP email to {}", toEmail);
            return true;
        } catch (Exception ex) {
            log.warn("Failed to dispatch password reset OTP email to {}: {}", toEmail, ex.getMessage());
            return false;
        }
    }
}
