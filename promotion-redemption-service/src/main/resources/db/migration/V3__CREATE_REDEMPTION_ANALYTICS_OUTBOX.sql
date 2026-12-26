CREATE TABLE redemption_analytics_outbox (

    id BIGINT NOT NULL AUTO_INCREMENT,

    event_id CHAR(36) NOT NULL,

    event_type VARCHAR(50) NOT NULL,

    event_version INT NOT NULL DEFAULT 1,

    reservation_code VARCHAR(50) NOT NULL,

    payload JSON NOT NULL,

    delivery_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    attempt_count INT NOT NULL DEFAULT 0,

    next_attempt_at DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),

    locked_until DATETIME(6),

    published_at DATETIME(6),

    last_error VARCHAR(1000),

    created_at DATETIME(6) NOT NULL,

    updated_at DATETIME(6) NOT NULL,

    CONSTRAINT pk_redemption_analytics_outbox
        PRIMARY KEY (id),

    CONSTRAINT uk_analytics_outbox_event_id
        UNIQUE (event_id),

    CONSTRAINT chk_analytics_outbox_status
        CHECK (
            delivery_status IN (
                'PENDING',
                'PROCESSING',
                'PUBLISHED',
                'FAILED'
            )
        ),

    INDEX idx_analytics_outbox_pending
        (delivery_status, next_attempt_at, id),

    INDEX idx_analytics_outbox_locked
        (delivery_status, locked_until)

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
