package io.github.proselyte.oaac.business;

import java.time.OffsetDateTime;

import io.github.proselyte.oaac.config.DemoProperties;
import io.github.proselyte.oaac.data.DashboardRepository;
import io.github.proselyte.oaac.data.DashboardRow;
import io.github.proselyte.oaac.integration.PartnerClient;
import io.github.proselyte.oaac.integration.PartnerProfile;
import io.github.proselyte.oaac.observability.MetricsContract;
import io.github.proselyte.oaac.observability.ObservedOperationSupport;
import io.github.proselyte.oaac.transport.dto.DashboardResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class DashboardService {

    private final DashboardRepository dashboardRepository;
    private final PartnerClient partnerClient;
    private final ObservedOperationSupport observedOperationSupport;
    private final DemoProperties demoProperties;
    private final TransactionTemplate transactionTemplate;

    public DashboardService(
        DashboardRepository dashboardRepository,
        PartnerClient partnerClient,
        ObservedOperationSupport observedOperationSupport,
        DemoProperties demoProperties,
        PlatformTransactionManager transactionManager
    ) {
        this.dashboardRepository = dashboardRepository;
        this.partnerClient = partnerClient;
        this.observedOperationSupport = observedOperationSupport;
        this.demoProperties = demoProperties;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setReadOnly(true);
        this.transactionTemplate.setTimeout(10);
    }

    public DashboardResponse composeDashboard(
        String id,
        PartnerMode partnerMode,
        String transactionMode
    ) {
        TransactionStrategy strategy = TransactionStrategy.from(
            transactionMode,
            demoProperties.getDefaultTransactionStrategy()
        );

        return observedOperationSupport.recordEndpoint(
            MetricsContract.Endpoints.DASHBOARD,
            strategy.value(),
            partnerMode.value(),
            MetricsContract.Observations.ENDPOINT_DASHBOARD,
            () -> observedOperationSupport.recordDashboardComposition(
                strategy,
                () -> composeDashboard(id, partnerMode, strategy)
            )
        );
    }

    private DashboardResponse composeDashboard(String id, PartnerMode partnerMode, TransactionStrategy strategy) {
        return switch (strategy) {
            case HOLD_CONNECTION -> loadWithConnectionHeld(id, partnerMode, strategy);
            case RELEASE_BEFORE_HTTP -> loadWithReleasedConnection(id, partnerMode, strategy);
        };
    }

    private DashboardResponse loadWithConnectionHeld(
        String id,
        PartnerMode partnerMode,
        TransactionStrategy strategy
    ) {
        return transactionTemplate.execute(status -> {
            DashboardRow row = dashboardRepository.findById(id);
            PartnerProfile profile = observedOperationSupport.recordConnectionHold(
                strategy,
                () -> partnerClient.fetchProfile(id, partnerMode)
            );
            return toResponse(row, profile, strategy, partnerMode);
        });
    }

    private DashboardResponse loadWithReleasedConnection(
        String id,
        PartnerMode partnerMode,
        TransactionStrategy strategy
    ) {
        DashboardRow row = transactionTemplate.execute(status -> dashboardRepository.findById(id));
        PartnerProfile profile = partnerClient.fetchProfile(id, partnerMode);
        return toResponse(row, profile, strategy, partnerMode);
    }

    private DashboardResponse toResponse(
        DashboardRow row,
        PartnerProfile profile,
        TransactionStrategy strategy,
        PartnerMode partnerMode
    ) {
        return new DashboardResponse(
            row.id(),
            row.title(),
            row.ownerName(),
            row.riskLevel(),
            row.serviceTier(),
            profile.partnerState(),
            profile.advisor(),
            profile.recommendation(),
            profile.riskScore(),
            profile.processingMs(),
            strategy.value(),
            partnerMode.value(),
            row.updatedAt(),
            OffsetDateTime.now()
        );
    }
}

