package io.github.proselyte.oaac.business;

import java.util.Arrays;

public enum PartnerMode {
    NORMAL("normal"),
    SLOW("slow"),
    ERROR("error");

    private final String value;

    PartnerMode(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static PartnerMode from(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return NORMAL;
        }

        return Arrays.stream(values())
            .filter(mode -> mode.value.equalsIgnoreCase(rawValue))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unsupported partnerMode: " + rawValue));
    }
}

