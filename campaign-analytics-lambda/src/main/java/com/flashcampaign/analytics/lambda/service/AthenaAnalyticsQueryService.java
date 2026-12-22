package com.flashcampaign.analytics.lambda.service;

import software.amazon.awssdk.services.athena.AthenaClient;
import software.amazon.awssdk.services.athena.model.*;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AthenaAnalyticsQueryService {

    private final AthenaClient athenaClient;
    private final String database;
    private final String workgroup;
    private final String outputLocation;
    private final Duration queryTimeout;
    private final long pollIntervalMillis;

    public AthenaAnalyticsQueryService(
            AthenaClient athenaClient,
            String database,
            String workgroup,
            String outputLocation,
            Duration queryTimeout,
            long pollIntervalMillis
    ) {
        this.athenaClient = athenaClient;
        this.database = database;
        this.workgroup = workgroup;
        this.outputLocation = outputLocation;
        this.queryTimeout = queryTimeout;
        this.pollIntervalMillis = pollIntervalMillis;
    }

    public List<Map<String, String>> execute(String sql) {
        StartQueryExecutionResponse started = athenaClient.startQueryExecution(
                StartQueryExecutionRequest.builder()
                        .queryString(sql)
                        .queryExecutionContext(QueryExecutionContext.builder().database(database).build())
                        .workGroup(workgroup)
                        .resultConfiguration(ResultConfiguration.builder()
                                .outputLocation(outputLocation)
                                .build())
                        .build()
        );
        String queryExecutionId = started.queryExecutionId();
        waitForCompletion(queryExecutionId);
        return readAllResults(queryExecutionId);
    }

    private void waitForCompletion(String queryExecutionId) {
        long deadline = System.nanoTime() + queryTimeout.toNanos();
        while (System.nanoTime() < deadline) {
            GetQueryExecutionResponse response = athenaClient.getQueryExecution(
                    GetQueryExecutionRequest.builder().queryExecutionId(queryExecutionId).build());
            QueryExecutionStatus status = response.queryExecution().status();
            QueryExecutionState state = status.state();

            if (state == QueryExecutionState.SUCCEEDED) {
                return;
            }
            if (state == QueryExecutionState.FAILED || state == QueryExecutionState.CANCELLED) {
                throw new IllegalStateException(
                        "Athena query " + state + ": " + status.stateChangeReason());
            }
            sleepBeforePolling();
        }
        throw new IllegalStateException(
                "Athena query did not finish within " + queryTimeout.toSeconds()
                        + " seconds. QueryExecutionId=" + queryExecutionId);
    }

    private List<Map<String, String>> readAllResults(String queryExecutionId) {
        List<Map<String, String>> results = new ArrayList<>();
        String nextToken = null;
        boolean headerRow = true;

        do {
            GetQueryResultsRequest.Builder request = GetQueryResultsRequest.builder()
                    .queryExecutionId(queryExecutionId)
                    .maxResults(1000);
            if (nextToken != null) {
                request.nextToken(nextToken);
            }

            GetQueryResultsResponse response = athenaClient.getQueryResults(request.build());
            List<ColumnInfo> columns = response.resultSet().resultSetMetadata().columnInfo();

            for (Row row : response.resultSet().rows()) {
                if (headerRow) {
                    headerRow = false;
                    continue;
                }

                Map<String, String> values = new LinkedHashMap<>();
                List<Datum> data = row.data();
                for (int index = 0; index < columns.size(); index++) {
                    String value = index < data.size() ? data.get(index).varCharValue() : null;
                    values.put(columns.get(index).name(), value);
                }
                results.add(values);
            }
            nextToken = response.nextToken();
        } while (nextToken != null);

        return results;
    }

    private void sleepBeforePolling() {
        try {
            Thread.sleep(pollIntervalMillis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for Athena query", exception);
        }
    }
}
