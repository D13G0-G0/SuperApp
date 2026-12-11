# SuperApp: entrega final (documento v3.0)

**Ingeniería de Software I (2016701) · Universidad Nacional de Colombia · Docente: Magda Lucía Mejía Torres**
**Repositorio:** https://github.com/D13G0-G0/SuperApp (etiqueta `v1.0.0`) · **Entrega:** 13 de diciembre de 2026

> **Borrador.** Lo marcado con **[Equipo]** lo tiene que completar o confirmar el equipo antes de exportar el PDF.

Este documento cierra el proyecto. Sigue la plantilla oficial del Increment 2 (secciones 0 a 6) y continúa el
documento v2.0 del Increment 1 (`docs/increment-1-v2.0.md`).

---

## 0. Historial de revisiones y equipo

| Versión | Fecha | Autores | Cambios |
|---|---|---|---|
| 0.1 | 01/10/2026 | Diego Rodríguez, Marita Urteaga | Entregable 1: requisitos y arquitectura |
| 2.0 | 18/11/2026 | Jesús Cáceres (redacción), Juan Basabe (revisión) | Increment 1: Sprint 1 implementado |
| 3.0 | 13/12/2026 | Jesús Cáceres (redacción), **[Equipo]** (revisión) | Entrega final: Sprint 2, arquitectura final, matriz cerrada, guía y retrospectiva |

### Qué se agregó en el Sprint 2

- **Costo del domicilio según la ruta** (reemplaza los $5.000 fijos): $3.000 + $800 por km sobre la cuadrícula de calles y carreras de Bogotá, mínimo $5.000.
- **Panel financiero mensual (FR-09):** ingresos, gastos, resultado y saldo de cada mes, calculados con los movimientos de la billetera.
- **Arranque con un solo comando:** `./mvnw spring-boot:run` con H2 embebida, sin Docker ni variables.
- **Cobertura ≥ 80 %** en la lógica de negocio, exigida por `./mvnw verify`, con pruebas unitarias sin Spring ni base de datos.
- **Datos de demostración** (V14): 6 cuentas más con pedidos, billeteras, domicilios e historial en todos los estados.

### Equipo y roles

| Integrante | Rol confirmado | Aportes principales |
|---|---|---|
| Diego Andrés Rodríguez Cuaran | **[Equipo]** | Base inicial del proyecto, interfaz para celular, documento E1 |
| Santiago Andrés Durán González | **[Equipo]** | Documentación |
| Jesús David Cáceres Fonseca | **[Equipo]** | Billetera, carrito y pago atómico, historial, prueba de 200 pagos, costo por ruta, panel financiero, pruebas y documentos v2.0/v3.0 |
| Juan Sebastián Basabe Hernández | **[Equipo]** | Limpieza y módulos, PostgreSQL + Flyway + Docker, seguridad (BCrypt + JWT), catálogo, CI |
| Marita Paola Urteaga Cueva | **[Equipo]** | Interfaz para celular, documento E1 |

**Estado de la versión final:** v1.0.0. **[Equipo]** confirmar cuando todos los PR estén fusionados en `main` y la etiqueta creada.

---

## 1. Resumen ejecutivo y alcance funcional final

### El problema

Hoy, quien quiere vender algo usado, comprarlo y que se lo lleven a la casa usa tres o cuatro aplicaciones
(un marketplace, un chat, una billetera y un servicio de domicilios) y coordina a mano el pago, el envío y la
confianza entre desconocidos. SuperApp junta todo en **una sola cuenta**: comprar, vender, pedir domicilios y
pagar con una billetera, con un historial común.

### Las decisiones que toma el software (lo que antes decidía una persona)

