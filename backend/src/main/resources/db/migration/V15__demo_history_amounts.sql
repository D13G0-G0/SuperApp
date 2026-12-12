-- Corrige los montos del historial de los datos demo (V14) para que sigan la misma regla del código
-- (IHistory): + = dinero que entró a la billetera, − = dinero que salió, NULL = no movió dinero.
--   * "Compraste ..." sale de la billetera del comprador → negativo (CheckoutService usa total.negate()).
--   * "Vendiste ..." todavía no le paga al vendedor (le pagan al confirmar la entrega) → NULL.
-- Sin esto, la pantalla de historial mostraba las compras demo como si hubiera entrado dinero.
UPDATE history_events
SET amount = -amount
WHERE type = 'PURCHASE' AND reference LIKE 'ORDER-DEMO-%' AND title LIKE 'Compraste %' AND amount > 0;

UPDATE history_events
SET amount = NULL
WHERE type = 'SALE' AND reference LIKE 'ORDER-DEMO-%' AND title LIKE 'Vendiste %';
