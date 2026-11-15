package com.ecol.notificationService.dto.emailStatsResponse;

public record EmailStatsResponse(
        long total,
        long sent,
        long failed,
        long pending
) {}