| Regla | Qué decide | Dónde |
|---|---|---|
| Venta única con bloqueo de fila | Entre muchos pagos simultáneos de la misma publicación, cuál gana (uno solo) y qué se le responde a los demás | `orders/service/CheckoutService` |
| Un pedido por vendedor | Cómo partir un carrito con productos de varios vendedores | `CheckoutService` |
| Dinero retenido | Cuándo se le paga al vendedor (al confirmar la entrega) y cuándo se le devuelve al comprador (al cancelar) | `orders/service/OrderService`, `IWallet` |
| Máquina de estados del pedido | Qué transición es válida y quién puede hacerla | `orders/domain/OrderStateMachine` |
| Máquina de estados del domicilio | Quién acepta, recoge, entrega o cancela, y en qué orden | `logistics/service/DeliveryService` |
| Costo por ruta | Cuánto gana el conductor según la distancia de recogida a entrega | `logistics/domain/RouteFee` |
| Saldo nunca negativo | Si un pago se acepta o se rechaza, y que todo se deshaga si falta dinero | `wallet/domain/WalletAccount` |
| Panel mensual | Ingresos, gastos y saldo de cada mes a partir de los movimientos | `wallet/domain/MonthlyStatement` |
| Validación cruzada de publicaciones | Que solo se publique lo completo y que no se borre de verdad lo que ya está en un pedido | `catalog/service/ListingService` |

### Estado final de los requisitos

| Prioridad | Requisito | Estado |
|---|---|---|
| Must | FR-01 Registro e inicio de sesión | ✅ Implementado |
| Must | FR-02 Roles y permisos | ✅ Implementado |
| Must | FR-03 Publicaciones | ✅ Implementado |
| Must | FR-04 Búsqueda y filtros | ✅ Implementado |
| Must | FR-05 Carrito y pago | ✅ Implementado |
| Must | FR-06 Estados de pedidos y domicilios | ✅ Implementado |
| Must | FR-07 Billetera con movimientos inmutables | ✅ Implementado |
| Must | FR-08 Historial unificado | ✅ Implementado |
| Should | FR-09 Panel financiero mensual | ✅ Implementado (Sprint 2) |
| Should | FR-10 Domicilios con conductor y costo por ruta | ✅ Implementado (Sprint 2). Los viajes de pasajeros quedan fuera de alcance |
| Could | FR-11 Panel de administración | ❌ Fuera de alcance (declarado) |
| Could | FR-12 Notificaciones en la aplicación | ❌ Fuera de alcance (declarado) |

### Fuera de alcance (declarado)

- Panel de administración (FR-11) y notificaciones (FR-12).
- Viajes de pasajeros: solo hay domicilios de paquetes.
- Pagos reales: Stripe, PayPal y cripto están **simulados** detrás de la interfaz `PaymentStrategy`.
- Distancia real por las vías: la ruta se mide en cuadras de la cuadrícula de Bogotá (100 m por cuadra).
- Caché Redis, nginx con TLS, prueba de carga, OWASP ZAP y la prueba SUS con usuarios.

---

## 2. Arquitectura final (as-built)

### Diagrama de componentes

```mermaid
flowchart TB
    subgraph Presentación
        UI[Cliente web para celular<br/>static/index.html]
        CTRL[Controllers + DTOs<br/>AuthController, ListingController, CartController,<br/>OrderController, SalesController, WalletController,<br/>DeliveryController, HistoryController]
    end
    subgraph "Aplicación / Servicio"
        SVC[AuthService, UserService, ListingService, CatalogFacade,<br/>CartService, CheckoutService, OrderService,<br/>WalletService, PaymentService, DeliveryService, HistoryService]
    end
    subgraph Dominio
        DOM[User, Listing, Order, OrderStateMachine,<br/>WalletAccount, WalletMovement, MonthlyStatement,<br/>DeliveryOrder, RouteFee, HistoryEvent]
    end
    subgraph Persistencia
        REPO[Repositorios Spring Data JPA]
        MIG[Migraciones Flyway V1–V14]
    end
    subgraph Adaptadores
        PAY[PaymentStrategy: Stripe, PayPal, Cripto<br/>simulados]
        SEC[Seguridad: SecurityConfig, TokenService JWT,<br/>CurrentUser]
    end
    UI -->|HTTP + JWT| CTRL
    CTRL --> SEC
    CTRL --> SVC
    SVC --> DOM
    SVC --> REPO
    SVC -->|IWallet, ICatalog, IHistory| SVC
    SVC --> PAY
    REPO --> MIG
```

