package io.github.proselyte.oaac.observability;

public final class MetricsContract {

    private MetricsContract() {
    }

    public static final class Meters {
        public static final String ENDPOINT_REQUESTS = "oaac.endpoint.requests";
        public static final String ENDPOINT_LATENCY = "oaac.endpoint.latency";
        public static final String DASHBOARD_COMPOSITION = "oaac.dashboard.composition";
        public static final String PARTNER_CLIENT_REQUESTS = "oaac.partner.client.requests";
        public static final String PARTNER_CLIENT_LATENCY = "oaac.partner.client.latency";
        public static final String TX_CONNECTION_HOLD = "oaac.tx.connection.hold";
        public static final String READINESS_DB_LATENCY = "oaac.readiness.db.latency";

        private Meters() {
        }
    }

    public static final class Tags {
        public static final String ENDPOINT = "endpoint";
        public static final String RESULT = "result";
        public static final String PARTNER_MODE = "partner.mode";
        public static final String TRANSACTION_STRATEGY = "transaction.strategy";
        public static final String URI = "uri";
        public static final String PATH = "path";

        private Tags() {
        }
    }

    public static final class TagValues {
        public static final String SUCCESS = "success";
        public static final String ERROR = "error";
        public static final String TIMEOUT = "timeout";
        public static final String NOT_APPLICABLE = "n/a";
        public static final String CACHED_TRUE = "true";

        private TagValues() {
        }
    }

    public static final class Endpoints {
        public static final String DASHBOARD = "dashboard";
        public static final String ADMIN_STATUS = "admin-status";

        private Endpoints() {
        }
    }

    public static final class Observations {
        public static final String ENDPOINT_DASHBOARD = "oaac.endpoint.dashboard";
        public static final String ENDPOINT_ADMIN_STATUS = "oaac.endpoint.admin-status";
        public static final String DASHBOARD_COMPOSE = "oaac.dashboard.compose";
        public static final String PARTNER_CALL = "oaac.partner.call";
        public static final String READINESS_DB = "oaac.readiness.db";
        public static final String TX_CONNECTION_HOLD = "oaac.tx.connection.hold";

        private Observations() {
        }
    }
}

