-- Datos de demostración para el Increment 2 (además de las 4 cuentas de V2, que quedan intactas).
-- Cubren casos borde para la demo: compras en cada estado (PAID, SHIPPED, DELIVERED, CANCELLED con
-- reembolso), dinero retenido, publicaciones vendidas y borradas, domicilios con tarifa por ruta (corta,
-- larga, al sur, mínima por dirección desconocida), billeteras con meses distintos para el panel
-- financiero y un cliente sin dirección (no puede pedir domicilios).
-- Correos con el dominio reservado demo.superapp.test (no son reales). Contraseña de todas: Demo1234.
-- Los saldos cuadran: balance = suma de movimientos y balance_after sigue el orden de las fechas.

INSERT INTO users (full_name, email, shipping_address_line, shipping_city, shipping_state, shipping_postal_code, shipping_country, password_hash) VALUES
    ('Laura Restrepo', 'laura@demo.superapp.test',  'Calle 127 # 15-30',      'Bogotá', 'Bogotá', '110121', 'Colombia', '$2a$10$KMybQCxcrvI6wqYJ4.XcIORxyavfWRHyvyarx2CAXr0ufrIm76ufe'),
    ('Andrés Gómez',   'andres@demo.superapp.test', 'Calle 26 Sur # 68-15',   'Bogotá', 'Bogotá', '110831', 'Colombia', '$2a$10$KMybQCxcrvI6wqYJ4.XcIORxyavfWRHyvyarx2CAXr0ufrIm76ufe'),
    ('Sofía Martínez', 'sofia@demo.superapp.test',  'Carrera 15 # 85-20',     'Bogotá', 'Bogotá', '110221', 'Colombia', '$2a$10$KMybQCxcrvI6wqYJ4.XcIORxyavfWRHyvyarx2CAXr0ufrIm76ufe'),
    ('Mateo Rojas',    'mateo@demo.superapp.test',  'Carrera 30 # 1-50 Sur',  'Bogotá', 'Bogotá', '111611', 'Colombia', '$2a$10$KMybQCxcrvI6wqYJ4.XcIORxyavfWRHyvyarx2CAXr0ufrIm76ufe'),
    ('Daniela Torres', 'daniela@demo.superapp.test', NULL,                    NULL,     NULL,     NULL,     NULL,       '$2a$10$KMybQCxcrvI6wqYJ4.XcIORxyavfWRHyvyarx2CAXr0ufrIm76ufe'),
    ('Felipe Castro',  'felipe@demo.superapp.test', NULL,                     NULL,     NULL,     NULL,     NULL,       '$2a$10$KMybQCxcrvI6wqYJ4.XcIORxyavfWRHyvyarx2CAXr0ufrIm76ufe');

INSERT INTO user_roles (user_id, role)
SELECT id, 'CUSTOMER' FROM users WHERE email IN ('laura@demo.superapp.test', 'andres@demo.superapp.test',
                                                 'sofia@demo.superapp.test', 'felipe@demo.superapp.test');
INSERT INTO user_roles (user_id, role)
SELECT id, 'SELLER' FROM users WHERE email IN ('laura@demo.superapp.test', 'mateo@demo.superapp.test');
INSERT INTO user_roles (user_id, role)
SELECT id, 'DRIVER' FROM users WHERE email = 'daniela@demo.superapp.test';

