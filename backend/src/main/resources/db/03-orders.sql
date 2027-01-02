CREATE TABLE IF NOT EXISTS carts (
    user_id BIGINT NOT NULL PRIMARY KEY,
    total_amount DECIMAL(13, 2) NOT NULL DEFAULT 0.00,

    FOREIGN KEY (user_id)
    REFERENCES users(id)
    ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS cart_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    quantity INT NOT NULL,
    unit_price DECIMAL(13, 2) NOT NULL,
    total_price DECIMAL(13, 2) NOT NULL,
    sku_id BIGINT NOT NULL,
    cart_id BIGINT NOT NULL,

    FOREIGN KEY (sku_id)
    REFERENCES product_skus(id)
    ON DELETE CASCADE,

    FOREIGN KEY (cart_id)
    REFERENCES carts(user_id)
    ON DELETE CASCADE
) AUTO_INCREMENT = 10001;

CREATE TABLE IF NOT EXISTS orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_date_time DATETIME NOT NULL,
    total_amount DECIMAL(13, 2) NOT NULL,
    order_status VARCHAR(255) NOT NULL,

    shipping_address_line1 VARCHAR(255) NOT NULL,
    shipping_address_line2 VARCHAR(255),
    shipping_landmark VARCHAR(255),
    shipping_city VARCHAR(255) NOT NULL,
    shipping_state VARCHAR(255) NOT NULL,
    shipping_country VARCHAR(255) NOT NULL,
    shipping_zip_code VARCHAR(255) NOT NULL,
    user_id BIGINT NOT NULL,

    FOREIGN KEY (user_id)
    REFERENCES users(id)
    ON DELETE CASCADE
) AUTO_INCREMENT = 10001;

CREATE TABLE IF NOT EXISTS order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    quantity INT NOT NULL,
    unit_price DECIMAL(13, 2) NOT NULL,
    total_price DECIMAL(13, 2) NOT NULL,

    sku_id BIGINT,
    seller_id BIGINT NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    brand VARCHAR(255) NOT NULL,
    sku_code VARCHAR(100) NOT NULL,
    discount DECIMAL(13, 2),
    thumbnail_url VARCHAR(500),
    item_status VARCHAR(50) NOT NULL DEFAULT 'PROCESSING',
    tracking_number VARCHAR(100),
    carrier VARCHAR(100),
    order_id BIGINT NOT NULL,

    FOREIGN KEY (sku_id)
    REFERENCES product_skus(id)
    ON DELETE SET NULL,

    FOREIGN KEY (order_id)
    REFERENCES orders(id)
    ON DELETE CASCADE
) AUTO_INCREMENT = 10001;
