package com.flashcampaign.analytics.lambda.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashcampaign.analytics.lambda.config.LambdaObjectMapper;
import com.flashcampaign.analytics.lambda.model.CampaignAnalyticsRow;
import com.flashcampaign.analytics.lambda.service.AthenaAnalyticsQueryService;
import com.flashcampaign.analytics.lambda.service.CampaignAnalyticsSqlBuilder;
import com.flashcampaign.analytics.lambda.service.LambdaAnalyticsServices;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

public class CampaignAnalyticsApiHandler
        implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private static final Logger LOGGER = Logger.getLogger(CampaignAnalyticsApiHandler.class.getName());
    private static final Pattern CAMPAIGNS_PATH =
            Pattern.compile("^/analytics/campaigns(?:/([0-9]+)(?:/daily)?)?/?$");

    private final AthenaAnalyticsQueryService queryService;
    private final CampaignAnalyticsSqlBuilder sqlBuilder;
    private final ObjectMapper objectMapper;

    public CampaignAnalyticsApiHandler() {
        this(LambdaAnalyticsServices.queryService(),
                LambdaAnalyticsServices.sqlBuilder(),
                LambdaObjectMapper.create());
    }

    CampaignAnalyticsApiHandler(
            AthenaAnalyticsQueryService queryService,
            CampaignAnalyticsSqlBuilder sqlBuilder,
            ObjectMapper objectMapper
    ) {
        this.queryService = queryService;
        this.sqlBuilder = sqlBuilder;
        this.objectMapper = objectMapper;
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(
            APIGatewayProxyRequestEvent request,
            Context context
    ) {
        try {
            if (request == null || !"GET".equalsIgnoreCase(request.getHttpMethod())) {
                return response(405, Map.of("error", "Only GET is supported"));
            }

            String path = request.getPath() == null ? "" : request.getPath();
            int analyticsPathIndex = path.indexOf("/analytics/campaigns");
            if (analyticsPathIndex >= 0) {
                path = path.substring(analyticsPathIndex);
            }

            var matcher = CAMPAIGNS_PATH.matcher(path);
            if (!matcher.matches()) {
                return response(404, Map.of("error", "Analytics route not found"));
            }

            String campaignIdText = matcher.group(1);
            Long campaignId = campaignIdText == null ? null : Long.valueOf(campaignIdText);
            if (campaignId != null && campaignId <= 0) {
                return response(400, Map.of("error", "campaignId must be positive"));
            }
            boolean daily = campaignId != null && path.replaceAll("/+$", "").endsWith("/daily");

            Map<String, String> query = request.getQueryStringParameters() == null
                    ? Map.of() : request.getQueryStringParameters();

            LocalDate endDate = parseDate(query.get("endDate"),
                    LocalDate.now(ZoneOffset.UTC).minusDays(1));
            LocalDate startDate = parseDate(query.get("startDate"), endDate);

            String sql = daily
                    ? sqlBuilder.dailyCampaignSummary(startDate, endDate, campaignId)
                    : sqlBuilder.campaignSummary(startDate, endDate, campaignId);

            List<CampaignAnalyticsRow> rows = queryService.execute(sql).stream()
                    .map(CampaignAnalyticsRow::from)
                    .toList();

            return response(200, Map.of(
                    "startDate", startDate.toString(),
                    "endDate", endDate.toString(),
                    "granularity", daily ? "DAILY" : "CAMPAIGN",
                    "results", rows
            ));
        } catch (IllegalArgumentException | DateTimeException exception) {
            return response(400, Map.of("error", exception.getMessage()));
        } catch (Exception exception) {
            LOGGER.log(Level.SEVERE, "Campaign analytics API request failed", exception);
            return response(500, Map.of("error", "Unable to generate campaign analytics"));
        }
    }

    private LocalDate parseDate(String value, LocalDate defaultValue) {
        return value == null || value.isBlank() ? defaultValue : LocalDate.parse(value);
    }

    private APIGatewayProxyResponseEvent response(int statusCode, Object body) {
        try {
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(statusCode)
                    .withHeaders(Map.of(
                            "Content-Type", "application/json",
                            "Access-Control-Allow-Origin", "*",
                            "Access-Control-Allow-Headers", "Content-Type"
                    ))
                    .withBody(objectMapper.writeValueAsString(body));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize analytics API response", exception);
        }
    }
}
