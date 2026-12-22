-- Replace the example date with the UTC event date to inspect.
SELECT
    campaign_id,
    campaign_code,
    campaign_name,
    currency,
    SUM(CASE WHEN event_type = 'REDEMPTION_RESERVED' THEN 1 ELSE 0 END) AS reservations_created,
    SUM(CASE WHEN event_type = 'REDEMPTION_CONFIRMED' THEN 1 ELSE 0 END) AS confirmed_orders,
    SUM(CASE WHEN event_type = 'REDEMPTION_RELEASED' AND previous_status = 'RESERVED' THEN 1 ELSE 0 END) AS released_before_confirmation,
    SUM(CASE WHEN event_type = 'REDEMPTION_RELEASED' AND previous_status = 'CONFIRMED' THEN 1 ELSE 0 END) AS cancellations_after_confirmation,
    SUM(CASE WHEN event_type = 'REDEMPTION_EXPIRED' THEN 1 ELSE 0 END) AS expired_reservations,
    SUM(CASE WHEN event_type = 'REDEMPTION_CONFIRMED' THEN discount_amount ELSE DECIMAL '0.0000' END) AS gross_confirmed_discount,
    SUM(CASE WHEN event_type = 'REDEMPTION_RELEASED' AND previous_status = 'CONFIRMED' THEN discount_amount ELSE DECIMAL '0.0000' END) AS reversed_discount,
    SUM(CASE
        WHEN event_type = 'REDEMPTION_CONFIRMED' THEN discount_amount
        WHEN event_type = 'REDEMPTION_RELEASED' AND previous_status = 'CONFIRMED' THEN -discount_amount
        ELSE DECIMAL '0.0000'
    END) AS net_discount_amount
FROM campaign_analytics.redemption_events
WHERE event_date = '2026-12-21'
GROUP BY campaign_id, campaign_code, campaign_name, currency
ORDER BY net_discount_amount DESC;
