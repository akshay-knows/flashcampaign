package com.flashcampaign.analytics.lambda.service;

import software.amazon.awssdk.services.athena.AthenaClient;

import java.time.Duration;

public final class LambdaAnalyticsServices {

    private LambdaAnalyticsServices() {
    }

    public static AthenaAnalyticsQueryService queryService() {
        String database = requiredEnvironment("ATHENA_DATABASE");
        String table = environment("ATHENA_TABLE", database + ".redemption_events");
        String workgroup = environment("ATHENA_WORKGROUP", "campaign-analytics");
        String outputLocation = requiredEnvironment("ATHENA_OUTPUT_LOCATION");
        long timeoutSeconds = Long.parseLong(environment("ATHENA_QUERY_TIMEOUT_SECONDS", "20"));

        return new AthenaAnalyticsQueryService(
                AthenaClient.builder().build(),
                database,
                workgroup,
                outputLocation,
                Duration.ofSeconds(timeoutSeconds),
                300
        );
    }

    public static CampaignAnalyticsSqlBuilder sqlBuilder() {
        String database = requiredEnvironment("ATHENA_DATABASE");
        return new CampaignAnalyticsSqlBuilder(
                environment("ATHENA_TABLE", database + ".redemption_events"));
    }

    public static String requiredEnvironment(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Required environment variable is missing: " + name);
        }
        return value.trim();
    }

    public static String environment(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }
}
