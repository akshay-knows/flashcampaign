CREATE TABLE offers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    offer_code VARCHAR(50) NOT NULL,
    offer_name VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    offer_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,

    CONSTRAINT pk_offers PRIMARY KEY (id),
    CONSTRAINT uk_offers_offer_code UNIQUE (offer_code),
    CONSTRAINT chk_offers_status
        CHECK (offer_status IN ('DRAFT', 'ACTIVE', 'INACTIVE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE offer_versions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    offer_id BIGINT NOT NULL,
    version_number BIGINT NOT NULL,
    offer_type VARCHAR(20) NOT NULL,
    discount_value DECIMAL(19,4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    minimum_cart_value DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    maximum_discount_amount DECIMAL(19,4),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,

    CONSTRAINT pk_offer_versions PRIMARY KEY (id),
    CONSTRAINT uk_offer_versions_offer_version
        UNIQUE (offer_id, version_number),
    CONSTRAINT fk_offer_versions_offer
        FOREIGN KEY (offer_id) REFERENCES offers (id)
        ON DELETE RESTRICT,
    CONSTRAINT chk_offer_versions_type
        CHECK (offer_type IN ('FLAT', 'PERCENTAGE')),
    CONSTRAINT chk_offer_versions_discount_value
        CHECK (discount_value > 0),
    CONSTRAINT chk_offer_versions_minimum_cart
        CHECK (minimum_cart_value >= 0),
    CONSTRAINT chk_offer_versions_max_discount
        CHECK (
            maximum_discount_amount IS NULL
            OR maximum_discount_amount > 0
        )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

ALTER TABLE campaigns
    ADD COLUMN offer_version_id BIGINT NULL AFTER promo_code;

-- Preserve any campaigns created against the earlier entry-based model.
-- The fallback offer is inactive and those legacy campaigns are deactivated.
INSERT INTO offers (
    offer_code,
    offer_name,
    description,
    offer_status,
    created_at,
    updated_at
)
SELECT
    'LEGACY-MIGRATION',
    'Legacy Campaign Offer',
    'Inactive placeholder created only to preserve pre-promotion campaign records.',
    'INACTIVE',
    UTC_TIMESTAMP(6),
    UTC_TIMESTAMP(6)
FROM campaigns
LIMIT 1;

INSERT INTO offer_versions (
    offer_id,
    version_number,
    offer_type,
    discount_value,
    currency,
    minimum_cart_value,
    maximum_discount_amount,
    created_at,
    updated_at
)
SELECT
    id,
    1,
    'FLAT',
    0.0001,
    'INR',
    0.0000,
    NULL,
    UTC_TIMESTAMP(6),
    UTC_TIMESTAMP(6)
FROM offers
WHERE offer_code = 'LEGACY-MIGRATION';

UPDATE campaigns c
JOIN offers o
    ON o.offer_code = 'LEGACY-MIGRATION'
JOIN offer_versions ov
    ON ov.offer_id = o.id
   AND ov.version_number = 1
SET
    c.offer_version_id = ov.id,
    c.campaign_status = 'INACTIVE'
WHERE c.offer_version_id IS NULL;

ALTER TABLE campaigns
    MODIFY COLUMN offer_version_id BIGINT NOT NULL,
    ADD INDEX idx_campaigns_offer_version (offer_version_id),
    ADD CONSTRAINT fk_campaigns_offer_version
        FOREIGN KEY (offer_version_id) REFERENCES offer_versions (id)
        ON DELETE RESTRICT,
    DROP CHECK chk_campaigns_entry_limits,
    DROP COLUMN max_entries,
    DROP COLUMN max_entries_per_customer;
