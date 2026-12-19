-- Points the sample products at images that ship with the frontend
-- (frontend/public/products/*). Run once after the products exist:
--
--   docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD"' < database/product-images.sql
--
-- Products without a matching photo get a neutral "Image coming soon" picture.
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
    ELSE '/products/no-image.svg'
END
WHERE pi.image_url LIKE 'https://placehold.co/%';

SELECT p.id, p.name, pi.image_url
FROM products p LEFT JOIN product_images pi ON p.id = pi.product_id
ORDER BY p.id;
