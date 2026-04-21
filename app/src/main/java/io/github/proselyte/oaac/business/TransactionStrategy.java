package io.github.proselyte.oaac.business;

import java.util.Arrays;

public enum TransactionStrategy {
    HOLD_CONNECTION("hold_connection"),
    RELEASE_BEFORE_HTTP("release_before_http");

    private final String value;

    TransactionStrategy(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static TransactionStrategy from(String rawValue, TransactionStrategy defaultValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return defaultValue;
        }

        return Arrays.stream(values())
            .filter(strategy -> strategy.value.equalsIgnoreCase(rawValue))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unsupported transactionMode: " + rawValue));
    }
}

