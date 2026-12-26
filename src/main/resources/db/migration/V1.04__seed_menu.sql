-- 菜單、配方與初始庫存，數值沿用前端原本寫死的設定
INSERT INTO goods (name, amount, goods_unit) VALUES
  ('Milk', 10000, 'ml'),
  ('Coffee', 5000, 'g'),
  ('Sugar', 3000, 'g');

INSERT INTO products (code, name) VALUES
  ('espresso', '濃縮咖啡(Espresso)'),
  ('americano', '美式咖啡(Americano)'),
  ('latte', '拿鐵(Latte)'),
  ('cappuccino', '卡布奇諾(Cappuccino)'),
  ('black_tea', '紅茶(Black Tea)'),
  ('green_tea', '綠茶(Green Tea)'),
  ('blueberry_bagel', '藍莓貝果(Blueberry Bagel)');

INSERT INTO product_price (product_id, price) SELECT id, 80 FROM products WHERE code = 'espresso';
INSERT INTO product_price (product_id, price) SELECT id, 100 FROM products WHERE code = 'americano';
INSERT INTO product_price (product_id, price) SELECT id, 120 FROM products WHERE code = 'latte';
INSERT INTO product_price (product_id, price) SELECT id, 130 FROM products WHERE code = 'cappuccino';
INSERT INTO product_price (product_id, price) SELECT id, 30 FROM products WHERE code = 'black_tea';
INSERT INTO product_price (product_id, price) SELECT id, 30 FROM products WHERE code = 'green_tea';
INSERT INTO product_price (product_id, price) SELECT id, 80 FROM products WHERE code = 'blueberry_bagel';

-- MAX(id)：資料庫若已有同名原料，取上面剛新增的那一筆
INSERT INTO product_ingredients (product_id, goods_id, amount)
  SELECT id, (SELECT MAX(id) FROM goods WHERE name = 'Coffee'), 40
  FROM products WHERE code IN ('espresso', 'americano', 'latte', 'cappuccino');
INSERT INTO product_ingredients (product_id, goods_id, amount)
  SELECT id, (SELECT MAX(id) FROM goods WHERE name = 'Milk'), 200 FROM products WHERE code = 'latte';
INSERT INTO product_ingredients (product_id, goods_id, amount)
  SELECT id, (SELECT MAX(id) FROM goods WHERE name = 'Milk'), 150 FROM products WHERE code = 'cappuccino';
