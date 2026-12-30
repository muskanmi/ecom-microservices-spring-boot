-- Demo data for ONE seller account: a shop profile (approved) plus 45 products (3 pictures each) in 14 categories.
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

INSERT INTO categories (name, parent_id)
SELECT 'Groceries', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Groceries');

INSERT INTO categories (name, parent_id)
SELECT 'Books', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Books');

INSERT INTO categories (name, parent_id)
SELECT 'Toys & Games', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Toys & Games');

INSERT INTO categories (name, parent_id)
SELECT 'Sports', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Sports');

INSERT INTO categories (name, parent_id)
SELECT 'Jewellery', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Jewellery');

INSERT INTO categories (name, parent_id)
SELECT 'Health & Wellness', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Health & Wellness');

INSERT INTO categories (name, parent_id)
SELECT 'Automotive', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Automotive');

INSERT INTO categories (name, parent_id)
SELECT 'Pet Supplies', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Pet Supplies');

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
  ('Indoor Plant with Pot', 'Home & Kitchen', 399, 699, 70, '/products/plant.png', '/products/plant-2.png', '/products/plant-3.png', 'Low-maintenance indoor plant in a ceramic pot. Brightens any desk or shelf.'),
  ('Premium Basmati Rice 5kg', 'Groceries', 749, 999, 60, '/products/rice-basmati.svg', '/products/rice-basmati-2.svg', '/products/rice-basmati-3.svg', 'Aged long-grain basmati rice that cooks fluffy and aromatic. 5 kg family pack.'),
  ('Cold Pressed Olive Oil 1L', 'Groceries', 899, 1299, 35, '/products/olive-oil.svg', '/products/olive-oil-2.svg', '/products/olive-oil-3.svg', 'Extra virgin olive oil, cold pressed for a rich flavour. Ideal for salads and light cooking.'),
  ('Mixed Dry Fruits Pack 500g', 'Groceries', 649, 899, 45, '/products/dry-fruits.svg', '/products/dry-fruits-2.svg', '/products/dry-fruits-3.svg', 'Almonds, cashews, raisins and walnuts in one fresh, resealable pack.'),
  ('Learn Java the Easy Way', 'Books', 499, 799, 40, '/products/book-java.svg', '/products/book-java-2.svg', '/products/book-java-3.svg', 'Beginner friendly guide to Java with clear examples and practice exercises.'),
  ('The Quiet Mountain (Novel)', 'Books', 299, 449, 30, '/products/book-novel.svg', '/products/book-novel-2.svg', '/products/book-novel-3.svg', 'A heartfelt story of friendship and second chances set in the hills.'),
  ('Habits That Stick', 'Books', 349, 499, 50, '/products/book-habits.svg', '/products/book-habits-2.svg', '/products/book-habits-3.svg', 'Practical self-help book on building small routines that last.'),
  ('Colourful Building Blocks 120 pcs', 'Toys & Games', 899, 1399, 40, '/products/blocks.svg', '/products/blocks-2.svg', '/products/blocks-3.svg', 'Bright, child-safe blocks that build creativity and motor skills. Ages 3+.'),
  ('Remote Control Racing Car', 'Toys & Games', 1299, 1999, 22, '/products/rc-car.svg', '/products/rc-car-2.svg', '/products/rc-car-3.svg', 'Rechargeable RC car with a fast motor, sturdy wheels and a long-range remote.'),
  ('Soft Teddy Bear 60cm', 'Toys & Games', 799, 1299, 4, '/products/teddy-bear.svg', '/products/teddy-bear-2.svg', '/products/teddy-bear-3.svg', 'Super soft and huggable plush teddy bear. A perfect gift. Only a few left.'),
  ('Kashmir Willow Cricket Bat', 'Sports', 1899, 2799, 15, '/products/cricket-bat.svg', '/products/cricket-bat-2.svg', '/products/cricket-bat-3.svg', 'Well balanced Kashmir willow bat with a comfortable grip for tennis ball and practice.'),
  ('Anti-Slip Yoga Mat 6mm', 'Sports', 699, 1199, 70, '/products/yoga-mat.svg', '/products/yoga-mat-2.svg', '/products/yoga-mat-3.svg', 'Cushioned, anti-slip mat for yoga, stretching and home workouts.'),
  ('Size 5 Training Football', 'Sports', 799, 1299, 38, '/products/football.svg', '/products/football-2.svg', '/products/football-3.svg', 'Durable stitched football with good bounce for everyday play and practice.'),
  ('Gold Plated Necklace', 'Jewellery', 1499, 2499, 20, '/products/gold-necklace.svg', '/products/gold-necklace-2.svg', '/products/gold-necklace-3.svg', 'Elegant gold plated chain with a ruby coloured pendant for festive and daily wear.'),
  ('Silver Hoop Earrings', 'Jewellery', 799, 1399, 35, '/products/silver-earrings.svg', '/products/silver-earrings-2.svg', '/products/silver-earrings-3.svg', 'Lightweight sterling-look hoops that go with every outfit.'),
  ('Crystal Solitaire Ring', 'Jewellery', 999, 1799, 0, '/products/gem-ring.svg', '/products/gem-ring-2.svg', '/products/gem-ring-3.svg', 'Gold toned ring with a sparkling blue crystal. Currently out of stock.'),
  ('Vitamin C 1000mg Tablets', 'Health & Wellness', 399, 699, 90, '/products/vitamin-c.svg', '/products/vitamin-c-2.svg', '/products/vitamin-c-3.svg', 'Daily vitamin C tablets to support immunity. 60 tablet bottle.'),
  ('Digital Thermometer', 'Health & Wellness', 299, 499, 65, '/products/thermometer.svg', '/products/thermometer-2.svg', '/products/thermometer-3.svg', 'Fast, accurate digital thermometer with a clear display and beep alert.'),
  ('Whey Protein 1kg Chocolate', 'Health & Wellness', 2299, 3299, 18, '/products/protein.svg', '/products/protein-2.svg', '/products/protein-3.svg', 'Whey protein with 24 g protein per serving and a smooth chocolate taste.'),
  ('Portable Tyre Inflator', 'Automotive', 1799, 2799, 25, '/products/tyre-inflator.svg', '/products/tyre-inflator-2.svg', '/products/tyre-inflator-3.svg', 'Compact 12V air compressor with digital pressure display and auto shut-off.'),
  ('Car Dashboard Phone Holder', 'Automotive', 499, 899, 75, '/products/phone-holder.svg', '/products/phone-holder-2.svg', '/products/phone-holder-3.svg', 'Sturdy adjustable phone mount with a strong grip for dashboard or windshield.'),
  ('Full HD Dash Camera', 'Automotive', 3299, 4999, 12, '/products/dash-cam.svg', '/products/dash-cam-2.svg', '/products/dash-cam-3.svg', '1080p dash cam with night vision, loop recording and a wide angle lens.'),
  ('Dry Dog Food 3kg', 'Pet Supplies', 999, 1399, 40, '/products/dog-food.svg', '/products/dog-food-2.svg', '/products/dog-food-3.svg', 'Complete and balanced dry food for adult dogs with real chicken.'),
  ('Cat Scratching Post', 'Pet Supplies', 1199, 1799, 16, '/products/scratch-post.svg', '/products/scratch-post-2.svg', '/products/scratch-post-3.svg', 'Tall sisal scratching post with a stable base and a cosy top perch.'),
  ('Stainless Steel Pet Bowl', 'Pet Supplies', 349, 599, 3, '/products/pet-bowl.svg', '/products/pet-bowl-2.svg', '/products/pet-bowl-3.svg', 'Non-slip, easy-clean feeding bowl for dogs and cats. Limited stock.');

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
