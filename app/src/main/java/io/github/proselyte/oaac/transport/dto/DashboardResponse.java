package io.github.proselyte.oaac.transport.dto;

import java.time.OffsetDateTime;

public record DashboardResponse(
    String dashboardId,
    String title,
    String owner,
    String riskLevel,
    String serviceTier,
    String partnerState,
    String advisor,
    String recommendation,
    int partnerRiskScore,
    long partnerProcessingMs,
    String transactionStrategy,
    String partnerMode,
    OffsetDateTime sourceUpdatedAt,
    OffsetDateTime generatedAt
) {
}

