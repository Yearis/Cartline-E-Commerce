CREATE TABLE IF NOT EXISTS product_skus (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    catalog_id VARCHAR(64) NOT NULL,
    variant_id VARCHAR(64) NOT NULL,
    sku_code VARCHAR(100) NOT NULL UNIQUE,
    price DECIMAL(13, 2) NOT NULL,
    discount DECIMAL(13, 2),
    inventory INT UNSIGNED NOT NULL,
    shipping_days INT NOT NULL DEFAULT 3,
    sales_count BIGINT NOT NULL DEFAULT 0,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    version BIGINT DEFAULT 0,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    seller_id BIGINT NOT NULL,

    UNIQUE KEY uk_seller_variant (seller_id, variant_id),
    INDEX idx_sku_catalog (catalog_id),
    INDEX idx_sku_variant (variant_id),

    FOREIGN KEY (seller_id)
    REFERENCES sellers(user_id)
    ON DELETE CASCADE
) AUTO_INCREMENT = 10001;

CREATE TABLE IF NOT EXISTS outbox_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    aggregate_type VARCHAR(50) NOT NULL,
    aggregate_id VARCHAR(100) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_outbox_created (created_at)
);
