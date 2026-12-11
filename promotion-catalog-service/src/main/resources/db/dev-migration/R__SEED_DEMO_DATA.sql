-- Development-only seed data for Promotion Catalog Service.
-- Loaded only when the local Spring profile adds classpath:db/dev-migration.
--
-- This is a REPEATABLE migration, so Flyway checks its checksum on migrate.
-- Each insert is idempotent: existing records are not overwritten.
-- This is intentional for immutable OfferVersion records and to avoid resetting
-- data that may have been edited while exploring the local API.
--
-- To add demo data, append new stable offer codes, offer-version numbers and
-- campaign codes/promo codes. Do not change an existing OfferVersion's terms;
-- create a new version number instead.
--
-- Campaign schedules use UTC-relative dates so the ACTIVE samples are usable
-- after a fresh local database setup.

-- ============================================================
-- OFFERS
-- ============================================================

INSERT INTO offers (
    offer_code,
    offer_name,
    description,
    offer_status,
    created_at,
    updated_at
)
SELECT
    seed.offer_code,
    seed.offer_name,
    seed.description,
    seed.offer_status,
    UTC_TIMESTAMP(6),
    UTC_TIMESTAMP(6)
FROM (
    SELECT
        'WELCOME-OFFER' AS offer_code,
        'Welcome Discount' AS offer_name,
        'Introductory percentage discount for new customers.' AS description,
        'ACTIVE' AS offer_status
    UNION ALL SELECT
        'SUMMER-OFFER',
        'Summer Sale Discount',
        'Seasonal percentage discount for eligible carts.',
        'ACTIVE'
    UNION ALL SELECT
        'FLAT-SAVINGS',
        'Flat Cart Savings',
        'Fixed-value discount for qualifying orders.',
        'ACTIVE'
    UNION ALL SELECT
        'FESTIVE-OFFER',
        'Festive Celebration Discount',
        'Festive season percentage discount.',
        'ACTIVE'
    UNION ALL SELECT
        'CLEARANCE-OFFER',
        'Clearance Discount',
        'Discount retained for historical inactive campaigns.',
        'INACTIVE'
    UNION ALL SELECT
        'NEW-CUSTOMER-OFFER',
        'New Customer Special',
        'Draft offer awaiting business approval.',
        'DRAFT'
    UNION ALL SELECT
        'WINTER-OFFER',
        'Winter Sale Discount',
        'Historical winter promotion retained for expired campaign examples.',
        'INACTIVE'
) seed
WHERE NOT EXISTS (
    SELECT 1
    FROM offers existing
    WHERE existing.offer_code = seed.offer_code
);

-- ============================================================
-- IMMUTABLE OFFER VERSIONS
-- ============================================================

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
    o.id,
    seed.version_number,
    seed.offer_type,
    seed.discount_value,
    'INR',
    seed.minimum_cart_value,
    seed.maximum_discount_amount,
    UTC_TIMESTAMP(6),
    UTC_TIMESTAMP(6)
FROM (
    SELECT
        'WELCOME-OFFER' AS offer_code,
        1 AS version_number,
        'PERCENTAGE' AS offer_type,
        10.0000 AS discount_value,
        499.0000 AS minimum_cart_value,
        300.0000 AS maximum_discount_amount
    UNION ALL SELECT
        'WELCOME-OFFER', 2, 'PERCENTAGE', 15.0000, 799.0000, 500.0000
    UNION ALL SELECT
        'SUMMER-OFFER', 1, 'PERCENTAGE', 20.0000, 999.0000, 700.0000
    UNION ALL SELECT
        'SUMMER-OFFER', 2, 'PERCENTAGE', 25.0000, 1499.0000, 1000.0000
    UNION ALL SELECT
        'FLAT-SAVINGS', 1, 'FLAT', 200.0000, 999.0000, NULL
    UNION ALL SELECT
        'FESTIVE-OFFER', 1, 'PERCENTAGE', 18.0000, 1299.0000, 600.0000
    UNION ALL SELECT
        'CLEARANCE-OFFER', 1, 'FLAT', 100.0000, 499.0000, NULL
    UNION ALL SELECT
        'NEW-CUSTOMER-OFFER', 1, 'PERCENTAGE', 12.0000, 599.0000, 400.0000
    UNION ALL SELECT
        'WINTER-OFFER', 1, 'PERCENTAGE', 20.0000, 999.0000, 800.0000
) seed
JOIN offers o
    ON o.offer_code = seed.offer_code
WHERE NOT EXISTS (
    SELECT 1
    FROM offer_versions existing
    WHERE existing.offer_id = o.id
      AND existing.version_number = seed.version_number
);

-- ============================================================
-- CAMPAIGNS
-- Every campaign references one exact immutable OfferVersion.
-- ============================================================

