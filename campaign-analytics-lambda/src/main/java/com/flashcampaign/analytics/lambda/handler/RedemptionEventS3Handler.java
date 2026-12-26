package com.flashcampaign.analytics.lambda.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashcampaign.analytics.contract.RedemptionAnalyticsEvent;
import com.flashcampaign.analytics.lambda.config.LambdaObjectMapper;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * SQS-triggered ingestion Lambda. One event is written per deterministic S3 key.
 * Duplicate delivery of an eventId writes the same object key.
 */
public class RedemptionEventS3Handler implements RequestHandler<SQSEvent, SQSBatchResponse> {

    private static final Logger LOGGER = Logger.getLogger(RedemptionEventS3Handler.class.getName());

    private final S3Client s3Client;
    private final ObjectMapper objectMapper;
    private final String bucket;
    private final String prefix;

    public RedemptionEventS3Handler() {
        this(
                S3Client.builder().build(),
                LambdaObjectMapper.create(),
                requiredEnvironment("ANALYTICS_S3_BUCKET"),
                environment("ANALYTICS_S3_PREFIX", "campaign-analytics/events/")
        );
    }

    RedemptionEventS3Handler(S3Client s3Client, ObjectMapper objectMapper, String bucket, String prefix) {
        this.s3Client = s3Client;
        this.objectMapper = objectMapper;
        this.bucket = bucket;
        this.prefix = normalizePrefix(prefix);
    }

    @Override
    public SQSBatchResponse handleRequest(SQSEvent input, Context context) {
        List<SQSBatchResponse.BatchItemFailure> failures = new ArrayList<>();
        if (input == null || input.getRecords() == null) {
            return new SQSBatchResponse(failures);
        }

        for (SQSEvent.SQSMessage message : input.getRecords()) {
            try {
                RedemptionAnalyticsEvent event =
                        objectMapper.readValue(message.getBody(), RedemptionAnalyticsEvent.class);
                validate(event);

                String eventDate = event.occurredAt()
                        .atZone(ZoneOffset.UTC)
                        .toLocalDate()
                        .toString();
                String key = prefix + "event_date=" + eventDate + "/" + event.eventId() + ".json";

                PutObjectRequest request = PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(key)
                        .contentType("application/json")
                        .build();

                s3Client.putObject(request, RequestBody.fromBytes(objectMapper.writeValueAsBytes(event)));
                LOGGER.info("Stored analytics event. eventId=" + event.eventId()
                        + ", type=" + event.eventType() + ", key=" + key);
            } catch (Exception exception) {
                LOGGER.log(Level.SEVERE,
                        "Failed to process analytics SQS message. messageId=" + message.getMessageId(),
                        exception);
                failures.add(new SQSBatchResponse.BatchItemFailure(message.getMessageId()));
            }
        }

        return new SQSBatchResponse(failures);
    }

    private static void validate(RedemptionAnalyticsEvent event) {
        if (event == null || event.eventId() == null || event.eventType() == null
                || event.occurredAt() == null || event.reservationCode() == null
                || event.campaignCode() == null || event.promoCode() == null
                || event.discountAmount() == null || event.currency() == null) {
            throw new IllegalArgumentException("Analytics event is missing a required field");
        }
    }

    private static String normalizePrefix(String prefix) {
        String value = prefix == null ? "" : prefix.trim();
        if (value.isEmpty()) {
            return "";
        }
        return value.endsWith("/") ? value : value + "/";
    }

    private static String requiredEnvironment(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Required environment variable is missing: " + name);
        }
        return value.trim();
    }

    private static String environment(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }
}
