package io.github.proselyte.oaac.observability;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

import io.github.proselyte.oaac.data.DashboardRepository;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;

public class CachedDatabaseReadinessHealthIndicator implements HealthIndicator {

    private final DashboardRepository dashboardRepository;
    private final ObservedOperationSupport observedOperationSupport;
    private final Duration cacheTtl;
    private final AtomicReference<CachedHealth> cache = new AtomicReference<>();

    public CachedDatabaseReadinessHealthIndicator(
        DashboardRepository dashboardRepository,
        ObservedOperationSupport observedOperationSupport,
        Duration cacheTtl
    ) {
        this.dashboardRepository = dashboardRepository;
        this.observedOperationSupport = observedOperationSupport;
        this.cacheTtl = cacheTtl;
    }

    @Override
    public Health health() {
        CachedHealth cachedHealth = cache.get();
        Instant now = Instant.now();

        if (cachedHealth != null && now.isBefore(cachedHealth.expiresAt())) {
            return rebuild(cachedHealth.health(), true);
        }

        Health freshHealth = observedOperationSupport.recordReadinessProbe(() -> {
            boolean healthy = dashboardRepository.ping();
            if (healthy) {
                return Health.up().build();
            }

            return Health.down()
                .withDetail("reason", "select 1 returned unexpected value")
                .build();
        });

        cache.set(new CachedHealth(freshHealth, now.plus(cacheTtl)));
        return rebuild(freshHealth, false);
    }

    private Health rebuild(Health health, boolean cached) {
        Health.Builder builder = Health.status(health.getStatus());
        health.getDetails().forEach(builder::withDetail);
        builder.withDetail("cached", cached);
        builder.withDetail("cacheTtlSeconds", cacheTtl.toSeconds());
        return builder.build();
    }

    private record CachedHealth(Health health, Instant expiresAt) {
    }
}

