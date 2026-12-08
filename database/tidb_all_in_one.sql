-- ============================================================================
-- Glow Beauty Store - All-In-One MySQL 8 & TiDB Cloud SQL Setup Script
-- Creates database `glow_beauty_store`, all 15 tables, and initial seed data.
-- Safe to run in MySQL Workbench, mysql CLI, or TiDB Cloud SQL Editor.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS glow_beauty_store
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE glow_beauty_store;

-- 1. Users
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'CUSTOMER',
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    verified_at DATETIME(6),
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Categories
CREATE TABLE IF NOT EXISTS categories (
    slug VARCHAR(60) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    icon VARCHAR(20),
    description VARCHAR(250),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Coupons
CREATE TABLE IF NOT EXISTS coupons (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(40) NOT NULL,
    discount_percent INT NOT NULL,
    min_order_amount INT NOT NULL DEFAULT 0,
    max_discount_amount INT NOT NULL DEFAULT 500,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    expiry_date DATE,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_coupons_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Store Settings
CREATE TABLE IF NOT EXISTS store_settings (
    setting_key VARCHAR(80) PRIMARY KEY,
    setting_value VARCHAR(500) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Email OTPs
CREATE TABLE IF NOT EXISTS email_otps (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(160) NOT NULL,
    purpose VARCHAR(50) NOT NULL,
    reference_id VARCHAR(80),
    otp_hash VARCHAR(128) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL DEFAULT 5,
    last_sent_at DATETIME(6) NOT NULL,
    consumed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    INDEX idx_email_otps_lookup (email, purpose)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Password Reset Tokens
CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(128) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_reset_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_reset_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Addresses
CREATE TABLE IF NOT EXISTS addresses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    country_code VARCHAR(5) NOT NULL DEFAULT '+91',
    mobile_number VARCHAR(10) NOT NULL,
    pin_code VARCHAR(6) NOT NULL,
    house_number VARCHAR(150) NOT NULL,
    street_area VARCHAR(220) NOT NULL,
    post_office VARCHAR(150),
    landmark VARCHAR(180),
    city VARCHAR(100) NOT NULL,
    district VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    address_type VARCHAR(20) NOT NULL DEFAULT 'HOME',
    default_address BOOLEAN NOT NULL DEFAULT FALSE,
    latitude DOUBLE,
    longitude DOUBLE,
    map_display_name VARCHAR(350),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_address_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Products
CREATE TABLE IF NOT EXISTS products (
    id VARCHAR(40) PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    brand VARCHAR(120) NOT NULL,
    category VARCHAR(60) NOT NULL,
    price INT NOT NULL,
    original_price INT NOT NULL,
    discount VARCHAR(40),
    rating DOUBLE NOT NULL DEFAULT 4.5,
    reviews_count INT NOT NULL DEFAULT 0,
    tag VARCHAR(50),
    image VARCHAR(500) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    stock_quantity INT NOT NULL DEFAULT 50,
    INDEX idx_products_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Cart Items
CREATE TABLE IF NOT EXISTS cart_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    product_id VARCHAR(40) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_cart_user_product UNIQUE (user_id, product_id),
    CONSTRAINT fk_cart_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_cart_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. Wishlist Items
CREATE TABLE IF NOT EXISTS wishlist_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    product_id VARCHAR(40) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_wishlist_user_product UNIQUE (user_id, product_id),
    CONSTRAINT fk_wishlist_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_wishlist_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. Product Reviews
CREATE TABLE IF NOT EXISTS product_reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id VARCHAR(40) NOT NULL,
    user_id BIGINT NOT NULL,
    reviewer_name VARCHAR(120) NOT NULL,
    rating INT NOT NULL,
    comment VARCHAR(800) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    INDEX idx_reviews_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. Orders
CREATE TABLE IF NOT EXISTS orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_number VARCHAR(40) NOT NULL,
    user_id BIGINT NOT NULL,
    subtotal_amount INT NOT NULL,
    delivery_charge INT NOT NULL,
    total_amount INT NOT NULL,
    savings_amount INT NOT NULL,
    coupon_code VARCHAR(40),
    coupon_discount_amount INT NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL,
    payment_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    tracking_number VARCHAR(80),
    courier_name VARCHAR(80),
    delivered_at DATETIME(6),
    shipping_address VARCHAR(500) NOT NULL,
    delivery_recipient_name VARCHAR(120),
    delivery_phone VARCHAR(20),
    delivery_pin_code VARCHAR(10),
    delivery_address_type VARCHAR(20),
    delivery_latitude DOUBLE,
    delivery_longitude DOUBLE,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_orders_number UNIQUE (order_number),
    CONSTRAINT fk_order_user FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. Order Items
CREATE TABLE IF NOT EXISTS order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id VARCHAR(40) NOT NULL,
    product_name VARCHAR(200) NOT NULL,
    product_brand VARCHAR(120) NOT NULL,
    unit_price INT NOT NULL,
    quantity INT NOT NULL,
    CONSTRAINT fk_order_item_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14. Order Status History
CREATE TABLE IF NOT EXISTS order_status_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    note VARCHAR(300),
    changed_by VARCHAR(120),
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_history_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 15. Newsletter Subscribers
CREATE TABLE IF NOT EXISTS newsletter_subscribers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(160) NOT NULL,
    subscribed_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_newsletter_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed 7 Beauty Categories
INSERT IGNORE INTO categories (slug, name, icon, description, active, display_order) VALUES
('makeup', 'Makeup', '💄', 'Lipsticks, foundations, eyeshadows & mascaras', TRUE, 1),
('skincare', 'Skincare', '🧴', 'Hydrating serums, gel creams & broad-spectrum SPF', TRUE, 2),
('haircare', 'Haircare', '✨', 'Nourishing oils, serums & scalp treatments', TRUE, 3),
('fragrances', 'Fragrances', '🌸', 'Signature perfumes & floral mists', TRUE, 4),
('bath-and-body', 'Bath & Body', '🛁', 'Whipped body butters, washes & scrubs', TRUE, 5),
('beauty-tools', 'Beauty Tools', '🪞', 'Makeup brushes, jade rollers & gua sha tools', TRUE, 6),
('personal-care', 'Personal Care', '🌿', 'Daily hygiene, lip balms & hand care essentials', TRUE, 7);

-- Seed 15 Beauty Products
INSERT IGNORE INTO products (id, name, brand, category, price, original_price, discount, rating, reviews_count, tag, image, description, stock_quantity) VALUES
('prod-1', 'Velvet Matte Liquid Lipstick - Berry Rose', 'M.A.C Cosmetics', 'makeup', 1850, 2200, '16% OFF', 4.8, 1420, 'Bestseller', 'https://images.unsplash.com/photo-1586495777744-4413f21062fa?auto=format&fit=crop&w=600&q=80', 'Long-lasting, smudge-proof velvet liquid lipstick infused with hydrating vitamin E.', 45),
('prod-2', 'Fit Me Matte + Poreless Liquid Foundation', 'Maybelline New York', 'makeup', 549, 699, '21% OFF', 4.6, 3890, 'Trending', 'https://images.unsplash.com/photo-1522335789203-aabd1fc54bc9?auto=format&fit=crop&w=600&q=80', 'Lightweight, breathable liquid formula that refines pores and leaves a natural matte finish.', 80),
('prod-3', 'Rose Gold Sunset 18-Shade Eyeshadow Palette', 'Huda Beauty', 'makeup', 4350, 5375, '19% OFF', 4.9, 860, 'Recommended', 'https://images.unsplash.com/photo-1512496015851-a90fb38ba796?auto=format&fit=crop&w=600&q=80', 'Highly pigmented duo-chromes, buttery mattes and dazzling glitters for day-to-night looks.', 30),
('prod-4', 'Hyaluronic Acid 2% + B5 Hydration Serum', 'The Ordinary', 'skincare', 700, 850, '18% OFF', 4.7, 5210, 'Bestseller', 'https://images.unsplash.com/photo-1620916566398-39f1143ab7be?auto=format&fit=crop&w=600&q=80', 'Water-based formulation combining low, medium, and high molecular-weight hyaluronic acid molecules.', 100),
('prod-5', 'Eau De Parfum - Bloom Petals 50ml', 'Gucci', 'fragrances', 6850, 7900, '13% OFF', 4.9, 412, 'Recommended', 'https://images.unsplash.com/photo-1592945403244-b3fbafd7f539?auto=format&fit=crop&w=600&q=80', 'An intoxicating blend of tuberose, jasmine bud extract, and Rangoon Creeper for a floral signature.', 20),
('prod-6', 'Glow & Dew Multi-Action Cheek & Lip Tint', 'Glow Botanicals', 'makeup', 699, 999, '30% OFF', 4.5, 978, 'New Arrival', 'https://images.unsplash.com/photo-1596462502278-27bfdc403348?auto=format&fit=crop&w=600&q=80', 'Creamy, blendable multi-pot tint enriched with beetroot extract and jojoba seed oil.', 65),
('prod-7', 'Radiant Rose Hip Seed Cold-Pressed Face Oil', 'Kama Ayurveda', 'skincare', 1950, 2400, '19% OFF', 4.8, 654, 'Trending', 'https://images.unsplash.com/photo-1608248597359-71c19b0d1935?auto=format&fit=crop&w=600&q=80', 'Pure, virgin organic seed oil that hydrates, revitalizes tone, and smooths fine texture.', 40),
('prod-8', 'Voluminous Lash Paradise Waterproof Mascara', 'L''Oréal Paris', 'makeup', 799, 999, '20% OFF', 4.6, 2840, 'Bestseller', 'https://images.unsplash.com/photo-1591360236480-4ed861025fa1?auto=format&fit=crop&w=600&q=80', 'Feathery soft full lash fringe with intense black pigment that stays up to 36 hours.', 75),
('prod-9', 'Ceramide & Vitamin C Brightening Gel Cream', 'Laneige', 'skincare', 1850, 2150, '14% OFF', 4.7, 1120, 'Recommended', 'https://images.unsplash.com/photo-1556228720-195a672e8a03?auto=format&fit=crop&w=600&q=80', 'Ultra-hydrating gel cream formulated with micro-hyaluronic acid and brightening vitamin C.', 55),
('prod-10', 'On-the-Go Nude Mini Lipstick Trio', 'Nykaa Cosmetics', 'makeup', 899, 1299, '31% OFF', 4.6, 3100, 'Trending', 'https://images.unsplash.com/photo-1571781926291-c477ebfd024b?auto=format&fit=crop&w=600&q=80', 'Trio of universal nude shades in rich satin-matte finish, travel-friendly packaging.', 90),
('prod-11', 'Rosemary & Biotin Hair Strengthening Oil', 'Forest Essentials', 'haircare', 1450, 1750, '17% OFF', 4.9, 1980, 'Bestseller', 'https://images.unsplash.com/photo-1535585209827-a15fcdbc4c2d?auto=format&fit=crop&w=600&q=80', 'Herbal scalp stimulating infusion powered by rosemary leaf extract, bhringraj, and biotin.', 60),
('prod-12', 'Dewy Ultra-Light Sunscreen Gel SPF 50+ PA++++', 'Dot & Key', 'skincare', 495, 595, '17% OFF', 4.7, 4720, 'Trending', 'https://images.unsplash.com/photo-1598440947619-2c35fc9aa908?auto=format&fit=crop&w=600&q=80', 'Zero white-cast, water-light broad spectrum sunscreen gel infused with cica and hyaluronic acid.', 110),
('prod-13', 'Whipped Shea & Rosewater Body Butter', 'The Body Shop', 'bath-and-body', 1195, 1495, '20% OFF', 4.8, 920, 'New Arrival', 'https://images.unsplash.com/photo-1608248543803-ba4f8c70ae0b?auto=format&fit=crop&w=600&q=80', '96-hour moisture-rich whipped body butter infused with community-fair-trade shea butter and rose extract.', 70),
('prod-14', 'Rose Quartz Gua Sha & Pro Makeup Brush Set', 'Glow Studio Tools', 'beauty-tools', 1299, 1699, '24% OFF', 4.8, 530, 'New Arrival', 'https://images.unsplash.com/photo-1596462502278-27bfdc403348?auto=format&fit=crop&w=600&q=80', 'Sculpting natural rose quartz facial roller & ultra-soft vegan synthetic blending brush kit.', 50),
('prod-15', 'Peptide & Honey Overnight Lip & Hand Repair Duo', 'Plum Goodness', 'personal-care', 599, 799, '25% OFF', 4.7, 640, 'New Arrival', 'https://images.unsplash.com/photo-1556228720-195a672e8a03?auto=format&fit=crop&w=600&q=80', 'Nourishing daily personal care kit with shea hand cream and restorative peptide lip treatment.', 85);

-- Seed Default Coupons & Store Settings
INSERT IGNORE INTO coupons (code, discount_percent, min_order_amount, max_discount_amount, active, expiry_date, created_at) VALUES
('GLOW20', 20, 499, 500, TRUE, DATE_ADD(CURDATE(), INTERVAL 1 YEAR), NOW(6)),
('BEAUTY10', 10, 299, 300, TRUE, DATE_ADD(CURDATE(), INTERVAL 1 YEAR), NOW(6));

INSERT IGNORE INTO store_settings (setting_key, setting_value) VALUES
('storeName', 'Glow Beauty Store'),
('announcementText', 'GRAND GLOW SALE: Flat 20% OFF orders over ₹499 with code GLOW20 | Free Delivery over ₹499');
