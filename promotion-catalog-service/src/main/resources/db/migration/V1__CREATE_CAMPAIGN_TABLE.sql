CREATE TABLE campaigns (

    id BIGINT NOT NULL AUTO_INCREMENT,

    campaign_code VARCHAR(50) NOT NULL,

    campaign_name VARCHAR(150) NOT NULL,

    promo_code VARCHAR(50) NOT NULL,

    description VARCHAR(500),

    start_at DATETIME(6) NOT NULL,

    end_at DATETIME(6) NOT NULL,

    max_entries INT NOT NULL,

    max_entries_per_customer INT NOT NULL,

    campaign_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',

    created_at DATETIME(6) NOT NULL,

    updated_at DATETIME(6) NOT NULL,

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT pk_campaigns
        PRIMARY KEY (id),

    CONSTRAINT uk_campaigns_campaign_code
        UNIQUE (campaign_code),

    CONSTRAINT uk_campaigns_promo_code
        UNIQUE (promo_code),

    CONSTRAINT chk_campaigns_date_range
        CHECK (end_at > start_at),

    CONSTRAINT chk_campaigns_entry_limits
        CHECK (
            max_entries > 0
            AND max_entries_per_customer > 0
        ),

    INDEX idx_campaigns_status_dates
        (campaign_status, start_at, end_at)

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
