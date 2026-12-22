package com.flashcampaign.analytics.lambda.handler;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashcampaign.analytics.contract.RedemptionAnalyticsEvent;
import com.flashcampaign.analytics.contract.RedemptionAnalyticsEventType;
import com.flashcampaign.analytics.lambda.config.LambdaObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RedemptionEventS3HandlerTest {

    @Mock
    private S3Client s3Client;

    private final ObjectMapper objectMapper = LambdaObjectMapper.create();

    @Test
    void storesEventUsingUtcDateAndEventIdAsTheS3ObjectKey() throws Exception {
        RedemptionAnalyticsEvent analyticsEvent = new RedemptionAnalyticsEvent(
                UUID.fromString("a12b34c5-d678-90ef-1234-567890abcdef"),
                RedemptionAnalyticsEventType.REDEMPTION_CONFIRMED,
                1,
                Instant.parse("2026-12-22T10:30:00Z"),
                "RSV-123",
                101L,
                "DIWALI2027",
                "Diwali Mega Sale",
                "DIWALI20",
                new BigDecimal("500.0000"),
                "INR",
                "RESERVED"
        );

        SQSEvent input = sqsEvent("message-1", objectMapper.writeValueAsString(analyticsEvent));
        RedemptionEventS3Handler handler = new RedemptionEventS3Handler(
                s3Client, objectMapper, "analytics-bucket", "campaign-analytics/events");

        SQSBatchResponse response = handler.handleRequest(input, null);

        assertTrue(response.getBatchItemFailures().isEmpty());
        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(requestCaptor.capture(), any(RequestBody.class));
        assertEquals("analytics-bucket", requestCaptor.getValue().bucket());
        assertEquals(
                "campaign-analytics/events/event_date=2026-12-22/a12b34c5-d678-90ef-1234-567890abcdef.json",
                requestCaptor.getValue().key()
        );
    }

    @Test
    void returnsOnlyInvalidMessagesAsPartialBatchFailures() {
        SQSEvent input = new SQSEvent();
        input.setRecords(List.of(
                message("invalid-message", "{not-json"),
                message("another-invalid-message", "{}")
        ));
        RedemptionEventS3Handler handler = new RedemptionEventS3Handler(
                s3Client, objectMapper, "analytics-bucket", "events/");

        SQSBatchResponse response = handler.handleRequest(input, null);

        assertEquals(2, response.getBatchItemFailures().size());
        assertEquals("invalid-message", response.getBatchItemFailures().get(0).getItemIdentifier());
        assertEquals("another-invalid-message", response.getBatchItemFailures().get(1).getItemIdentifier());
    }

    private SQSEvent sqsEvent(String id, String body) {
        SQSEvent event = new SQSEvent();
        event.setRecords(List.of(message(id, body)));
        return event;
    }

    private SQSEvent.SQSMessage message(String id, String body) {
        SQSEvent.SQSMessage message = new SQSEvent.SQSMessage();
        message.setMessageId(id);
        message.setBody(body);
        return message;
    }
}
