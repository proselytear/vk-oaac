package io.github.proselyte.oaac.observability;

import java.net.http.HttpTimeoutException;
import java.util.function.Supplier;

import io.github.proselyte.oaac.business.PartnerMode;
import io.github.proselyte.oaac.business.TransactionStrategy;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.Timer;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

@Component
public class ObservedOperationSupport {

    private static final Logger logger = LoggerFactory.getLogger(ObservedOperationSupport.class);

    private final ObservationRegistry observationRegistry;
    private final MeterRegistry meterRegistry;

    public ObservedOperationSupport(ObservationRegistry observationRegistry, MeterRegistry meterRegistry) {
        this.observationRegistry = observationRegistry;
        this.meterRegistry = meterRegistry;
    }

    public <T> T recordEndpoint(
        String endpoint,
        String transactionStrategy,
        String partnerMode,
        String observationName,
        Supplier<T> action
    ) {
        Tags tags = Tags.of(
            Tag.of(MetricsContract.Tags.ENDPOINT, endpoint),
            Tag.of(MetricsContract.Tags.TRANSACTION_STRATEGY, transactionStrategy),
            Tag.of(MetricsContract.Tags.PARTNER_MODE, partnerMode)
        );

        return record(
            observationName,
            MetricsContract.Meters.ENDPOINT_REQUESTS,
            MetricsContract.Meters.ENDPOINT_LATENCY,
            tags,
            action
        );
    }

    public <T> T recordDashboardComposition(TransactionStrategy transactionStrategy, Supplier<T> action) {
        Tags tags = Tags.of(
            Tag.of(MetricsContract.Tags.TRANSACTION_STRATEGY, transactionStrategy.value())
        );

        return recordTimerOnly(
            MetricsContract.Observations.DASHBOARD_COMPOSE,
            MetricsContract.Meters.DASHBOARD_COMPOSITION,
            tags,
            action
        );
    }

    public <T> T recordPartnerCall(PartnerMode partnerMode, Supplier<T> action) {
        Tags tags = Tags.of(Tag.of(MetricsContract.Tags.PARTNER_MODE, partnerMode.value()));

        return record(
            MetricsContract.Observations.PARTNER_CALL,
            MetricsContract.Meters.PARTNER_CLIENT_REQUESTS,
            MetricsContract.Meters.PARTNER_CLIENT_LATENCY,
            tags,
            action
        );
    }

    public <T> T recordConnectionHold(TransactionStrategy transactionStrategy, Supplier<T> action) {
        Tags tags = Tags.of(Tag.of(MetricsContract.Tags.TRANSACTION_STRATEGY, transactionStrategy.value()));

        return recordTimerOnly(
            MetricsContract.Observations.TX_CONNECTION_HOLD,
            MetricsContract.Meters.TX_CONNECTION_HOLD,
            tags,
            action
        );
    }

    public <T> T recordReadinessProbe(Supplier<T> action) {
        Tags tags = Tags.empty();

        return recordTimerOnly(
            MetricsContract.Observations.READINESS_DB,
            MetricsContract.Meters.READINESS_DB_LATENCY,
            tags,
            action
        );
    }

    private <T> T record(
        String observationName,
        String counterName,
        String timerName,
        Tags tags,
        Supplier<T> action
    ) {
        String result = MetricsContract.TagValues.SUCCESS;
        Timer.Sample sample = Timer.start(meterRegistry);
        Observation observation = Observation.createNotStarted(observationName, observationRegistry);

        for (Tag tag : tags) {
            observation.lowCardinalityKeyValue(tag.getKey(), tag.getValue());
        }

        observation.start();
        try (Observation.Scope ignored = observation.openScope()) {
            logger.info("Observed operation started: {}", observationName);
            return action.get();
        } catch (RuntimeException exception) {
            result = classify(exception);
            observation.error(exception);
            throw exception;
        } finally {
            observation.stop();

            Tags meterTags = tags.and(MetricsContract.Tags.RESULT, result);
            Counter.builder(counterName)
                .tags(meterTags)
                .register(meterRegistry)
                .increment();

            sample.stop(Timer.builder(timerName)
                .publishPercentileHistogram(true)
                .tags(meterTags)
                .register(meterRegistry));
        }
    }

    private <T> T recordTimerOnly(
        String observationName,
        String timerName,
        Tags tags,
        Supplier<T> action
    ) {
        String result = MetricsContract.TagValues.SUCCESS;
        Timer.Sample sample = Timer.start(meterRegistry);
        Observation observation = Observation.createNotStarted(observationName, observationRegistry);

        for (Tag tag : tags) {
            observation.lowCardinalityKeyValue(tag.getKey(), tag.getValue());
        }

        observation.start();
        try (Observation.Scope ignored = observation.openScope()) {
            logger.info("Observed operation started: {}", observationName);
            return action.get();
        } catch (RuntimeException exception) {
            result = classify(exception);
            observation.error(exception);
            throw exception;
        } finally {
            observation.stop();

            Tags meterTags = tags.and(MetricsContract.Tags.RESULT, result);
            sample.stop(Timer.builder(timerName)
                .publishPercentileHistogram(true)
                .tags(meterTags)
                .register(meterRegistry));
        }
    }

    private String classify(RuntimeException exception) {
        Throwable rootCause = NestedExceptionUtils.getMostSpecificCause(exception);

        if (exception instanceof QueryTimeoutException
            || exception instanceof ResourceAccessException
            || rootCause instanceof HttpTimeoutException
            || rootCause instanceof java.net.SocketTimeoutException) {
            return MetricsContract.TagValues.TIMEOUT;
        }

        if (exception instanceof RestClientException) {
            return MetricsContract.TagValues.ERROR;
        }

        return MetricsContract.TagValues.ERROR;
    }
}