-- Publicaciones de Laura y Mateo (más antiguas que las de V2). Dos ya vendidas, una borrada (lógico).
INSERT INTO listings (title, description, price, category, image_url, status, seller_id, created_at)
SELECT l.title, l.description, l.price, l.category, l.image_url, l.status, u.id, l.created_at
FROM users u
JOIN (VALUES
    ('laura@demo.superapp.test', 'Monitor 24 pulgadas', 'Monitor Full HD con cable HDMI, sin píxeles muertos.', 420000.00, 'Tecnología', 'https://picsum.photos/seed/superapp-monitor/600/400', 'PUBLISHED', TIMESTAMP '2026-11-02 09:00:00'),
    ('laura@demo.superapp.test', 'Silla de oficina', 'Silla ergonómica con apoyo lumbar y ruedas.', 250000.00, 'Hogar', 'https://picsum.photos/seed/superapp-silla/600/400', 'SOLD', TIMESTAMP '2026-11-03 10:30:00'),
    ('laura@demo.superapp.test', 'Calculadora científica', 'Casio fx-991, funciona perfecto.', 85000.00, 'Tecnología', 'https://picsum.photos/seed/superapp-calculadora/600/400', 'SOLD', TIMESTAMP '2026-11-20 15:00:00'),
    ('laura@demo.superapp.test', 'Mochila para portátil', 'Hasta 15,6 pulgadas, impermeable.', 70000.00, 'Ropa', 'https://picsum.photos/seed/superapp-mochila/600/400', 'PUBLISHED', TIMESTAMP '2026-11-21 08:00:00'),
    ('laura@demo.superapp.test', 'Cafetera de goteo', 'Para 12 tazas, con jarra de vidrio.', 110000.00, 'Hogar', 'https://picsum.photos/seed/superapp-cafetera/600/400', 'PUBLISHED', TIMESTAMP '2026-11-25 12:00:00'),
    ('laura@demo.superapp.test', 'Raqueta de tenis', 'Publicación retirada por la vendedora.', 150000.00, 'Deportes', 'https://picsum.photos/seed/superapp-raqueta/600/400', 'DELETED', TIMESTAMP '2026-11-04 11:00:00'),
    ('mateo@demo.superapp.test', 'Guitarra acústica', 'Con funda y afinador.', 380000.00, 'Música', 'https://picsum.photos/seed/superapp-guitarra/600/400', 'PUBLISHED', TIMESTAMP '2026-11-10 17:00:00'),
    ('mateo@demo.superapp.test', 'Balón de fútbol', 'Talla 5, cosido a mano.', 65000.00, 'Deportes', 'https://picsum.photos/seed/superapp-balon/600/400', 'PUBLISHED', TIMESTAMP '2026-11-12 09:30:00'),
    ('mateo@demo.superapp.test', 'Tenis para correr', 'Talla 41, usados dos veces.', 120000.00, 'Ropa', 'https://picsum.photos/seed/superapp-tenis/600/400', 'SOLD', TIMESTAMP '2026-11-15 14:00:00'),
    ('mateo@demo.superapp.test', 'Olla a presión', 'Seis litros, acero inoxidable.', 140000.00, 'Hogar', 'https://picsum.photos/seed/superapp-olla/600/400', 'PUBLISHED', TIMESTAMP '2026-11-18 10:00:00'),
    ('mateo@demo.superapp.test', 'Libro: Clean Code', 'Robert C. Martin, edición en español.', 95000.00, 'Libros', 'https://picsum.photos/seed/superapp-cleancode/600/400', 'PUBLISHED', TIMESTAMP '2026-11-19 16:45:00'),
    ('mateo@demo.superapp.test', 'Parlante Bluetooth', 'Resistente al agua, 12 horas de batería.', 160000.00, 'Tecnología', 'https://picsum.photos/seed/superapp-parlante/600/400', 'PUBLISHED', TIMESTAMP '2026-11-22 13:15:00')
) AS l(email, title, description, price, category, image_url, status, created_at) ON u.email = l.email;

