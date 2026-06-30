package com.hrbackend.auth.repository;

import com.hrbackend.auth.entity.EmailLog;
import com.hrbackend.auth.entity.EmailStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmailLogRepository extends JpaRepository<EmailLog, Long> {

    /**
     * Get all email logs (newest first).
     */
    Page<EmailLog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /**
     * Get logs by recipient.
     */
    Page<EmailLog> findByRecipientEmailOrderByCreatedAtDesc(String recipientEmail, Pageable pageable);

    /**
     * Get logs by status.
     */
    List<EmailLog> findByEmailStatus(EmailStatus status);

    /**
     * Get logs by type.
     */
    Page<EmailLog> findByEmailTypeOrderByCreatedAtDesc(String emailType, Pageable pageable);
}
