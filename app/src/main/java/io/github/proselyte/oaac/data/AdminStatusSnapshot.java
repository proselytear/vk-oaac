package io.github.proselyte.oaac.data;

import java.time.OffsetDateTime;

public record AdminStatusSnapshot(
    long dashboardCount,
    OffsetDateTime databaseTime
) {
}