-- Pedidos de compra
--  1. Andrés compra la silla a Laura: entregado (Laura recibió el dinero al confirmar la entrega).
--  2. Andrés compra la calculadora a Laura: enviado (el dinero sigue retenido).
--  3. Andrés compra la mochila a Laura y la cancela: reembolsado (la mochila vuelve a estar publicada).
--  4. Laura compra los tenis a Mateo: pagado (dinero retenido hasta la entrega).
INSERT INTO orders (buyer_id, seller_id, total, status, created_at, updated_at)
SELECT b.id, s.id, o.total, o.status, o.created_at, o.updated_at
FROM (VALUES
    ('andres@demo.superapp.test', 'laura@demo.superapp.test', 250000.00, 'DELIVERED', TIMESTAMP '2026-11-10 11:00:00', TIMESTAMP '2026-11-14 18:00:00'),
    ('andres@demo.superapp.test', 'laura@demo.superapp.test',  85000.00, 'SHIPPED',   TIMESTAMP '2026-12-02 09:00:00', TIMESTAMP '2026-12-03 10:00:00'),
    ('andres@demo.superapp.test', 'laura@demo.superapp.test',  70000.00, 'CANCELLED', TIMESTAMP '2026-12-03 15:00:00', TIMESTAMP '2026-12-04 08:00:00'),
    ('laura@demo.superapp.test',  'mateo@demo.superapp.test', 120000.00, 'PAID',      TIMESTAMP '2026-12-05 19:00:00', TIMESTAMP '2026-12-05 19:00:00')
) AS o(buyer, seller, total, status, created_at, updated_at)
JOIN users b ON b.email = o.buyer
JOIN users s ON s.email = o.seller;

INSERT INTO order_items (order_id, listing_id, title, price)
SELECT o.id, l.id, l.title, l.price
FROM (VALUES
    (TIMESTAMP '2026-11-10 11:00:00', 'Silla de oficina'),
    (TIMESTAMP '2026-12-02 09:00:00', 'Calculadora científica'),
    (TIMESTAMP '2026-12-03 15:00:00', 'Mochila para portátil'),
    (TIMESTAMP '2026-12-05 19:00:00', 'Tenis para correr')
) AS i(created_at, title)
JOIN orders o ON o.created_at = i.created_at
JOIN listings l ON l.title = i.title;

-- Billeteras. Andrés: 600.000 − 250.000 − 85.000 − 70.000 + 70.000 + 100.000 = 365.000.
-- Laura: 250.000 + 200.000 − 120.000 = 330.000. Mateo: 0 (lo de los tenis sigue retenido).
INSERT INTO wallet_accounts (user_id, balance, created_at)
SELECT u.id, w.balance, TIMESTAMP '2026-11-05 10:00:00'
FROM (VALUES
    ('andres@demo.superapp.test', 365000.00),
    ('laura@demo.superapp.test',  330000.00),
    ('mateo@demo.superapp.test',       0.00)
) AS w(email, balance)
JOIN users u ON u.email = w.email;

INSERT INTO wallet_movements (wallet_id, type, amount, balance_after, description, reference, created_at)
SELECT a.id, m.type, m.amount, m.balance_after, m.description, m.reference, m.created_at
FROM (VALUES
    ('andres@demo.superapp.test', 'TOP_UP',  600000.00, 600000.00, 'Recarga con tarjeta (Stripe)', 'SIM-STRIPE-DEMO-1', TIMESTAMP '2026-11-05 10:00:00'),
    ('andres@demo.superapp.test', 'PAYMENT', 250000.00, 350000.00, 'Compra: Silla de oficina',     'ORDER-DEMO-1',      TIMESTAMP '2026-11-10 11:00:00'),
    ('andres@demo.superapp.test', 'PAYMENT',  85000.00, 265000.00, 'Compra: Calculadora científica', 'ORDER-DEMO-2',    TIMESTAMP '2026-12-02 09:00:00'),
    ('andres@demo.superapp.test', 'PAYMENT',  70000.00, 195000.00, 'Compra: Mochila para portátil', 'ORDER-DEMO-3',     TIMESTAMP '2026-12-03 15:00:00'),
    ('andres@demo.superapp.test', 'REFUND',   70000.00, 265000.00, 'Reembolso: pedido cancelado',  'ORDER-DEMO-3',      TIMESTAMP '2026-12-04 08:00:00'),
    ('andres@demo.superapp.test', 'TOP_UP',  100000.00, 365000.00, 'Recarga con PayPal',           'SIM-PAYPAL-DEMO-2', TIMESTAMP '2026-12-06 12:00:00'),
    ('laura@demo.superapp.test',  'INCOME',  250000.00, 250000.00, 'Venta entregada: Silla de oficina', 'ORDER-DEMO-1',  TIMESTAMP '2026-11-14 18:00:00'),
    ('laura@demo.superapp.test',  'TOP_UP',  200000.00, 450000.00, 'Recarga con tarjeta (Stripe)', 'SIM-STRIPE-DEMO-3', TIMESTAMP '2026-12-01 08:30:00'),
    ('laura@demo.superapp.test',  'PAYMENT', 120000.00, 330000.00, 'Compra: Tenis para correr',    'ORDER-DEMO-4',      TIMESTAMP '2026-12-05 19:00:00')
) AS m(email, type, amount, balance_after, description, reference, created_at)
JOIN users u ON u.email = m.email
JOIN wallet_accounts a ON a.user_id = u.id;

