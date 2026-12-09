-- Demo data with fixed IDs so Inventory Service can seed matching stock.
INSERT INTO categories (id, name) VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Electronics'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Sports'),
    ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'Books');

INSERT INTO products (id, name, description, price, sku, category_id) VALUES
    ('11111111-1111-1111-1111-111111111111', 'Laptop Pro 14', 'Lightweight 14" laptop, 16GB RAM', 1299.99, 'ELEC-LAP-001', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa'),
    ('22222222-2222-2222-2222-222222222222', 'Smartphone X', '6.5" OLED smartphone, 128GB', 799.00, 'ELEC-PHN-001', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa'),
    ('33333333-3333-3333-3333-333333333333', 'Noise-Cancelling Headphones', 'Over-ear wireless headphones', 149.90, 'ELEC-HDP-001', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa'),
    ('44444444-4444-4444-4444-444444444444', 'Running Shoes', 'Cushioned road running shoes', 89.90, 'SPRT-SHO-001', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb'),
    ('55555555-5555-5555-5555-555555555555', 'Yoga Mat', 'Non-slip 6mm yoga mat', 24.50, 'SPRT-YOG-001', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb'),
    ('66666666-6666-6666-6666-666666666666', 'Clean Code', 'A Handbook of Agile Software Craftsmanship', 39.90, 'BOOK-CLN-001', 'cccccccc-cccc-cccc-cccc-cccccccccccc');
