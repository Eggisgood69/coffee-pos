ALTER TABLE products ADD COLUMN code VARCHAR(50);
ALTER TABLE products ADD CONSTRAINT uk_products_code UNIQUE (code);

-- 每賣出一份產品所消耗的原料
CREATE TABLE product_ingredients (
  id INT PRIMARY KEY AUTO_INCREMENT,
  product_id INT NOT NULL,
  goods_id INT NOT NULL,
  amount INT NOT NULL,
  CONSTRAINT uk_product_ingredients UNIQUE (product_id, goods_id),
  FOREIGN KEY (product_id) REFERENCES products (id),
  FOREIGN KEY (goods_id) REFERENCES goods (id)
);

-- request_id 由用戶端產生，同一筆訂單重送時不會重複成立
ALTER TABLE orders ADD COLUMN request_id VARCHAR(36);
ALTER TABLE orders ADD CONSTRAINT uk_orders_request_id UNIQUE (request_id);
-- 以 UTC 儲存
ALTER TABLE orders ADD COLUMN create_at DATETIME DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE orders MODIFY COLUMN total_price DECIMAL(10,2) NOT NULL;
CREATE INDEX idx_orders_create_at ON orders (create_at);

ALTER TABLE sales_record ADD COLUMN size VARCHAR(10);
ALTER TABLE sales_record ADD COLUMN temperature VARCHAR(10);
ALTER TABLE sales_record ADD COLUMN sugar_level VARCHAR(10);
ALTER TABLE sales_record ADD COLUMN ice_level VARCHAR(10);