-- Domicilios con tarifa por ruta (ver RouteFee): $3.000 + $800/km, redondeado a la centena, mínimo $5.000.
--  a. Laura (calle 127, cra 15) → Andrés (calle 26 Sur, cra 68): 153 + 53 cuadras = 20,6 km → $19.500, entregado.
--  b. Mateo (calle 1 Sur, cra 30) → Sofía (calle 85, cra 15): 86 + 15 = 101 cuadras = 10,1 km → $11.100, aceptado.
--  c. Pedido libre de Sofía, recoger en "Calle 72 # 10-20": 13 + 5 = 18 cuadras = 1,8 km → mínimo $5.000, pendiente.
--  d. Pedido libre de Andrés en "Centro comercial Plaza de las Américas": dirección no ubicable → mínimo, pendiente.
INSERT INTO delivery_orders (listing_id, title, description, pickup_address, customer_id, driver_id, status,
                             delivery_address, total, delivery_fee, distance_km, created_at)
SELECT l.id, d.title, d.description, d.pickup, c.id, dr.id, d.status, d.delivery, d.total, d.fee, d.km, d.created_at
FROM (VALUES
    ('Cafetera de goteo', 'Cafetera de goteo', 'Para 12 tazas, con jarra de vidrio.', 'Calle 127 # 15-30, Bogotá, Bogotá, Colombia', 'andres@demo.superapp.test', 'daniela@demo.superapp.test', 'DELIVERED', 'Calle 26 Sur # 68-15, Bogotá, Bogotá, Colombia', 110000.00, 19500.00, 20.60, TIMESTAMP '2026-11-26 10:00:00'),
    ('Olla a presión',    'Olla a presión',    'Seis litros, acero inoxidable.',      'Carrera 30 # 1-50 Sur, Bogotá, Bogotá, Colombia', 'sofia@demo.superapp.test', 'daniela@demo.superapp.test', 'ACCEPTED', 'Carrera 15 # 85-20, Bogotá, Bogotá, Colombia', 140000.00, 11100.00, 10.10, TIMESTAMP '2026-12-08 16:00:00'),
    (NULL,                'Medicamentos',      'Fórmula médica a nombre de Sofía.',   'Calle 72 # 10-20', 'sofia@demo.superapp.test', NULL, 'PENDING', 'Carrera 15 # 85-20, Bogotá, Bogotá, Colombia', 45000.00, 5000.00, 1.80, TIMESTAMP '2026-12-09 09:00:00'),
    (NULL,                'Regalo de cumpleaños', NULL,                               'Centro comercial Plaza de las Américas', 'andres@demo.superapp.test', NULL, 'PENDING', 'Calle 26 Sur # 68-15, Bogotá, Bogotá, Colombia', 60000.00, 5000.00, NULL, TIMESTAMP '2026-12-09 11:30:00')
) AS d(listing, title, description, pickup, customer, driver, status, delivery, total, fee, km, created_at)
JOIN users c ON c.email = d.customer
LEFT JOIN users dr ON dr.email = d.driver
LEFT JOIN listings l ON l.title = d.listing;

