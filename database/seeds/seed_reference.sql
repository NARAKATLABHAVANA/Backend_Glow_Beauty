-- ============================================================================
-- Glow Beauty Store - MySQL 8.0 / TiDB Cloud Seed Data Script
-- Safe idempotent inserts (INSERT IGNORE) matching DataInitializer.java
-- ============================================================================

USE glow_beauty_store;

-- 1. Seed 7 Beauty Categories
INSERT IGNORE INTO categories (slug, name, icon, description, active, display_order) VALUES
('makeup', 'Makeup', '💄', 'Lipsticks, foundations, eyeshadows & mascaras', TRUE, 1),
('skincare', 'Skincare', '🧴', 'Hydrating serums, gel creams & broad-spectrum SPF', TRUE, 2),
('haircare', 'Haircare', '✨', 'Nourishing oils, serums & scalp treatments', TRUE, 3),
('fragrances', 'Fragrances', '🌸', 'Signature perfumes & floral mists', TRUE, 4),
('bath-and-body', 'Bath & Body', '🛁', 'Whipped body butters, washes & scrubs', TRUE, 5),
('beauty-tools', 'Beauty Tools', '🪞', 'Makeup brushes, jade rollers & gua sha tools', TRUE, 6),
('personal-care', 'Personal Care', '🌿', 'Daily hygiene, lip balms & hand care essentials', TRUE, 7);

-- 2. Seed 15 Curated Beauty Products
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

-- 3. Seed Default Promotional Coupons
INSERT IGNORE INTO coupons (code, discount_percent, min_order_amount, max_discount_amount, active, expiry_date, created_at) VALUES
('GLOW20', 20, 499, 500, TRUE, DATE_ADD(CURDATE(), INTERVAL 1 YEAR), NOW(6)),
('BEAUTY10', 10, 299, 300, TRUE, DATE_ADD(CURDATE(), INTERVAL 1 YEAR), NOW(6));

-- 4. Seed Default Store Settings
INSERT IGNORE INTO store_settings (setting_key, setting_value) VALUES
('storeName', 'Glow Beauty Store'),
('announcementText', 'GRAND GLOW SALE: Flat 20% OFF orders over ₹499 with code GLOW20 | Free Delivery over ₹499');