Los módulos (`identity`, `catalog`, `orders`, `wallet`, `logistics`, `history`, `shared`) tienen todos las
mismas capas y solo se hablan por interfaces públicas (`IWallet`, `ICatalog`, `IHistory`, `ListingReferences`,
`CurrentUser`). El detalle está en el §2 del documento v2.0 y no cambió.

### Diagrama de despliegue

```mermaid
flowchart LR
    subgraph "Dispositivo del usuario"
        B[Navegador del celular o PC]
    end
    subgraph "Servidor (un proceso Java 21)"
        APP[superapp-api.jar<br/>Spring Boot + Tomcat embebido<br/>puerto 8080]
        H2[(H2 embebida<br/>archivo ./data)]
    end
    subgraph "Opcional: docker compose"
        PG[(PostgreSQL 16<br/>contenedor db:5432)]
    end
    B -->|HTTP| APP
    APP -->|JDBC en proceso| H2
    APP -.->|JDBC sobre TCP| PG
```

### Decisiones y trade-offs

| Decisión | Alternativa | Por qué |
|---|---|---|
| H2 embebida por defecto, PostgreSQL con Docker | Solo PostgreSQL | El curso exige arrancar con un solo comando sin servidores externos. Las mismas migraciones corren en los dos motores (H2 en modo PostgreSQL) y la prueba de concurrencia sigue usando PostgreSQL real. |
| Dinero retenido hasta la entrega | Pagar al vendedor al momento | Una cancelación no obliga a quitarle dinero al vendedor y protege al comprador |
| Ruta en cuadras de la cuadrícula de Bogotá | API externa de mapas | Ninguna dependencia externa ni llaves, se prueba sin red y se puede explicar en la defensa. Para pasar a distancias reales basta un adaptador detrás de `RouteFee`. |
| JWT sin sesión en el servidor | Sesión HTTP | Así quedó desde el Increment 1. Ver la nota de abajo. |
| Cliente web en HTML/JS servido por Spring Boot | Vistas Thymeleaf | **[Equipo] Ver nota.** |

> **Nota sobre la pila obligatoria.** La especificación del Increment 2 (sección 2, punto 2) exige vistas
> Thymeleaf y prohíbe las SPA separadas y las fronteras de API REST internas. SuperApp tiene un cliente web en
> HTML y JavaScript (`index.html`, servido por el mismo proceso) que consume una API REST con JWT. Eso viene
> del Entregable 1 y se declaró en el v2.0. **[Equipo]** decidir antes de la entrega si se migran las pantallas a
> Thymeleaf o si se presenta esta justificación: el producto sigue siendo un solo artefacto y un solo proceso,
> el cliente no se compila aparte y no hay microservicios.

### API externa

No hay ninguna API externa. Los proveedores de pago están simulados detrás de `PaymentStrategy` (patrones
Strategy + Factory), así que cambiarlos por los reales no tocaría la billetera.

---

## 3. Persistencia, seguridad y verificación de calidad

### Esquema de la base de datos

El esquema lo crea Flyway y Hibernate solo valida (`ddl-auto=validate`).

| Migración | Contenido |
|---|---|
| V1 | `users`, `user_roles`, `listings`, `delivery_orders`, con llaves foráneas y `CHECK` |
| V2 | 4 cuentas de prueba (una por rol) y 6 publicaciones |
| V3 | `password_hash` (BCrypt) |
| V4 | Estado `DELETED` para el borrado lógico |
| V10 | `wallet_accounts` (`CHECK balance >= 0`) y `wallet_movements` (inmutables) |
| V11 | `cart_items`, `orders` (`CHECK` de estado y comprador ≠ vendedor), `order_items` |
| V12 | `history_events` |
| V13 | `delivery_orders.distance_km` (costo por ruta) |
| V14 | Datos de demostración |

