package com.flashcampaign.redemption.analytics.outbox.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.sqs.SqsClient;

@Configuration
@ConditionalOnProperty(prefix = "analytics.outbox.publisher", name = "enabled", havingValue = "true")
public class AnalyticsSqsClientConfiguration {

    @Bean(destroyMethod = "close")
    public SqsClient analyticsSqsClient() {
        // Uses the default AWS credential and region provider chains.
        // ECS should provide an IAM task role, not static access keys in properties.
        return SqsClient.builder().build();
    }
}
