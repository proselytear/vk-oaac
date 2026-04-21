package io.github.proselyte.oaac.business;

import java.time.Duration;
import java.time.OffsetDateTime;

import io.github.proselyte.oaac.config.DemoProperties;
import io.github.proselyte.oaac.data.AdminStatusSnapshot;
import io.github.proselyte.oaac.data.DashboardRepository;
import io.github.proselyte.oaac.observability.MetricsContract;
import io.github.proselyte.oaac.observability.ObservedOperationSupport;
import io.github.proselyte.oaac.transport.dto.AdminStatusResponse;
import org.springframework.stereotype.Service;

@Service
public class AdminStatusService {

    private final DashboardRepository dashboardRepository;
    private final ObservedOperationSupport observedOperationSupport;
    private final DemoProperties demoProperties;

    public AdminStatusService(
        DashboardRepository dashboardRepository,
        ObservedOperationSupport observedOperationSupport,
        DemoProperties demoProperties
    ) {
        this.dashboardRepository = dashboardRepository;
        this.observedOperationSupport = observedOperationSupport;
        this.demoProperties = demoProperties;
    }

    public AdminStatusResponse fetchStatus() {
        return observedOperationSupport.recordEndpoint(
            MetricsContract.Endpoints.ADMIN_STATUS,
            MetricsContract.TagValues.NOT_APPLICABLE,
            MetricsContract.TagValues.NOT_APPLICABLE,
            MetricsContract.Observations.ENDPOINT_ADMIN_STATUS,
            this::loadStatus
        );
    }

    private AdminStatusResponse loadStatus() {
        AdminStatusSnapshot snapshot = dashboardRepository.fetchAdminStatus();
        Duration readinessCacheTtl = demoProperties.getReadinessCacheTtl();

        return new AdminStatusResponse(
            "oaac-app",
            "UP",
            snapshot.dashboardCount(),
            snapshot.databaseTime(),
            demoProperties.getDefaultTransactionStrategy().value(),
            readinessCacheTtl.toMillis(),
            OffsetDateTime.now()
        );
    }
}