### Diseño de los datos semilla

V14 agrega 6 cuentas (`@demo.superapp.test`) sin tocar las de V2, para que la demo muestre casos reales:

- 18 publicaciones en total en 6 categorías, entre publicadas, vendidas y una borrada.
- Pedidos en los cuatro estados (PAID, SHIPPED, DELIVERED, CANCELLED con reembolso) y dinero retenido.
- Billeteras con movimientos en noviembre y diciembre, para el panel financiero.
- Domicilios con ruta larga (20,6 km), ruta al sur (10,1 km), ruta corta (tarifa mínima) y dirección no ubicable.
- Un cliente sin dirección, que la app no deja pedir domicilios.

Las pruebas comprueban que todo cuadre: el saldo de cada billetera es la suma de sus movimientos y cada tarifa
sembrada coincide con `RouteFee`.

### Requisitos no funcionales

| RNF | Cómo se cumple | Evidencia |
|---|---|---|
| Seguridad (BCrypt, RBAC) | Contraseñas solo como hash BCrypt de costo 10. JWT de 30 min. Reglas por rol en `SecurityConfig`: 401 sin token y 403 con rol equivocado | `AuthSecurityTests`, `IdentityServiceTest` y las pruebas 401/403 de cada módulo |
| Transacciones ACID | El pago es una sola transacción con `SELECT … FOR UPDATE`. El historial exige una transacción activa | `ConcurrentCheckoutTests`: 200 pagos simultáneos sobre PostgreSQL 16 real, exactamente 1 éxito |
| Responsive ≥ 360 px | Todas las pantallas se revisaron a 360 px sin scroll horizontal | **[Equipo]** agregar capturas a 360 px |
| Mantenibilidad | Módulos con interfaces públicas y cobertura exigida por el build | Informe de JaCoCo |

### Estrategia de pruebas

- **Unitarias de la lógica de negocio** (JUnit 5 + Mockito, sin Spring ni base de datos): `RouteFeeTest` (17), `DeliveryServiceTest` (12), `OrderStateMachineTest` (8), `ListingServiceTest` (9), `WalletAccountTest` (7), `IdentityServiceTest` (6), `MonthlyStatementTest` (5), `HistoryEventTest` (4), `PaymentServiceTest` (2).
- **De API** (MockMvc con H2 y las mismas migraciones): `CheckoutApiTests` (12), `WalletApiTests` (10), `HistoryApiTests` (8), `AuthSecurityTests` (7), `DeliveryHistoryTests` (3), `SuperappApiApplicationTests` (6).
- **De concurrencia:** `ConcurrentCheckoutTests` (1), con Testcontainers y PostgreSQL 16. Necesita Docker; sin Docker se salta.
- **Total:** 117 pruebas en `./mvnw verify`.

### Cobertura

`./mvnw verify` **falla** si un paquete `domain` o `service` baja del 80 % de líneas o de ramas, o el proyecto
entero del 80 % de líneas.

| Paquete (lógica de negocio) | Líneas | Ramas |
|---|---|---|
| catalog.domain / catalog.service | 100 % / 97,4 % | 100 % / 90,9 % |
| history.domain / history.service | 100 % / 100 % | 100 % / 93,8 % |
| identity.domain / identity.service | 100 % / 100 % | 100 % / 100 % |
| logistics.domain / logistics.service | 100 % / 100 % | 94,4 % / 92,2 % |
| orders.domain / orders.service | 95,8 % / 99,0 % | 87,5 % / 84,8 % |
| wallet.domain / wallet.service | 97,1 % / 97,9 % | 96,0 % / 83,3 % |
| **Total de la lógica de negocio** | **98,5 %** | **91,8 %** |

