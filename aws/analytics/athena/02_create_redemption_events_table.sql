CREATE EXTERNAL TABLE IF NOT EXISTS campaign_analytics.redemption_events (
    event_id string,
    event_type string,
    event_version int,
    occurred_at string,
    reservation_code string,
    campaign_id bigint,
    campaign_code string,
    campaign_name string,
    promo_code string,
    discount_amount decimal(19,4),
    currency string,
    previous_status string
)
PARTITIONED BY (event_date string)
ROW FORMAT SERDE 'org.openx.data.jsonserde.JsonSerDe'
WITH SERDEPROPERTIES (
    "mapping.event_id" = "eventId",
    "mapping.event_type" = "eventType",
    "mapping.event_version" = "eventVersion",
    "mapping.occurred_at" = "occurredAt",
    "mapping.reservation_code" = "reservationCode",
    "mapping.campaign_id" = "campaignId",
    "mapping.campaign_code" = "campaignCode",
    "mapping.campaign_name" = "campaignName",
    "mapping.promo_code" = "promoCode",
    "mapping.discount_amount" = "discountAmount",
    "mapping.previous_status" = "previousStatus"
)
STORED AS INPUTFORMAT 'org.apache.hadoop.mapred.TextInputFormat'
OUTPUTFORMAT 'org.apache.hadoop.hive.ql.io.HiveIgnoreKeyTextOutputFormat'
LOCATION 's3://YOUR_ANALYTICS_BUCKET/campaign-analytics/events/'
TBLPROPERTIES (
    "projection.enabled" = "true",
    "projection.event_date.type" = "date",
    "projection.event_date.format" = "yyyy-MM-dd",
    "projection.event_date.range" = "2026-01-01,NOW",
    "projection.event_date.interval" = "1",
    "projection.event_date.interval.unit" = "DAYS",
    "storage.location.template" = "s3://YOUR_ANALYTICS_BUCKET/campaign-analytics/events/event_date=${event_date}/"
);
