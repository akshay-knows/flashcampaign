
-- ============================================================
-- V1: PROMOTION REDEMPTION DATABASE
-- ============================================================

-- ============================================================
-- 1. CAMPAIGN REDEMPTION POLICIES
-- Controls total campaign and per-customer redemption limits.
-- ============================================================

CREATE TABLE campaign_redemption_policies (

    id BIGINT NOT NULL AUTO_INCREMENT,

    campaign_code VARCHAR(50) NOT NULL,

    max_redemptions INT NOT NULL,

    max_per_customer INT NOT NULL,

    reserved_count INT NOT NULL DEFAULT 0,

    confirmed_count INT NOT NULL DEFAULT 0,

    policy_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

    created_at DATETIME(6) NOT NULL,

    updated_at DATETIME(6) NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT pk_campaign_redemption_policies
        PRIMARY KEY (id),

    CONSTRAINT uk_redemption_policies_campaign
        UNIQUE (campaign_code),

    CONSTRAINT chk_policy_max_redemptions
        CHECK (max_redemptions > 0),

    CONSTRAINT chk_policy_max_per_customer
        CHECK (max_per_customer > 0),

    CONSTRAINT chk_policy_counters
        CHECK (
            reserved_count >= 0
            AND confirmed_count >= 0
        ),

    CONSTRAINT chk_policy_capacity
        CHECK (
            reserved_count + confirmed_count <= max_redemptions
        ),

    CONSTRAINT chk_policy_status
        CHECK (policy_status IN ('ACTIVE', 'INACTIVE'))

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 2. CUSTOMER CAMPAIGN USAGE
-- Tracks redemption usage for each customer per campaign.
-- ============================================================

CREATE TABLE customer_campaign_usage (

    id BIGINT NOT NULL AUTO_INCREMENT,

    campaign_code VARCHAR(50) NOT NULL,

    customer_id VARCHAR(100) NOT NULL,

    reserved_count INT NOT NULL DEFAULT 0,

    confirmed_count INT NOT NULL DEFAULT 0,

    created_at DATETIME(6) NOT NULL,

    updated_at DATETIME(6) NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT pk_customer_campaign_usage
        PRIMARY KEY (id),

    CONSTRAINT uk_customer_campaign_usage
        UNIQUE (campaign_code, customer_id),

    CONSTRAINT fk_customer_usage_policy
        FOREIGN KEY (campaign_code)
        REFERENCES campaign_redemption_policies (campaign_code)
        ON DELETE RESTRICT,

    CONSTRAINT chk_customer_usage_counters
        CHECK (
            reserved_count >= 0
            AND confirmed_count >= 0
        ),

    INDEX idx_customer_usage_customer
        (customer_id)

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ============================================================
-- 3. REDEMPTIONS
-- Stores each individual reservation and its lifecycle.
-- ============================================================

CREATE TABLE redemptions (

    id BIGINT NOT NULL AUTO_INCREMENT,

    reservation_code VARCHAR(50) NOT NULL,

    idempotency_key VARCHAR(100) NOT NULL,

    request_hash CHAR(64) NOT NULL,

    customer_id VARCHAR(100) NOT NULL,

    campaign_code VARCHAR(50) NOT NULL,

    promo_code VARCHAR(50) NOT NULL,

    cart_reference VARCHAR(100) NOT NULL,

    order_reference VARCHAR(100),

    cart_amount DECIMAL(19,4) NOT NULL,

    discount_amount DECIMAL(19,4) NOT NULL,

    currency VARCHAR(3) NOT NULL,

    offer_version_number BIGINT NOT NULL,

    offer_type VARCHAR(20) NOT NULL,

    discount_value DECIMAL(19,4) NOT NULL,

    minimum_cart_value DECIMAL(19,4) NOT NULL,

    maximum_discount_amount DECIMAL(19,4),

    redemption_status VARCHAR(20) NOT NULL DEFAULT 'RESERVED',

    expires_at DATETIME(6) NOT NULL,

    confirmed_at DATETIME(6),

    released_at DATETIME(6),

    expired_at DATETIME(6),

    release_reason VARCHAR(255),

    created_at DATETIME(6) NOT NULL,

    updated_at DATETIME(6) NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT pk_redemptions
        PRIMARY KEY (id),

    CONSTRAINT uk_redemptions_reservation_code
        UNIQUE (reservation_code),

    CONSTRAINT uk_redemptions_customer_idempotency
        UNIQUE (customer_id, idempotency_key),

    CONSTRAINT fk_redemptions_customer_usage
        FOREIGN KEY (campaign_code, customer_id)
        REFERENCES customer_campaign_usage (campaign_code, customer_id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_redemptions_amounts
        CHECK (
            cart_amount >= 0
            AND discount_amount >= 0
            AND discount_amount <= cart_amount
        ),

    CONSTRAINT chk_redemptions_offer_version
        CHECK (offer_version_number > 0),

    CONSTRAINT chk_redemptions_offer_type
        CHECK (offer_type IN ('FLAT', 'PERCENTAGE')),

    CONSTRAINT chk_redemptions_discount_value
        CHECK (discount_value > 0),

    CONSTRAINT chk_redemptions_minimum_cart
        CHECK (minimum_cart_value >= 0),

    CONSTRAINT chk_redemptions_maximum_discount
        CHECK (
            maximum_discount_amount IS NULL
            OR maximum_discount_amount > 0
        ),

    CONSTRAINT chk_redemptions_status
        CHECK (
            redemption_status IN (
                'RESERVED',
                'CONFIRMED',
                'RELEASED',
                'EXPIRED'
            )
        ),

    INDEX idx_redemptions_campaign_status
        (campaign_code, redemption_status),

    INDEX idx_redemptions_expiry
        (redemption_status, expires_at),

    INDEX idx_redemptions_customer_campaign
        (customer_id, campaign_code),

    INDEX idx_redemptions_order
        (order_reference)

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
