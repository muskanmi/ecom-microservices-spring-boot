-- Demo data for ONE seller account: a shop profile (approved) plus 21 products with pictures.
--
--   1. Register the seller in the seller console first (and finish 2FA setup).
--   2. Run (from the project folder):
--
--        docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD"' < database/seed-seller-demo.sql
--
-- Change the email below to seed a different seller. Safe to run again: products that
-- already exist for this seller are skipped, so nothing is duplicated.
-- The pictures live in frontend/public/products and seller-admin-ui/public/products,
-- so they show in the storefront (5173) and the seller console (5174).
-- Two items are deliberately low / out of stock so the inventory alerts and
-- seller notifications have something to show.

SET NAMES utf8mb4;
SET @seller_email = 'mittalmuskan758+seller@gmail.com';
SET @shop_name = 'Muskan Demo Store';

SET @seller_id = (
  SELECT id FROM auth_service_db.users
  WHERE LOWER(email) = LOWER(@seller_email) AND role = 'SELLER'
  LIMIT 1
);

-- Shop profile: create it approved (or approve the existing one) so products can be added.
INSERT INTO auth_service_db.seller_profiles (user_id, shop_name, approval_status, created_at)
SELECT @seller_id, @shop_name, 'APPROVED', NOW() FROM DUAL
WHERE @seller_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM auth_service_db.seller_profiles WHERE user_id = @seller_id);

UPDATE auth_service_db.seller_profiles
SET approval_status = 'APPROVED'
WHERE user_id = @seller_id;

USE catalog_db;

-- Categories (only the ones that do not exist yet)
INSERT INTO categories (name, parent_id)
SELECT 'Accessories', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Accessories');

INSERT INTO categories (name, parent_id)
SELECT 'Beauty', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Beauty');

INSERT INTO categories (name, parent_id)
SELECT 'Electronics', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Electronics');

INSERT INTO categories (name, parent_id)
SELECT 'Fashion', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Fashion');

INSERT INTO categories (name, parent_id)
SELECT 'Footwear', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Footwear');

INSERT INTO categories (name, parent_id)
SELECT 'Home & Kitchen', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Home & Kitchen');

DROP TEMPORARY TABLE IF EXISTS seed_products;
CREATE TEMPORARY TABLE seed_products (
  name VARCHAR(255), category VARCHAR(100), price DECIMAL(10,2), mrp DECIMAL(10,2),
  stock INT, image1 VARCHAR(255), image2 VARCHAR(255), image3 VARCHAR(255), description VARCHAR(2000)
);

