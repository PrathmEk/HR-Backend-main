package com.hrbackend.auth.service;

import com.hrbackend.auth.dto.EmailLogResponse;
import com.hrbackend.auth.dto.EmailRequest;
import com.hrbackend.auth.dto.PagedResponse;
import com.hrbackend.auth.entity.EmailLog;
import com.hrbackend.auth.entity.EmailStatus;
import com.hrbackend.auth.repository.EmailLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import java.time.LocalDateTime;

/**
 * Notification service for sending and logging emails.
 * All sends are async to avoid blocking the caller.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final JavaMailSender mailSender;
    private final EmailLogRepository emailLogRepository;
    private final String baseUrl;

    public NotificationService(JavaMailSender mailSender,
                                EmailLogRepository emailLogRepository,
                                @Value("${app.password-reset.base-url}") String baseUrl) {
        this.mailSender = mailSender;
        this.emailLogRepository = emailLogRepository;
        this.baseUrl = baseUrl;
    }

    /**
     * Send a custom email (async) and log it.
     */
    @Async
    public void sendEmail(EmailRequest request) {
        EmailLog emailLog = EmailLog.builder()
                .recipientEmail(request.getTo())
                .subject(request.getSubject())
                .body(request.getBody())
                .emailType(request.getEmailType() != null ? request.getEmailType() : "CUSTOM")
                .emailStatus(EmailStatus.PENDING)
                .build();
        emailLog = emailLogRepository.save(emailLog);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(request.getTo());
            helper.setSubject(request.getSubject());
            helper.setText(request.getBody(), true); // HTML enabled

            mailSender.send(message);

            emailLog.setEmailStatus(EmailStatus.SENT);
            emailLog.setSentAt(LocalDateTime.now());
            log.info("Email sent to: {} [{}]", request.getTo(), request.getSubject());

        } catch (MessagingException | MailException e) {
            emailLog.setEmailStatus(EmailStatus.FAILED);
            emailLog.setErrorMessage(e.getMessage());
            log.error("Failed to send email to {}: {}", request.getTo(), e.getMessage());
        }

        emailLogRepository.save(emailLog);
    }

    /**
     * Send registration welcome email.
     */
    @Async
    public void sendRegistrationEmail(String toEmail, String userName) {
        String subject = "Welcome to HR Backend - Registration Successful";
        String body = buildRegistrationHtml(userName);

        EmailLog emailLog = saveLog(toEmail, subject, body, "REGISTRATION");
        doSend(emailLog, toEmail, subject, body);
    }

    /**
     * Send leave approval notification.
     */
    @Async
    public void sendLeaveApprovalEmail(String toEmail, String employeeName,
                                        String leaveType, String startDate,
                                        String endDate, String remarks) {
        String subject = "Leave " + leaveType + " - Approved";
        String body = buildLeaveApprovalHtml(employeeName, leaveType, startDate, endDate, remarks);

        EmailLog emailLog = saveLog(toEmail, subject, body, "LEAVE_APPROVAL");
        doSend(emailLog, toEmail, subject, body);
    }

    /**
     * Send leave rejection notification.
     */
    @Async
    public void sendLeaveRejectionEmail(String toEmail, String employeeName,
                                         String leaveType, String startDate,
                                         String endDate, String remarks) {
        String subject = "Leave " + leaveType + " - Rejected";
        String body = buildLeaveRejectionHtml(employeeName, leaveType, startDate, endDate, remarks);

        EmailLog emailLog = saveLog(toEmail, subject, body, "LEAVE_REJECTION");
        doSend(emailLog, toEmail, subject, body);
    }

    /**
     * Send payroll notification.
     */
    @Async
    public void sendPayrollEmail(String toEmail, String employeeName,
                                  String month, Double netSalary) {
        String subject = "Payslip Generated - " + month;
        String body = buildPayrollHtml(employeeName, month, netSalary);

        EmailLog emailLog = saveLog(toEmail, subject, body, "PAYROLL");
        doSend(emailLog, toEmail, subject, body);
    }

    /**
     * Get all email logs (paginated).
     */
    @Transactional(readOnly = true)
    public PagedResponse<EmailLogResponse> getAllLogs(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<EmailLog> logPage = emailLogRepository.findAllByOrderByCreatedAtDesc(pageable);

        return PagedResponse.<EmailLogResponse>builder()
                .content(logPage.getContent().stream().map(this::mapToResponse).toList())
                .page(logPage.getNumber())
                .size(logPage.getSize())
                .totalElements(logPage.getTotalElements())
                .totalPages(logPage.getTotalPages())
                .first(logPage.isFirst())
                .last(logPage.isLast())
                .build();
    }

    /**
     * Get logs filtered by recipient.
     */
    @Transactional(readOnly = true)
    public PagedResponse<EmailLogResponse> getLogsByRecipient(String email, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<EmailLog> logPage = emailLogRepository.findByRecipientEmailOrderByCreatedAtDesc(email, pageable);

        return PagedResponse.<EmailLogResponse>builder()
                .content(logPage.getContent().stream().map(this::mapToResponse).toList())
                .page(logPage.getNumber())
                .size(logPage.getSize())
                .totalElements(logPage.getTotalElements())
                .totalPages(logPage.getTotalPages())
                .first(logPage.isFirst())
                .last(logPage.isLast())
                .build();
    }

    // ==================== Private Helpers ====================

    private EmailLog saveLog(String to, String subject, String body, String type) {
        EmailLog emailLog = EmailLog.builder()
                .recipientEmail(to)
                .subject(subject)
                .body(body)
                .emailType(type)
                .emailStatus(EmailStatus.PENDING)
                .build();
        return emailLogRepository.save(emailLog);
    }

    private void doSend(EmailLog emailLog, String to, String subject, String body) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, true);

            mailSender.send(message);

            emailLog.setEmailStatus(EmailStatus.SENT);
            emailLog.setSentAt(LocalDateTime.now());
            log.info("Email sent: [{}] to {}", subject, to);

        } catch (MessagingException | MailException e) {
            emailLog.setEmailStatus(EmailStatus.FAILED);
            emailLog.setErrorMessage(e.getMessage() != null ? e.getMessage().substring(0, Math.min(e.getMessage().length(), 500)) : "Unknown error");
            log.error("Email failed: [{}] to {} — {}", subject, to, e.getMessage());
        }

        emailLogRepository.save(emailLog);
    }

    private EmailLogResponse mapToResponse(EmailLog log) {
        return EmailLogResponse.builder()
                .id(log.getId())
                .recipientEmail(log.getRecipientEmail())
                .subject(log.getSubject())
                .emailType(log.getEmailType())
                .status(log.getEmailStatus().name())
                .errorMessage(log.getErrorMessage())
                .sentAt(log.getSentAt())
                .createdAt(log.getCreatedAt())
                .build();
    }

    // ==================== HTML Templates ====================

    private String buildRegistrationHtml(String userName) {
        return """
                <div style="font-family:'Segoe UI',sans-serif;max-width:600px;margin:0 auto;background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <div style="background:linear-gradient(135deg,#667eea,#764ba2);padding:40px 30px;text-align:center;">
                        <h1 style="color:#fff;margin:0;font-size:28px;">🎉 Welcome!</h1>
                        <p style="color:rgba(255,255,255,0.9);margin:10px 0 0;">HR Backend System</p>
                    </div>
                    <div style="padding:40px 30px;">
                        <p style="color:#333;font-size:16px;">Hello <strong>%s</strong>,</p>
                        <p style="color:#555;font-size:15px;line-height:1.6;">
                            Your account has been successfully created. You can now log in
                            and access all HR services.
                        </p>
                        <div style="background:#f0f7ff;border-left:4px solid #667eea;padding:15px;border-radius:4px;margin:20px 0;">
                            <p style="margin:0;color:#333;font-size:14px;">
                                <strong>Next Steps:</strong><br>
                                ✅ Complete your employee profile<br>
                                ✅ Set up attendance tracking<br>
                                ✅ Review your leave balance
                            </p>
                        </div>
                    </div>
                    <div style="background:#f8f9fa;padding:20px;text-align:center;border-top:1px solid #eee;">
                        <p style="color:#aaa;font-size:12px;margin:0;">© 2026 HR Backend. All rights reserved.</p>
                    </div>
                </div>
                """.formatted(userName);
    }

    private String buildLeaveApprovalHtml(String name, String type, String start, String end, String remarks) {
        return """
                <div style="font-family:'Segoe UI',sans-serif;max-width:600px;margin:0 auto;background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <div style="background:linear-gradient(135deg,#11998e,#38ef7d);padding:40px 30px;text-align:center;">
                        <h1 style="color:#fff;margin:0;font-size:28px;">✅ Leave Approved</h1>
                    </div>
                    <div style="padding:40px 30px;">
                        <p style="color:#333;font-size:16px;">Hello <strong>%s</strong>,</p>
                        <p style="color:#555;font-size:15px;">Your <strong>%s</strong> leave has been <span style="color:#11998e;font-weight:bold;">APPROVED</span>.</p>
                        <table style="width:100%%;border-collapse:collapse;margin:20px 0;">
                            <tr><td style="padding:8px;color:#888;">From:</td><td style="padding:8px;font-weight:bold;">%s</td></tr>
                            <tr><td style="padding:8px;color:#888;">To:</td><td style="padding:8px;font-weight:bold;">%s</td></tr>
                            <tr><td style="padding:8px;color:#888;">Remarks:</td><td style="padding:8px;">%s</td></tr>
                        </table>
                    </div>
                </div>
                """.formatted(name, type, start, end, remarks != null ? remarks : "—");
    }

    private String buildLeaveRejectionHtml(String name, String type, String start, String end, String remarks) {
        return """
                <div style="font-family:'Segoe UI',sans-serif;max-width:600px;margin:0 auto;background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <div style="background:linear-gradient(135deg,#eb3349,#f45c43);padding:40px 30px;text-align:center;">
                        <h1 style="color:#fff;margin:0;font-size:28px;">❌ Leave Rejected</h1>
                    </div>
                    <div style="padding:40px 30px;">
                        <p style="color:#333;font-size:16px;">Hello <strong>%s</strong>,</p>
                        <p style="color:#555;font-size:15px;">Your <strong>%s</strong> leave has been <span style="color:#eb3349;font-weight:bold;">REJECTED</span>.</p>
                        <table style="width:100%%;border-collapse:collapse;margin:20px 0;">
                            <tr><td style="padding:8px;color:#888;">From:</td><td style="padding:8px;font-weight:bold;">%s</td></tr>
                            <tr><td style="padding:8px;color:#888;">To:</td><td style="padding:8px;font-weight:bold;">%s</td></tr>
                            <tr><td style="padding:8px;color:#888;">Remarks:</td><td style="padding:8px;">%s</td></tr>
                        </table>
                    </div>
                </div>
                """.formatted(name, type, start, end, remarks != null ? remarks : "—");
    }

    private String buildPayrollHtml(String name, String month, Double netSalary) {
        return """
                <div style="font-family:'Segoe UI',sans-serif;max-width:600px;margin:0 auto;background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,0.08);">
                    <div style="background:linear-gradient(135deg,#667eea,#764ba2);padding:40px 30px;text-align:center;">
                        <h1 style="color:#fff;margin:0;font-size:28px;">💰 Payslip Generated</h1>
                    </div>
                    <div style="padding:40px 30px;">
                        <p style="color:#333;font-size:16px;">Hello <strong>%s</strong>,</p>
                        <p style="color:#555;font-size:15px;">Your payslip for <strong>%s</strong> has been generated.</p>
                        <div style="background:#f0f7ff;border-radius:8px;padding:20px;text-align:center;margin:20px 0;">
                            <p style="color:#888;font-size:12px;margin:0 0 8px;">Net Salary</p>
                            <p style="color:#333;font-size:32px;font-weight:700;margin:0;">₹%.2f</p>
                        </div>
                        <p style="color:#999;font-size:13px;">Log in to view the full payslip breakdown.</p>
                    </div>
                </div>
                """.formatted(name, month, netSalary);
    }
}
