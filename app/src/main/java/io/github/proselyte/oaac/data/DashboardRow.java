package io.github.proselyte.oaac.data;

import java.time.OffsetDateTime;

public record DashboardRow(
    String id,
    String title,
    String ownerName,
    String riskLevel,
    String serviceTier,
    OffsetDateTime updatedAt
) {
}