INSERT INTO campaigns (
    campaign_code,
    campaign_name,
    promo_code,
    offer_version_id,
    description,
    start_at,
    end_at,
    campaign_status,
    created_at,
    updated_at,
    version
)
SELECT
    seed.campaign_code,
    seed.campaign_name,
    seed.promo_code,
    ov.id,
    seed.description,
    seed.start_at,
    seed.end_at,
    seed.campaign_status,
    UTC_TIMESTAMP(6),
    UTC_TIMESTAMP(6),
    0
FROM (
    SELECT
        'CMP-WELCOME-001' AS campaign_code,
        'Welcome Week' AS campaign_name,
        'WELCOME10' AS promo_code,
        'WELCOME-OFFER' AS offer_code,
        1 AS offer_version,
        'Welcome discount for first-time shoppers.' AS description,
        DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 1 DAY) AS start_at,
        DATE_ADD(UTC_TIMESTAMP(6), INTERVAL 30 DAY) AS end_at,
        'ACTIVE' AS campaign_status
    UNION ALL SELECT
        'CMP-SUMMER-001', 'Summer Shopping Festival', 'SUMMER20',
        'SUMMER-OFFER', 1,
        'Summer promotion with a minimum cart threshold.',
        DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 2 DAY),
        DATE_ADD(UTC_TIMESTAMP(6), INTERVAL 20 DAY),
        'ACTIVE'
    UNION ALL SELECT
        'CMP-SUMMER-002', 'Summer Super Saver', 'SUMMER25',
        'SUMMER-OFFER', 2,
        'Higher discount version for a higher qualifying cart value.',
        DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 1 HOUR),
        DATE_ADD(UTC_TIMESTAMP(6), INTERVAL 14 DAY),
        'ACTIVE'
    UNION ALL SELECT
        'CMP-FLAT-001', 'Flat 200 Off', 'FLAT200',
        'FLAT-SAVINGS', 1,
        'Flat INR 200 discount on qualifying carts.',
        DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 1 DAY),
        DATE_ADD(UTC_TIMESTAMP(6), INTERVAL 45 DAY),
        'ACTIVE'
    UNION ALL SELECT
        'CMP-FESTIVE-001', 'Festive Preview', 'FESTIVE18',
        'FESTIVE-OFFER', 1,
        'Scheduled festive campaign, not yet available to customers.',
        DATE_ADD(UTC_TIMESTAMP(6), INTERVAL 7 DAY),
        DATE_ADD(UTC_TIMESTAMP(6), INTERVAL 21 DAY),
        'DRAFT'
    UNION ALL SELECT
        'CMP-WELCOME-002', 'Welcome Plus Launch', 'WELCOME15',
        'WELCOME-OFFER', 2,
        'Draft campaign pinned to the second welcome offer version.',
        DATE_ADD(UTC_TIMESTAMP(6), INTERVAL 10 DAY),
        DATE_ADD(UTC_TIMESTAMP(6), INTERVAL 40 DAY),
        'DRAFT'
    UNION ALL SELECT
        'CMP-CLEARANCE-001', 'Clearance Sale Archive', 'CLEARANCE100',
        'CLEARANCE-OFFER', 1,
        'Historical campaign retained after deactivation.',
        DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 20 DAY),
        DATE_ADD(UTC_TIMESTAMP(6), INTERVAL 10 DAY),
        'INACTIVE'
    UNION ALL SELECT
        'CMP-WINTER-001', 'Winter Sale Archive', 'WINTER20',
        'WINTER-OFFER', 1,
        'Expired winter campaign retained for admin listing and filtering examples.',
        DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 60 DAY),
        DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 30 DAY),
        'EXPIRED'
    UNION ALL SELECT
        'CMP-FESTIVE-002', 'Festive Flash Deal', 'FESTIVEFLASH',
        'FESTIVE-OFFER', 1,
        'Short-duration festive campaign currently available.',
        DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 3 HOUR),
        DATE_ADD(UTC_TIMESTAMP(6), INTERVAL 3 DAY),
        'ACTIVE'
    UNION ALL SELECT
        'CMP-FLAT-002', 'Upcoming Cart Savings', 'UPCOMING200',
        'FLAT-SAVINGS', 1,
        'Upcoming flat discount campaign for qualifying carts.',
        DATE_ADD(UTC_TIMESTAMP(6), INTERVAL 3 DAY),
        DATE_ADD(UTC_TIMESTAMP(6), INTERVAL 10 DAY),
        'DRAFT'
) seed
JOIN offers o
    ON o.offer_code = seed.offer_code
JOIN offer_versions ov
    ON ov.offer_id = o.id
   AND ov.version_number = seed.offer_version
WHERE NOT EXISTS (
    SELECT 1
    FROM campaigns existing
    WHERE existing.campaign_code = seed.campaign_code
       OR existing.promo_code = seed.promo_code
);