**[Equipo]** agregar una captura de `backend/target/site/jacoco/index.html`.

---

## 4. Matriz de trazabilidad cerrada

| ID | Requisito | Clases Java | Tablas / migración | Pantalla | Pruebas | Estado |
|---|---|---|---|---|---|---|
| FR-01 | Registro e inicio de sesión | `AuthController`, `AuthService`, `TokenService` | `users` (V1, V3) | Inicio de sesión / Crear cuenta | `AuthSecurityTests`, `IdentityServiceTest` | Cerrado |
| FR-02 | Roles y permisos | `SecurityConfig`, `CurrentUser`, `Role` | `user_roles` (V1) | Navegación por rol | `AuthSecurityTests` + 401/403 de cada módulo | Cerrado |
| FR-03 | Publicaciones | `ListingController`, `ListingService`, `Listing` | `listings` (V1, V4) | Vender, Mis publicaciones | `ListingServiceTest` | Cerrado |
| FR-04 | Búsqueda y filtros | `ListingService.search` | `listings` | Inicio (búsqueda, categoría, precio) | `ListingServiceTest` | Cerrado |
| FR-05 | Carrito y pago | `CartService`, `CheckoutService`, `ICatalog`, `IWallet` | `cart_items`, `orders`, `order_items` (V11) | Pedidos → Carrito | `CheckoutApiTests`, `ConcurrentCheckoutTests` | Cerrado |
| FR-06 | Estados de pedidos y domicilios | `OrderStateMachine`, `OrderService`, `DeliveryService` | `orders`, `delivery_orders` | Compras, Ventas, Mis entregas | `OrderStateMachineTest`, `CheckoutApiTests`, `DeliveryServiceTest` | Cerrado |
| FR-07 | Billetera inmutable | `WalletAccount`, `WalletMovement`, `WalletService` | `wallet_accounts`, `wallet_movements` (V10) | Billetera | `WalletAccountTest`, `WalletApiTests` | Cerrado |
| FR-08 | Historial unificado | `IHistory`, `HistoryService`, `HistoryEvent` | `history_events` (V12) | Perfil → Ver mi historial | `HistoryApiTests`, `HistoryEventTest`, `DeliveryHistoryTests` | Cerrado |
| FR-09 | Panel financiero mensual | `MonthlyStatement`, `WalletService.monthly`, `WalletController` | `wallet_movements` | Billetera → Resumen del mes | `MonthlyStatementTest`, `WalletApiTests` | Cerrado |
| FR-10 | Domicilios con costo por ruta | `DeliveryService`, `RouteFee`, `DeliveryOrder` | `delivery_orders` (V1, V13) | Crear pedido, Disponibles, Mis entregas | `RouteFeeTest`, `DeliveryServiceTest`, `DeliveryHistoryTests` | Cerrado (sin viajes de pasajeros) |
| FR-11 | Panel de administración | — | — | — | — | Cerrado: fuera de alcance |
| FR-12 | Notificaciones | — | — | — | — | Cerrado: fuera de alcance |
| NFR-01 | Desempeño | Índices en V1, V10, V11, V12 | — | — | — | Cerrado: sin prueba de carga (fuera de alcance) |
| NFR-02 | Consistencia | `CheckoutService` (bloqueo de fila) | `CHECK balance >= 0` | — | `ConcurrentCheckoutTests` | Cerrado |
| NFR-03 | Copias de seguridad | — | — | — | — | Cerrado: fuera de alcance |
| NFR-04 | Seguridad | `SecurityConfig`, BCrypt, JWT | `password_hash` (V3) | — | Pruebas 401/403 | Cerrado (TLS y ZAP fuera de alcance) |
| NFR-05 | Mantenibilidad | Interfaces entre módulos, JaCoCo | — | — | `./mvnw verify` (≥ 80 %) | Cerrado |
| NFR-06 | Usabilidad (360 px) | — | — | Todas | Revisión a 360 px | Cerrado (SUS fuera de alcance) |
| NFR-07 | Navegadores | — | — | Todas | Probado en Chrome | Cerrado: **[Equipo]** probar en Firefox y Edge |
| NFR-08 | Portabilidad | `application.properties` (H2), `docker-compose.yml` | — | — | `./mvnw spring-boot:run` desde una copia limpia; CI | Cerrado |

