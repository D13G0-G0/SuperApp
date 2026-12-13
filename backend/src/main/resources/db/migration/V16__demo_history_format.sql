-- El historial demo del conductor mostraba la ganancia sin separador de miles ($19500).
-- Se deja igual que el resto de la app ($19.500) y con la misma redacción que genera el código.
UPDATE history_events
SET title = 'Entregaste un domicilio',
    detail = 'Cafetera de goteo · ganancia $19.500'
WHERE reference = 'DELIVERY-DEMO-A' AND title = 'Entregaste una entrega';
