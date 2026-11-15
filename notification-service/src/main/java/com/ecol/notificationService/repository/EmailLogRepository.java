package com.ecol.notificationService.repository;

import com.ecol.notificationService.entity.EmailLog;
import com.ecol.notificationService.enums.EmailStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmailLogRepository extends JpaRepository<EmailLog, UUID> {

    Optional<EmailLog> findBySourceKey(String sourceKey);

    Page<EmailLog> findByUserId(String userId, Pageable pageable);

    Page<EmailLog> findByStatus(EmailStatus status, Pageable pageable);

    Page<EmailLog> findByUserIdAndStatus(String userId, EmailStatus status, Pageable pageable);

    long countByStatus(EmailStatus status);

}
