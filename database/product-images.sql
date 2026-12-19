-- Points the sample products at images that ship with the frontend
-- (frontend/public/products/*). Run once after the products exist:
--
--   docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD"' < database/product-images.sql
--
-- Products without a photo get a simple illustration (SVG). Anything unknown
-- gets a neutral "Image coming soon" picture. Safe to run more than once.
-- To use a real photo: put it in frontend/public/products/, then update the
-- row below (or upload through the seller console).

USE catalog_db;

UPDATE product_images pi
JOIN products p ON p.id = pi.product_id
SET pi.image_url = CASE p.name
    WHEN 'Sony Wireless Headphones' THEN '/products/headphones-black.png'
    WHEN 'Womens Printed Kurti'     THEN '/products/fashion-dress.png'
    WHEN 'Casual Sports Shoes'      THEN '/products/running-shoes.png'
    WHEN 'Leather Wallet'           THEN '/products/accessories-handbag.png'
    WHEN 'iPhone 16 128GB'          THEN '/products/phone-iphone.svg'
    WHEN 'Samsung Galaxy S25'       THEN '/products/phone-galaxy.svg'
    WHEN 'Dell Inspiron Laptop'     THEN '/products/laptop.svg'
    WHEN 'Wireless Mouse'           THEN '/products/mouse.svg'
    WHEN 'Mens Cotton Shirt'        THEN '/products/shirt.svg'
    WHEN 'Blue Denim Jeans'         THEN '/products/jeans.svg'
    WHEN 'Coffee Maker'             THEN '/products/coffee-maker.svg'
    WHEN 'Electric Kettle'          THEN '/products/kettle.svg'
    WHEN 'Study Table'              THEN '/products/study-table.svg'
    WHEN 'LED Table Lamp'           THEN '/products/table-lamp.svg'
    WHEN 'Cotton Bedsheet Set'      THEN '/products/bedsheet.svg'
    ELSE '/products/no-image.svg'
END
WHERE pi.image_url LIKE 'https://placehold.co/%'
   OR pi.image_url = '/products/no-image.svg';

SELECT p.id, p.name, pi.image_url
FROM products p LEFT JOIN product_images pi ON p.id = pi.product_id
ORDER BY p.id;