---

## 5. Guía de construcción, pruebas y ejecución

**Requisito:** Java 21.

```bash
git clone https://github.com/D13G0-G0/SuperApp.git
cd SuperApp/backend
./mvnw test                # pruebas
./mvnw spring-boot:run     # app en http://localhost:8080
```

En Windows se usa `mvnw.cmd`. Con Docker también funciona `docker compose up --build` desde la raíz (PostgreSQL 16).

### Cuentas de prueba (contraseña de todas: `Demo1234`)

| Rol | Correo |
|---|---|
| Administrador | `admin@superapp.test` |
| Cliente | `cliente@superapp.test` |
| Cliente + Vendedor | `vendedor@superapp.test` |
| Conductor | `conductor@superapp.test` |
| Cuentas con datos de demostración | `andres@`, `laura@`, `mateo@`, `sofia@`, `daniela@`, `felipe@` + `demo.superapp.test` |

### Recorrido para la demo

1. Entrar con `andres@demo.superapp.test` → **Billetera → Resumen del mes**: noviembre y diciembre con ingresos, gastos y saldo.
2. **Pedidos → Compras**: una compra en cada estado; la cancelada muestra el reembolso.
3. Entrar con `daniela@demo.superapp.test` → **Disponibles**: domicilios con su ganancia y los km de la ruta.
4. Con `cliente@superapp.test`: recargar, comprar un producto del vendedor, pedir el domicilio y ver la tarifa de 5 km = $7.000.
5. **Perfil → Ver mi historial**: filtrar por tipo y fecha.

### Uso de asistentes de IA

Es la misma tabla de la sección "Uso de asistentes de IA" del `README.md`. **[Equipo]** cada integrante completa su fila.

---

## 6. Retrospectiva y lecciones aprendidas

### Trade-offs técnicos

- **Probar la concurrencia de verdad:** la prueba de 200 pagos mostró que, sin el bloqueo de fila, la misma publicación se vendía 10 veces. Una prueba sobre H2 no lo habría encontrado; por eso esa prueba usa PostgreSQL real.
- **Reglas en clases puras:** `OrderStateMachine`, `RouteFee` y `MonthlyStatement` no dependen de Spring. Se prueban en milisegundos y la cobertura del 80 % salió casi sola.
- **Un solo comando:** pasar de "Docker obligatorio" a H2 embebida costó poco porque las migraciones ya corrían en H2 para las pruebas.
- **Deuda:** el cliente web en JavaScript frente a la exigencia de Thymeleaf (ver §2).

### GitHub Flow y revisión de PR

- Cada parte entró por su rama y su PR, en cadena (cada PR basado en el anterior) para no bloquearse mientras se revisaba.
- Se repartieron las carpetas y los números de migración (A: V1–V9, B: V10–V19) y no hubo conflictos.
- **[Equipo]** lo que mejoraríamos: los PR del Sprint 1 se quedaron sin fusionar mucho tiempo y eso complicó el cierre.

### Evolución futura

- Distancia real con un servicio de mapas detrás de un adaptador de `RouteFee`.
- Pagos reales (Stripe en modo prueba, PayPal sandbox) detrás de `PaymentStrategy`.
- Panel de administración, notificaciones y viajes de pasajeros.
- Despliegue con TLS, caché y prueba de carga.

**[Equipo]** agregar la reflexión de cada integrante (2–3 líneas).
