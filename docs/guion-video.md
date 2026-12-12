# Guion del video de la entrega final

**Duración máxima: 15 minutos** (este guion suma 14). Hablan los cinco. Cada quien muestra la parte que construyó.

> Los nombres de las pantallas pueden cambiar con Thymeleaf. Antes de grabar, hagan un ensayo completo con
> la versión final y ajusten aquí lo que no coincida.

## Cómo se graba

- **Juan graba y edita todo desde su Mac**: maneja la app, la terminal y los clics en pantalla.
- Los demás **solo hablan** su parte. Se hace en una llamada (Meet o Discord) mientras Juan graba la pantalla con el audio de la llamada, o cada uno manda su audio y Juan lo pone encima.
- Con la cámara encendida en una esquina se ve que hablan los cinco, que es lo que pide la rúbrica.
- Cuando alguien diga "mostrar…" en este guion, es una indicación para Juan.

## Antes de grabar (Juan)

- [ ] Arrancar desde cero, para que los datos de prueba estén limpios: borrar `backend/data/` y correr `./mvnw spring-boot:run`.
- [ ] Contraseña de todas las cuentas: `Demo1234`.
- [ ] Ventana del navegador a 360 px de ancho (modo celular de DevTools) para todas las pantallas.
- [ ] Dos navegadores, o uno normal y otro en incógnito, para la escena de "ya vendida".
- [ ] Una terminal abierta en `backend/` para la parte de pruebas.
- [ ] Grabar cada parte por separado (QuickTime u OBS en la Mac) y unirlas al final. Si algo sale mal, se repite solo esa parte.

### Cuentas que se usan

| Cuenta | Qué tiene |
|---|---|
| `andres@demo.superapp.test` | Cliente con saldo de $365.000, una compra en cada estado y un domicilio pendiente con dirección no ubicable |
| `laura@demo.superapp.test` | Vendedora y clienta, con ventas y movimientos en noviembre y diciembre |
| `mateo@demo.superapp.test` | **Solo vendedor**, sin rol de cliente |
| `daniela@demo.superapp.test` | Conductora |
| `felipe@demo.superapp.test` | Cliente **sin dirección** y **sin saldo** |
| `cliente@superapp.test` | Cliente sin compras, para hacer una compra desde cero |

---

## 1. Presentación (Jesús · 1 min) · 0:00–1:00

- "Somos [nombres]. SuperApp junta en una sola cuenta comprar, vender, pedir domicilios y pagar con una billetera."
- El problema: hoy eso necesita tres o cuatro aplicaciones y coordinar a mano el pago y el envío.
- Lo que se va a ver: el recorrido completo y los casos en que el sistema dice que no.

## 2. Cómo está construido (Jesús · 1:30) · 1:00–2:30

- Diagrama de componentes del documento: un solo proceso con Spring Boot. Capas: vistas Thymeleaf, servicios, dominio y persistencia con JPA.
- Los módulos (cuenta, catálogo, pedidos, billetera, domicilios, historial) solo se hablan por interfaces (`IWallet`, `ICatalog`, `IHistory`). Por eso cada uno pudo trabajar su parte sin romper la de los demás.
- La app arranca con un solo comando (`./mvnw spring-boot:run`), sin Docker ni variables de entorno: usa una base H2 embebida y Flyway crea las tablas y carga los datos de prueba (V1–V14). Basta con decirlo mostrando el README; la app ya está corriendo desde antes de grabar.
- Seguridad: contraseñas con BCrypt, permisos por rol (cliente, vendedor, conductor) y una transacción por cada pago.

## 3. Cuenta y catálogo (Diego · 2 min) · 2:30–4:30

- Registro de una cuenta nueva y luego inicio de sesión.
- Catálogo: buscar "monitor", filtrar por categoría y por precio. **Caso borde:** precio mínimo mayor que el máximo muestra un mensaje.
- Con `laura@`: publicar un producto, editarlo, ver "Mis publicaciones" y la publicación marcada "Vendido".

## 4. Carrito, pago y billetera (Santiago · 3 min) · 4:30–7:30

- Con `cliente@superapp.test`: recargar $200.000 y agregar dos productos de vendedores distintos al carrito.
- Pagar. Explicar que se crea **un pedido por vendedor** y que el dinero queda **retenido** hasta la entrega.
- **Caso borde: saldo insuficiente.** Con `felipe@`, que no tiene saldo, intentar pagar: lo rechaza y no se cobra nada.
- **Caso borde: publicación ya vendida.** Dos sesiones con el mismo producto en el carrito: el primero paga y al segundo le sale "ya vendida".
- **Caso borde: transición no válida.** Con `andres@`, la compra ya entregada (la silla) no se puede cancelar. La compra cancelada (la mochila) muestra el reembolso.
- Billetera de `laura@`: movimientos y **Resumen del mes**. Pasar de diciembre a noviembre para ver ingresos, gastos y saldo de cada mes.
- Vendedor sin rol de cliente: con `mateo@`, mostrar que también ve su billetera (lo arregló B).

## 5. Domicilios e historial (Juan · 2:30) · 7:30–10:00

- Con `andres@`: pedir un domicilio. La tarifa sale **según la ruta**: $3.000 + $800 por km, mínimo $5.000.
- **Caso borde: dirección no ubicable.** El pedido a "Centro comercial Plaza de las Américas" cobra la tarifa mínima.
- **Caso borde: cliente sin dirección.** Con `felipe@`, la app no lo deja pedir domicilio hasta que guarde su dirección.
- Con `daniela@` (conductora): en "Disponibles" se ven la ganancia y los km. Aceptar, recoger y entregar.
- Historial de `andres@`: compras, pagos y domicilios en un solo lugar, con filtro por tipo y por fecha.

## 6. Calidad y pruebas (Juan · 2:30) · 10:00–12:30

- En la terminal: `./mvnw verify`. Mientras corre, explicar las pruebas unitarias de la lógica de negocio con JUnit y Mockito, sin Spring ni base de datos (`RouteFee`, `OrderStateMachine`, `MonthlyStatement`).
- Abrir `target/site/jacoco/index.html`: más del 80 % de cobertura, y el build **falla** si baja de ahí.
- La prueba de 200 pagos simultáneos sobre la misma publicación: sin bloqueo de fila se vendía 10 veces; con `SELECT … FOR UPDATE` se vende exactamente una.
- GitHub: un PR por funcionalidad, aprobado por otro integrante, y la CI corre en cada PR.

## 7. Documentación y cierre (Marita · 1:30) · 12:30–14:00

- Documento v3.0: diagrama de despliegue y matriz de trazabilidad, con cada requisito ligado a su clase, tabla, plantilla y prueba.
- Lo que quedó por fuera y por qué: panel de administración, notificaciones y viajes de pasajeros.
- Qué aprendimos (una frase de cada uno o una general) y despedida.

---

## Si algo no se puede mostrar en pantalla

- **Transición no válida:** si la vista no muestra el botón, mostrar `OrderStateMachineTest` en verde y explicar que el servidor lo rechaza aunque alguien mande la petición a mano.
- **Ya vendida:** si con dos sesiones no se alcanza a mostrar, usar la prueba de 200 pagos (sección 6).