INSERT INTO seed_products (name, category, price, mrp, stock, image1, image2, image3, description) VALUES
  ('Wireless Bluetooth Headphones', 'Electronics', 2499, 3999, 40, '/products/headphones-black.png', '/products/electronics-headphones-blue.png', '/products/headphones-black-3.png', 'Over-ear wireless headphones with deep bass, 30-hour battery life, soft ear cushions and a built-in microphone for calls.'),
  ('Smartwatch Fitness Tracker', 'Electronics', 3299, 4999, 25, '/products/smartwatch.png', '/products/smartwatch-2.png', '/products/smartwatch-3.png', 'AMOLED display smartwatch with heart-rate and sleep tracking, 7-day battery and water resistance for everyday workouts.'),
  ('Ergonomic Wireless Mouse', 'Electronics', 699, 999, 80, '/products/mouse.svg', '/products/mouse-2.svg', '/products/mouse-3.svg', 'Quiet-click wireless mouse with adjustable DPI, comfortable grip and a long-lasting battery.'),
  ('15.6 inch Business Laptop', 'Electronics', 42999, 49999, 8, '/products/laptop.svg', '/products/laptop-2.svg', '/products/laptop-3.svg', 'Thin and light laptop with a full HD display, 16 GB RAM and a fast 512 GB SSD for work and study.'),
  ('Android Smartphone 128GB', 'Electronics', 17999, 21999, 3, '/products/phone-galaxy.svg', '/products/phone-galaxy-2.svg', '/products/phone-galaxy-3.svg', '6.5 inch display smartphone with a 50 MP camera, 128 GB storage and all-day battery. Limited stock.'),
  ('Floral Summer Dress', 'Fashion', 1299, 1999, 30, '/products/fashion-dress.png', '/products/fashion-dress-2.png', '/products/fashion-dress-3.png', 'Light, breathable floral dress with a flattering fit. Perfect for summer outings and casual days.'),
  ('Mens Cotton Casual Shirt', 'Fashion', 899, 1499, 50, '/products/shirt.svg', '/products/shirt-2.svg', '/products/shirt-3.svg', 'Soft 100 percent cotton shirt with a regular fit. Easy to pair with jeans or chinos.'),
  ('Slim Fit Blue Jeans', 'Fashion', 1499, 2299, 45, '/products/jeans.svg', '/products/jeans-2.svg', '/products/jeans-3.svg', 'Stretch denim jeans with a slim fit and a comfortable mid rise, built for everyday wear.'),
  ('Lightweight Running Shoes', 'Footwear', 1999, 2999, 35, '/products/running-shoes.png', '/products/running-shoes-2.png', '/products/running-shoes-3.png', 'Cushioned, breathable running shoes with a grippy sole for daily runs and gym sessions.'),
  ('Casual Green Sneakers', 'Footwear', 1599, 2499, 20, '/products/footwear-green-shoe.png', '/products/footwear-green-shoe-2.png', '/products/footwear-green-shoe-3.png', 'Everyday sneakers with a soft insole and a clean look that goes with any outfit.'),
  ('Tan Leather Handbag', 'Accessories', 2199, 3299, 18, '/products/accessories-handbag.png', '/products/accessories-handbag-2.png', '/products/accessories-handbag-3.png', 'Roomy handbag in soft faux leather with a zip closure, inner pockets and a detachable strap.'),
  ('Black Tote Handbag', 'Accessories', 1799, 2699, 12, '/products/black-handbag.png', '/products/black-handbag-2.png', '/products/black-handbag-3.png', 'Structured tote with a spacious interior that fits a laptop, books and daily essentials.'),
  ('Matte Finish Lipstick', 'Beauty', 499, 799, 100, '/products/beauty-lipstick.png', '/products/beauty-lipstick-2.png', '/products/beauty-lipstick-3.png', 'Long-wear matte lipstick with rich colour and a smooth, non-drying finish.'),
  ('Eau de Parfum 50ml', 'Beauty', 1499, 2499, 40, '/products/perfume.png', '/products/perfume-2.png', '/products/perfume-3.png', 'A fresh floral and woody fragrance that lasts through the day. 50 ml bottle.'),
  ('Automatic Coffee Maker', 'Home & Kitchen', 3499, 4999, 14, '/products/coffee-maker.svg', '/products/coffee-maker-2.svg', '/products/coffee-maker-3.svg', 'Programmable drip coffee maker with a 1.2 litre carafe, reusable filter and keep-warm plate.'),
  ('Electric Kettle 1.5L', 'Home & Kitchen', 899, 1399, 60, '/products/kettle.svg', '/products/kettle-2.svg', '/products/kettle-3.svg', 'Fast-boil stainless steel kettle with auto shut-off and boil-dry protection.'),
  ('Wooden Study Table', 'Home & Kitchen', 5999, 8499, 6, '/products/study-table.svg', '/products/study-table-2.svg', '/products/study-table-3.svg', 'Sturdy engineered-wood study table with a spacious top, drawer and cable cut-out.'),
  ('LED Table Lamp', 'Home & Kitchen', 799, 1299, 55, '/products/table-lamp.svg', '/products/table-lamp-2.svg', '/products/table-lamp-3.svg', 'Dimmable LED desk lamp with three colour modes and a flexible neck, easy on the eyes.'),
  ('Cotton Bedsheet Set', 'Home & Kitchen', 1199, 1899, 33, '/products/bedsheet.svg', '/products/bedsheet-2.svg', '/products/bedsheet-3.svg', 'Double bedsheet with two pillow covers in soft, breathable 144 thread count cotton.'),
  ('Cushioned Accent Chair', 'Home & Kitchen', 6499, 8999, 0, '/products/home-kitchen-chair.png', '/products/home-kitchen-chair-2.png', '/products/home-kitchen-chair-3.png', 'Comfortable accent chair with a padded seat and solid wooden legs. Currently out of stock.'),
  ('Indoor Plant with Pot', 'Home & Kitchen', 399, 699, 70, '/products/plant.png', '/products/plant-2.png', '/products/plant-3.png', 'Low-maintenance indoor plant in a ceramic pot. Brightens any desk or shelf.');

INSERT INTO products (name, description, price, mrp, stock, seller_id, active, created_at, category_id)
SELECT s.name, s.description, s.price, s.mrp, s.stock, @seller_id, 1, NOW(),
       (SELECT MIN(c.id) FROM categories c WHERE c.name = s.category)
FROM seed_products s
WHERE @seller_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM products p WHERE p.seller_id = @seller_id AND p.name = s.name);

-- Main picture
INSERT INTO product_images (image_url, display_order, product_id)
SELECT s.image1, 0, p.id
FROM seed_products s
JOIN products p ON p.name = s.name AND p.seller_id = @seller_id
WHERE NOT EXISTS (SELECT 1 FROM product_images pi WHERE pi.product_id = p.id AND pi.display_order = 0);

-- Second and third pictures (so the zoom / gallery on the customer page can be tested)
INSERT INTO product_images (image_url, display_order, product_id)
SELECT s.image2, 1, p.id
FROM seed_products s
JOIN products p ON p.name = s.name AND p.seller_id = @seller_id
WHERE s.image2 IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM product_images pi WHERE pi.product_id = p.id AND pi.display_order = 1);

INSERT INTO product_images (image_url, display_order, product_id)
SELECT s.image3, 2, p.id
FROM seed_products s
JOIN products p ON p.name = s.name AND p.seller_id = @seller_id
WHERE s.image3 IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM product_images pi WHERE pi.product_id = p.id AND pi.display_order = 2);

DROP TEMPORARY TABLE seed_products;

-- Result: seller_id must not be NULL. If it is, the seller email is not registered as a SELLER yet.
SELECT @seller_id AS seller_id,
       (SELECT COUNT(*) FROM products WHERE seller_id = @seller_id) AS products_for_seller,
       (SELECT COUNT(*) FROM product_images pi JOIN products p ON p.id = pi.product_id
         WHERE p.seller_id = @seller_id) AS pictures_for_seller;
