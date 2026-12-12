-- Sprint 2: el costo del domicilio depende de la ruta. Se guarda la distancia con que se calculó.
-- Los pedidos anteriores quedan sin distancia (se cobraron con la tarifa fija de $5.000).
ALTER TABLE delivery_orders ADD COLUMN distance_km NUMERIC(6, 2);
ALTER TABLE delivery_orders ADD CONSTRAINT ck_delivery_orders_distance CHECK (distance_km IS NULL OR distance_km >= 0);
