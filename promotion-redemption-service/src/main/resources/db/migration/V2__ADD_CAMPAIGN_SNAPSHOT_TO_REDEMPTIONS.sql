ALTER TABLE redemptions
    ADD COLUMN campaign_id BIGINT NULL AFTER campaign_code,
    ADD COLUMN campaign_name VARCHAR(150) NULL AFTER campaign_id;
