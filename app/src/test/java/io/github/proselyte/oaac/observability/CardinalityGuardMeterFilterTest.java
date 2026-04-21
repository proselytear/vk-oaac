package io.github.proselyte.oaac.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CardinalityGuardMeterFilterTest {

    @Test
    void deniesRawDashboardUriTags() {
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        meterRegistry.config().meterFilter(new CardinalityGuardMeterFilter());

        Counter.builder("demo.denied")
            .tag("uri", "/api/v1/dashboard/123")
            .register(meterRegistry)
            .increment();

        assertThat(meterRegistry.getMeters()).isEmpty();
    }

    @Test
    void allowsTemplatedUriTags() {
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        meterRegistry.config().meterFilter(new CardinalityGuardMeterFilter());

        Counter.builder("demo.allowed")
            .tag("uri", "/api/v1/dashboard/{id}")
            .register(meterRegistry)
            .increment();

        assertThat(meterRegistry.getMeters()).hasSize(1);
    }
}

