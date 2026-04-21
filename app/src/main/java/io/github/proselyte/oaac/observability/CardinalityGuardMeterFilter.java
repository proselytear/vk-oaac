package io.github.proselyte.oaac.observability;

import java.util.Set;
import java.util.regex.Pattern;

import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.core.instrument.config.MeterFilterReply;

public class CardinalityGuardMeterFilter implements MeterFilter {

    private static final Pattern RAW_RESOURCE_PATTERN =
        Pattern.compile(".*/([0-9]+|[0-9a-fA-F]{8,}|[0-9a-fA-F-]{16,})(/.*)?$");

    private static final Set<String> FORBIDDEN_TAG_KEYS = Set.of(
        "dashboard.id",
        "partner.id",
        "traceId",
        "spanId",
        "sql"
    );

    @Override
    public MeterFilterReply accept(io.micrometer.core.instrument.Meter.Id id) {
        for (Tag tag : id.getTags()) {
            if (FORBIDDEN_TAG_KEYS.contains(tag.getKey())) {
                return MeterFilterReply.DENY;
            }

            if ((MetricsContract.Tags.URI.equals(tag.getKey()) || MetricsContract.Tags.PATH.equals(tag.getKey()))
                && isRawUri(tag.getValue())) {
                return MeterFilterReply.DENY;
            }
        }

        return MeterFilterReply.NEUTRAL;
    }

    private boolean isRawUri(String value) {
        return value != null
            && !value.contains("{")
            && RAW_RESOURCE_PATTERN.matcher(value).matches();
    }
}

