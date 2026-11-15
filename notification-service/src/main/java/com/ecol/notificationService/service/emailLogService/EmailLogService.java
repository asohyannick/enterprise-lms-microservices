package com.ecol.notificationService.service.emailLogService;
import com.ecol.notificationService.dto.emailLogResponse.EmailLogResponse;
import com.ecol.notificationService.dto.emailStatsResponse.EmailStatsResponse;
import com.ecol.notificationService.entity.EmailLog;
import com.ecol.notificationService.enums.EmailStatus;
import com.ecol.notificationService.repository.EmailLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/** Read-only queries over the email delivery log. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmailLogService {

    private static final int MAX_PAGE_SIZE = 100;

    private final EmailLogRepository emailLogRepository;

    public Page<EmailLogResponse> list(
            EmailStatus status,
            String userId,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by("createdAt").descending());

        boolean hasUser = userId != null && !userId.isBlank();
        Page<EmailLog> result;
        if (hasUser && status != null)  result = emailLogRepository.findByUserIdAndStatus(userId.trim(), status, pageable);
        else if (hasUser)               result = emailLogRepository.findByUserId(userId.trim(), pageable);
        else if (status != null)        result = emailLogRepository.findByStatus(status, pageable);
        else                            result = emailLogRepository.findAll(pageable);

        return result.map(EmailLogResponse::from);
    }

    public EmailLogResponse get(UUID id) {
        return emailLogRepository.findById(id)
                .map(EmailLogResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Email log not found"));
    }

    public EmailStatsResponse stats() {
        long sent = emailLogRepository.countByStatus(EmailStatus.SENT);
        long failed = emailLogRepository.countByStatus(EmailStatus.FAILED);
        long pending = emailLogRepository.countByStatus(EmailStatus.PENDING);
        return new EmailStatsResponse(sent + failed + pending, sent, failed, pending);
    }
}