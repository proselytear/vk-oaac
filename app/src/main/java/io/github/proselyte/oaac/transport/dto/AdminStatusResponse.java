package io.github.proselyte.oaac.transport.dto;

import java.time.OffsetDateTime;

public record AdminStatusResponse(
    String service,
    String status,
    long dashboardCount,
    OffsetDateTime databaseTime,
    String defaultTransactionStrategy,
    long readinessCacheTtlMs,
    OffsetDateTime generatedAt
) {
}

