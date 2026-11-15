package com.ecol.notificationService.controller;

import com.ecol.notificationService.dto.emailLogResponse.EmailLogResponse;
import com.ecol.notificationService.dto.emailStatsResponse.EmailStatsResponse;
import com.ecol.notificationService.enums.EmailStatus;
import com.ecol.notificationService.service.emailLogService.EmailLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Read-only view of the email delivery log. There is deliberately no "send email" endpoint:
 * emails are only ever sent in response to events on Kafka.
 */
@RestController
@RequestMapping("/api/${api.version}/notifications")
@PreAuthorize(EmailLogController.ADMIN_ONLY)
@Tag(name = "Email notifications", description = "Read-only delivery log of emails sent by notification-service")
@RequiredArgsConstructor
@Secured("SUPER_ADMIN")
public class EmailLogController {

    /** The log contains recipients' email addresses, so it is restricted to these realm roles. */
    public static final String ADMIN_ONLY = "hasAnyRole('SUPER_ADMIN','SYSTEM_ADMIN','ICT_MANAGER')";

    private final EmailLogService emailLogService;

    @GetMapping
    @Operation(summary = "List email delivery logs",
            description = "Newest first. Optionally filter by status (PENDING, SENT, FAILED) and/or userId.")
    public PagedModel<EmailLogResponse> list(
            @RequestParam(required = false) EmailStatus status,
            @RequestParam(required = false) String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return new PagedModel<>(emailLogService.list(
                status,
                userId,
                page,
                size
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one email delivery log entry")
    public EmailLogResponse get(@PathVariable UUID id) {
        return emailLogService.get(id);
    }

    @GetMapping("/stats")
    @Operation(summary = "Counts of emails by delivery status")
    public EmailStatsResponse stats() {
        return emailLogService.stats();
    }
}
