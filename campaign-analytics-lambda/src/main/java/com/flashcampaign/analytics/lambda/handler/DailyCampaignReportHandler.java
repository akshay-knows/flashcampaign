package com.flashcampaign.analytics.lambda.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.flashcampaign.analytics.lambda.model.CampaignAnalyticsRow;
import com.flashcampaign.analytics.lambda.service.AthenaAnalyticsQueryService;
import com.flashcampaign.analytics.lambda.service.CampaignAnalyticsReportFormatter;
import com.flashcampaign.analytics.lambda.service.CampaignAnalyticsSqlBuilder;
import com.flashcampaign.analytics.lambda.service.LambdaAnalyticsServices;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class DailyCampaignReportHandler implements RequestHandler<Map<String, Object>, String> {

    private static final Logger LOGGER = Logger.getLogger(DailyCampaignReportHandler.class.getName());

    private final AthenaAnalyticsQueryService queryService;
    private final CampaignAnalyticsSqlBuilder sqlBuilder;
    private final SnsClient snsClient;
    private final CampaignAnalyticsReportFormatter formatter;
    private final String topicArn;

    public DailyCampaignReportHandler() {
        this(
                LambdaAnalyticsServices.queryService(),
                LambdaAnalyticsServices.sqlBuilder(),
                SnsClient.builder().build(),
                new CampaignAnalyticsReportFormatter(),
                LambdaAnalyticsServices.requiredEnvironment("SNS_TOPIC_ARN")
        );
    }

    DailyCampaignReportHandler(
            AthenaAnalyticsQueryService queryService,
            CampaignAnalyticsSqlBuilder sqlBuilder,
            SnsClient snsClient,
            CampaignAnalyticsReportFormatter formatter,
            String topicArn
    ) {
        this.queryService = queryService;
        this.sqlBuilder = sqlBuilder;
        this.snsClient = snsClient;
        this.formatter = formatter;
        this.topicArn = topicArn;
    }

    @Override
    public String handleRequest(Map<String, Object> input, Context context) {
        LocalDate reportDate = parseReportDate(input);
        String sql = sqlBuilder.campaignSummary(reportDate, reportDate, null);
        List<CampaignAnalyticsRow> rows = queryService.execute(sql).stream()
                .map(CampaignAnalyticsRow::from)
                .toList();

        String message = formatter.format(reportDate, rows);
        String subject = "FlashCampaign daily campaign performance - " + reportDate;
        snsClient.publish(PublishRequest.builder()
                .topicArn(topicArn)
                .subject(subject)
                .message(message)
                .build());

        LOGGER.info("Published daily campaign report. reportDate=" + reportDate
                + ", campaignCount=" + rows.size());
        return "Report published for " + reportDate;
    }

    private LocalDate parseReportDate(Map<String, Object> input) {
        Object supplied = input == null ? null : input.get("reportDate");
        if (supplied == null || supplied.toString().isBlank()) {
            return LocalDate.now(ZoneOffset.UTC).minusDays(1);
        }
        return LocalDate.parse(supplied.toString());
    }
}
