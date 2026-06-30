package com.hrbackend.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

/**
 * Service for sending emails (password reset, notifications, etc.)
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final String baseUrl;

    public EmailService(JavaMailSender mailSender,
                        @Value("${app.password-reset.base-url}") String baseUrl) {
        this.mailSender = mailSender;
        this.baseUrl = baseUrl;
    }

    /**
     * Send password reset email with a reset link.
     */
    @Async
    public void sendPasswordResetEmail(String toEmail, String userName, String resetToken) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(toEmail);
            helper.setSubject("HR Backend - Password Reset Request");
            helper.setText(buildResetEmailHtml(userName, resetToken), true);

            mailSender.send(message);
            log.info("Password reset email sent to: {}", toEmail);

        } catch (MessagingException | MailException e) {
            log.error("Failed to send password reset email to {}: {}", toEmail, e.getMessage());
            // Don't throw - we don't want to expose whether email exists
            // The user will see a generic success message regardless
        }
    }

    /**
     * Build a professional HTML email template for password reset.
     */
    private String buildResetEmailHtml(String userName, String resetToken) {
        String resetLink = baseUrl + "/auth/reset-password?token=" + resetToken;

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                </head>
                <body style="margin:0; padding:0; font-family:'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color:#f4f7fa;">
                    <div style="max-width:600px; margin:40px auto; background:#ffffff; border-radius:12px; overflow:hidden; box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                       \s
                        <!-- Header -->
                        <div style="background:linear-gradient(135deg, #667eea 0%%, #764ba2 100%%); padding:40px 30px; text-align:center;">
                            <h1 style="color:#ffffff; margin:0; font-size:28px; font-weight:600;">🔐 Password Reset</h1>
                            <p style="color:rgba(255,255,255,0.9); margin:10px 0 0; font-size:14px;">HR Authentication Service</p>
                        </div>
                       \s
                        <!-- Body -->
                        <div style="padding:40px 30px;">
                            <p style="color:#333; font-size:16px; line-height:1.6;">Hello <strong>%s</strong>,</p>
                            <p style="color:#555; font-size:15px; line-height:1.6;">
                                We received a request to reset your password. Use the token below to reset it.
                                This token will expire in <strong>30 minutes</strong>.
                            </p>
                           \s
                            <!-- Token Box -->
                            <div style="background:#f8f9fa; border:2px dashed #667eea; border-radius:8px; padding:20px; text-align:center; margin:25px 0;">
                                <p style="color:#888; font-size:12px; margin:0 0 8px; text-transform:uppercase; letter-spacing:1px;">Your Reset Token</p>
                                <p style="color:#333; font-size:18px; font-weight:700; margin:0; word-break:break-all; font-family:monospace;">%s</p>
                            </div>
                           \s
                            <!-- CTA Button -->
                            <div style="text-align:center; margin:30px 0;">
                                <a href="%s" style="display:inline-block; background:linear-gradient(135deg, #667eea, #764ba2); color:#ffffff; text-decoration:none; padding:14px 40px; border-radius:8px; font-size:16px; font-weight:600;">
                                    Reset Password
                                </a>
                            </div>
                           \s
                            <p style="color:#999; font-size:13px; line-height:1.6;">
                                If you didn't request this password reset, you can safely ignore this email.
                                Your password will remain unchanged.
                            </p>
                        </div>
                       \s
                        <!-- Footer -->
                        <div style="background:#f8f9fa; padding:20px 30px; text-align:center; border-top:1px solid #eee;">
                            <p style="color:#aaa; font-size:12px; margin:0;">© 2026 HR Backend Authentication Service. All rights reserved.</p>
                        </div>
                    </div>
                </body>
                </html>
                """.formatted(userName, resetToken, resetLink);
    }
}