-- Historial (FR-08) de lo anterior, para que "Ver mi historial" y sus filtros tengan qué mostrar.
INSERT INTO history_events (user_id, type, title, detail, amount, reference, created_at)
SELECT u.id, h.type, h.title, h.detail, h.amount, h.reference, h.created_at
FROM (VALUES
    ('andres@demo.superapp.test', 'WALLET',   'Recarga con tarjeta (Stripe)', 'Saldo después de la recarga: $600.000', 600000.00, 'SIM-STRIPE-DEMO-1', TIMESTAMP '2026-11-05 10:00:00'),
    ('andres@demo.superapp.test', 'PURCHASE', 'Compraste Silla de oficina', 'Vendedora: Laura Restrepo', 250000.00, 'ORDER-DEMO-1', TIMESTAMP '2026-11-10 11:00:00'),
    ('laura@demo.superapp.test',  'SALE',     'Vendiste Silla de oficina', 'Comprador: Andrés Gómez', 250000.00, 'ORDER-DEMO-1', TIMESTAMP '2026-11-10 11:00:00'),
    ('andres@demo.superapp.test', 'PURCHASE', 'Recibiste tu pedido', 'Silla de oficina', NULL, 'ORDER-DEMO-1', TIMESTAMP '2026-11-14 18:00:00'),
    ('laura@demo.superapp.test',  'SALE',     'Te pagaron la venta entregada', 'Silla de oficina', 250000.00, 'ORDER-DEMO-1', TIMESTAMP '2026-11-14 18:00:00'),
    ('andres@demo.superapp.test', 'DELIVERY', 'Recibiste tu domicilio', 'Cafetera de goteo', NULL, 'DELIVERY-DEMO-A', TIMESTAMP '2026-11-26 15:00:00'),
    ('daniela@demo.superapp.test','DELIVERY', 'Entregaste una entrega', 'Cafetera de goteo · ganancia $19500', NULL, 'DELIVERY-DEMO-A', TIMESTAMP '2026-11-26 15:00:00'),
    ('laura@demo.superapp.test',  'WALLET',   'Recarga con tarjeta (Stripe)', 'Saldo después de la recarga: $450.000', 200000.00, 'SIM-STRIPE-DEMO-3', TIMESTAMP '2026-12-01 08:30:00'),
    ('andres@demo.superapp.test', 'PURCHASE', 'Compraste Calculadora científica', 'Vendedora: Laura Restrepo', 85000.00, 'ORDER-DEMO-2', TIMESTAMP '2026-12-02 09:00:00'),
    ('laura@demo.superapp.test',  'SALE',     'Vendiste Calculadora científica', 'Comprador: Andrés Gómez', 85000.00, 'ORDER-DEMO-2', TIMESTAMP '2026-12-02 09:00:00'),
    ('andres@demo.superapp.test', 'PURCHASE', 'Compraste Mochila para portátil', 'Vendedora: Laura Restrepo', 70000.00, 'ORDER-DEMO-3', TIMESTAMP '2026-12-03 15:00:00'),
    ('andres@demo.superapp.test', 'PURCHASE', 'Cancelaste tu pedido', 'Mochila para portátil · te devolvimos el dinero', 70000.00, 'ORDER-DEMO-3', TIMESTAMP '2026-12-04 08:00:00'),
    ('laura@demo.superapp.test',  'PURCHASE', 'Compraste Tenis para correr', 'Vendedor: Mateo Rojas', 120000.00, 'ORDER-DEMO-4', TIMESTAMP '2026-12-05 19:00:00'),
    ('mateo@demo.superapp.test',  'SALE',     'Vendiste Tenis para correr', 'Compradora: Laura Restrepo', 120000.00, 'ORDER-DEMO-4', TIMESTAMP '2026-12-05 19:00:00'),
    ('andres@demo.superapp.test', 'WALLET',   'Recarga con PayPal', 'Saldo después de la recarga: $365.000', 100000.00, 'SIM-PAYPAL-DEMO-2', TIMESTAMP '2026-12-06 12:00:00')
) AS h(email, type, title, detail, amount, reference, created_at)
JOIN users u ON u.email = h.email;
