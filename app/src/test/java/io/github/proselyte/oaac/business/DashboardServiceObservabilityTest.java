package io.github.proselyte.oaac.business;

import java.time.OffsetDateTime;

import io.github.proselyte.oaac.config.DemoProperties;
import io.github.proselyte.oaac.data.DashboardRepository;
import io.github.proselyte.oaac.data.DashboardRow;
import io.github.proselyte.oaac.integration.PartnerClient;
import io.github.proselyte.oaac.integration.PartnerProfile;
import io.github.proselyte.oaac.observability.MetricsContract;
import io.github.proselyte.oaac.observability.ObservedOperationSupport;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.web.client.ResourceAccessException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DashboardServiceObservabilityTest {

    @Test
    void publishesRequiredMetersForSuccessfulDashboardCall() {
        DashboardRepository dashboardRepository = mock(DashboardRepository.class);
        when(dashboardRepository.findById("dash-001")).thenReturn(new DashboardRow(
            "dash-001",
            "Revenue pulse",
            "alice",
            "gold",
            "tier-1",
            OffsetDateTime.now()
        ));

        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        ObservationRegistry observationRegistry = ObservationRegistry.create();
        ObservedOperationSupport observedOperationSupport = new ObservedOperationSupport(observationRegistry, meterRegistry);
        PartnerClient partnerClient = new PartnerClient(null, observedOperationSupport) {
            @Override
            public PartnerProfile fetchProfile(String dashboardId, PartnerMode partnerMode) {
                return observedOperationSupport.recordPartnerCall(partnerMode, () -> new PartnerProfile(
                    dashboardId,
                    "healthy",
                    "partner-core",
                    "scale-up",
                    12,
                    140
                ));
            }
        };
        DashboardService dashboardService = new DashboardService(
            dashboardRepository,
            partnerClient,
            observedOperationSupport,
            new DemoProperties(),
            new NoOpTransactionManager()
        );

        dashboardService.composeDashboard("dash-001", PartnerMode.NORMAL, "hold_connection");

        Counter endpointCounter = meterRegistry.get(MetricsContract.Meters.ENDPOINT_REQUESTS)
            .tag(MetricsContract.Tags.ENDPOINT, MetricsContract.Endpoints.DASHBOARD)
            .tag(MetricsContract.Tags.RESULT, MetricsContract.TagValues.SUCCESS)
            .tag(MetricsContract.Tags.TRANSACTION_STRATEGY, "hold_connection")
            .tag(MetricsContract.Tags.PARTNER_MODE, "normal")
            .counter();

        Timer endpointTimer = meterRegistry.get(MetricsContract.Meters.ENDPOINT_LATENCY)
            .tag(MetricsContract.Tags.ENDPOINT, MetricsContract.Endpoints.DASHBOARD)
            .tag(MetricsContract.Tags.RESULT, MetricsContract.TagValues.SUCCESS)
            .tag(MetricsContract.Tags.TRANSACTION_STRATEGY, "hold_connection")
            .tag(MetricsContract.Tags.PARTNER_MODE, "normal")
            .timer();

        Timer partnerTimer = meterRegistry.get(MetricsContract.Meters.PARTNER_CLIENT_LATENCY)
            .tag(MetricsContract.Tags.PARTNER_MODE, "normal")
            .tag(MetricsContract.Tags.RESULT, MetricsContract.TagValues.SUCCESS)
            .timer();

        Timer connectionHoldTimer = meterRegistry.get(MetricsContract.Meters.TX_CONNECTION_HOLD)
            .tag(MetricsContract.Tags.TRANSACTION_STRATEGY, "hold_connection")
            .tag(MetricsContract.Tags.RESULT, MetricsContract.TagValues.SUCCESS)
            .timer();

        assertThat(endpointCounter.count()).isEqualTo(1.0d);
        assertThat(endpointTimer.count()).isEqualTo(1L);
        assertThat(partnerTimer.count()).isEqualTo(1L);
        assertThat(connectionHoldTimer.count()).isEqualTo(1L);
        assertThat(endpointCounter.count()).isEqualTo(endpointTimer.count());
    }

    @Test
    void classifiesPartnerTimeoutsAsTimeoutResult() {
        DashboardRepository dashboardRepository = mock(DashboardRepository.class);
        when(dashboardRepository.findById("dash-001")).thenReturn(new DashboardRow(
            "dash-001",
            "Revenue pulse",
            "alice",
            "gold",
            "tier-1",
            OffsetDateTime.now()
        ));
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        ObservationRegistry observationRegistry = ObservationRegistry.create();
        ObservedOperationSupport observedOperationSupport = new ObservedOperationSupport(observationRegistry, meterRegistry);
        PartnerClient partnerClient = new PartnerClient(null, observedOperationSupport) {
            @Override
            public PartnerProfile fetchProfile(String dashboardId, PartnerMode partnerMode) {
                return observedOperationSupport.recordPartnerCall(partnerMode, () -> {
                    throw new ResourceAccessException("Read timed out");
                });
            }
        };

        DashboardService dashboardService = new DashboardService(
            dashboardRepository,
            partnerClient,
            observedOperationSupport,
            new DemoProperties(),
            new NoOpTransactionManager()
        );

        assertThatThrownBy(() -> dashboardService.composeDashboard("dash-001", PartnerMode.SLOW, "hold_connection"))
            .isInstanceOf(ResourceAccessException.class);

        Counter endpointCounter = meterRegistry.get(MetricsContract.Meters.ENDPOINT_REQUESTS)
            .tag(MetricsContract.Tags.ENDPOINT, MetricsContract.Endpoints.DASHBOARD)
            .tag(MetricsContract.Tags.RESULT, MetricsContract.TagValues.TIMEOUT)
            .tag(MetricsContract.Tags.TRANSACTION_STRATEGY, "hold_connection")
            .tag(MetricsContract.Tags.PARTNER_MODE, "slow")
            .counter();

        Counter partnerCounter = meterRegistry.get(MetricsContract.Meters.PARTNER_CLIENT_REQUESTS)
            .tag(MetricsContract.Tags.PARTNER_MODE, "slow")
            .tag(MetricsContract.Tags.RESULT, MetricsContract.TagValues.TIMEOUT)
            .counter();

        assertThat(endpointCounter.count()).isEqualTo(1.0d);
        assertThat(partnerCounter.count()).isEqualTo(1.0d);
    }

    private static final class NoOpTransactionManager implements PlatformTransactionManager {

        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
        }

        @Override
        public void rollback(TransactionStatus status) {
        }
    }
}
