# SuperApp: entrega final (documento v3.0)

**Ingeniería de Software I (2016701) · Universidad Nacional de Colombia · Docente: Magda Lucía Mejía Torres**
**Repositorio:** https://github.com/D13G0-G0/SuperApp (etiqueta `v1.0.0`) · **Entrega:** 13 de diciembre de 2026

Este documento cierra el proyecto. Sigue la plantilla oficial del Increment 2 (secciones 0 a 6) y continúa el
documento v2.0 del Increment 1 (`docs/increment-1-v2.0.md`).

---

## 0. Historial de revisiones y equipo

| Versión | Fecha | Autores | Cambios |
|---|---|---|---|
| 0.1 | 01/10/2026 | Diego Rodríguez, Marita Urteaga | Entregable 1: requisitos y arquitectura |
| 2.0 | 18/11/2026 | Jesús Cáceres (redacción), Juan Basabe (revisión) | Increment 1: Sprint 1 implementado |
| 3.0 | 13/12/2026 | Jesús Cáceres (redacción), equipo (revisión por PR) | Entrega final: Sprint 2, vistas Thymeleaf, arquitectura final con UML, matriz cerrada, guía y retrospectiva |

### Qué se agregó en el Sprint 2

- **Vistas Thymeleaf** para todo el sistema: catálogo, cuenta, carrito y pago, compras y ventas, billetera, domicilios, historial y perfil. El cliente en JavaScript (`static/index.html`) y la API REST interna se retiraron.
- **Seguridad por sesión:** inicio de sesión por formulario, sesión HTTP y token CSRF en cada formulario, en lugar del JWT del Increment 1.
- **Costo del domicilio según la ruta** (reemplaza los $5.000 fijos): $3.000 + $800 por km sobre la cuadrícula de calles y carreras de Bogotá, mínimo $5.000.
- **Panel financiero mensual (FR-09):** ingresos, gastos, resultado y saldo de cada mes, calculados con los movimientos de la billetera.
- **Arranque con un solo comando:** `./mvnw spring-boot:run` con H2 embebida, sin Docker ni variables.
- **Cobertura ≥ 80 %** exigida por `./mvnw verify`, con pruebas unitarias sin Spring ni base de datos.
- **Datos de demostración** (V14 a V16): 6 cuentas más con pedidos, billeteras, domicilios e historial en todos los estados.

### Equipo y roles

En el Increment 2 el trabajo se repartió en cuatro roles (A a D). El rol D (documentación, UML y README) lo
asumió Jesús, que ya había hecho la lógica del Sprint 2; Marita participó en el Entregable 1 y en la exposición
del video final.

| Integrante | Rol en el Increment 2 | Aportes principales |
|---|---|---|
| Diego Andrés Rodríguez Cuaran | A: base Thymeleaf, seguridad y catálogo | Base inicial del proyecto, plantilla común de las vistas, seguridad por sesión, catálogo web, logo y documento E1 |
| Santiago Andrés Durán González | B: carrito, pago, billetera y pedidos | Vistas de carrito, pago, compras, ventas, billetera y resumen mensual; documentación del Increment 1 |
| Juan Sebastián Basabe Hernández | C: domicilios, historial y pruebas | Vistas de domicilios e historial, pruebas de las vistas, arreglo de los datos demo; en el Increment 1: módulos, PostgreSQL + Flyway + Docker, seguridad, catálogo y CI |
| Marita Paola Urteaga Cueva | Exposición en el video | Documento E1 (requisitos y arquitectura) e interfaz para celular del Increment 1; su parte del video final |
| Jesús David Cáceres Fonseca | Lógica del Sprint 2 y D: documentación, UML y README | Billetera, carrito y pago atómico, historial, prueba de 200 pagos, costo por ruta, panel financiero, datos demo, cobertura, perfil web, documentos v2.0 y v3.0, guion y presentación del video |

**Versión final:** etiqueta `v1.0.0` sobre `main`, creada cuando todos los PR quedaron fusionados.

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

Los 10 requisitos Must y Should acordados están implementados de punta a punta en vistas Thymeleaf.

### Fuera de alcance (declarado)

- Panel de administración (FR-11) y notificaciones (FR-12). La cuenta de administrador existe, pero no tiene pantallas propias.
- Viajes de pasajeros: solo hay domicilios de paquetes.
- Pagos reales: Stripe, PayPal y cripto están **simulados** detrás de la interfaz `PaymentStrategy`.
- Distancia real por las vías: la ruta se mide en cuadras de la cuadrícula de Bogotá (100 m por cuadra).
- Caché Redis, nginx con TLS, prueba de carga, OWASP ZAP y la prueba SUS con usuarios.

---

## 2. Arquitectura final (as-built)

SuperApp es un **monolito modular**: un solo proyecto Spring Boot, un solo proceso y un solo artefacto. Las
pantallas se generan en el servidor con Thymeleaf; no hay cliente separado ni API REST entre capas.

### Diagrama de componentes (UML)

Cada módulo tiene las mismas cuatro capas. Las flechas punteadas son dependencias; las etiquetas `«interfaz»`
son las únicas puertas entre módulos.

```mermaid
flowchart TB
    NAV["«componente» Navegador<br/>HTML + CSS, sin JavaScript de negocio"]
    subgraph PRES["«capa» Presentación"]
        WEB["«componente» Controladores web @WebView<br/>CatalogPage, AuthPage, CartPage, CheckoutPage,<br/>OrderPage, WalletPage, DeliveryPage, HistoryPage, ProfilePage"]
        TPL["«componente» Plantillas Thymeleaf<br/>fragments/layout + una carpeta por módulo"]
        SEC["«componente» Spring Security<br/>formulario + sesión + CSRF, reglas por rol"]
    end
    subgraph APP["«capa» Servicios"]
        SVC["«componente» Servicios de aplicación<br/>AuthService, UserService, ListingService, CartService,<br/>CheckoutService, OrderService, WalletService,<br/>DeliveryService, HistoryService"]
        IFZ["«interfaz» IWallet · ICatalog · IHistory ·<br/>ListingReferences · CurrentUser"]
    end
    subgraph DOM["«capa» Dominio"]
        ENT["«componente» Entidades y reglas puras<br/>OrderStateMachine, RouteFee, MonthlyStatement,<br/>WalletAccount, Listing, DeliveryOrder, HistoryEvent"]
        PAY["«componente» PaymentStrategy + Factory<br/>Stripe, PayPal, Cripto (simulados)"]
    end
    subgraph PER["«capa» Persistencia"]
        REPO["«componente» Repositorios Spring Data JPA"]
        FLY["«componente» Flyway<br/>migraciones V1–V4 y V10–V16"]
    end
    DB[("«base de datos» H2 embebida o PostgreSQL 16")]
    NAV -->|HTTP: GET páginas, POST formularios| SEC
    SEC --> WEB
    WEB --> TPL
    WEB -.-> SVC
    SVC -.->|solo por interfaces| IFZ
    SVC -.-> ENT
    SVC -.-> PAY
    SVC -.-> REPO
    REPO -->|JDBC| DB
    FLY -->|JDBC| DB
    %% enlaces invisibles: apilan las capas en una columna para que se lea en A4
    IFZ ~~~ ENT
    ENT ~~~ PAY
    PAY ~~~ REPO
    REPO ~~~ FLY
```

| Módulo | Qué contiene | Expone a otros módulos |
|---|---|---|
| `identity` | Usuarios, roles, registro, inicio de sesión, perfil y dirección de envío | `CurrentUser` (usuario de la sesión) |
| `catalog` | Publicaciones, búsqueda y filtros | `ICatalog`, `ListingReferences` |
| `orders` | Carrito, pago atómico, compras, ventas y estados del pedido | — |
| `wallet` | Billetera, recargas simuladas, movimientos y resumen mensual | `IWallet` |
| `logistics` | Domicilios, costo por ruta y flujo del conductor | — |
| `history` | Historial unificado con filtros | `IHistory` |
| `shared` | Seguridad, plantilla común, páginas de error | — |

Ningún módulo usa los repositorios ni las tablas de otro. Por ejemplo, `CheckoutService` (orders) no toca
la tabla de billeteras: llama a `IWallet.debit(...)`, y la billetera decide si hay saldo.

### Diagrama de clases del dominio (UML)

```mermaid
classDiagram
    direction LR
    class User {
        Long id
        String fullName
        String email
        String passwordHash
        Set~Role~ roles
        String shippingAddressLine
        String shippingCity
    }
    class Listing {
        Long id
        String title
        BigDecimal price
        String category
        ListingStatus status
    }
    class Order {
        Long id
        Long buyerId
        Long sellerId
        OrderStatus status
        BigDecimal total
    }
    class OrderItem {
        Long listingId
        String title
        BigDecimal price
    }
    class WalletAccount {
        Long userId
        BigDecimal balance
        debit(amount)
        credit(amount)
    }
    class WalletMovement {
        MovementType type
        BigDecimal amount
        BigDecimal balanceAfter
        String reference
    }
    class DeliveryOrder {
        String pickupAddress
        String deliveryAddress
        DeliveryStatus status
        BigDecimal distanceKm
        BigDecimal total
    }
    class HistoryEvent {
        Long userId
        HistoryType type
        String title
        BigDecimal amount
    }
    class OrderStateMachine {
        <<regla pura>>
        check(from, to, party)
    }
    class RouteFee {
        <<regla pura>>
        quote(pickup, delivery) Quote
    }
    class MonthlyStatement {
        <<regla pura>>
        of(month, entries)
    }
    User "1" --> "*" Listing : vende
    Order "1" *-- "1..*" OrderItem
    OrderItem ..> Listing : listingId
    WalletAccount "1" *-- "*" WalletMovement
    DeliveryOrder "*" --> "1" User : cliente
    DeliveryOrder "*" --> "0..1" User : conductor
    Order ..> OrderStateMachine : valida transiciones
    DeliveryOrder ..> RouteFee : calcula la tarifa
    WalletMovement ..> MonthlyStatement : se resume en
```

### Diagrama de secuencia: pagar el carrito (UML)

Es el caso más delicado: varios compradores pueden pagar la misma publicación al mismo tiempo.

```mermaid
sequenceDiagram
    actor C as Comprador
    participant W as CheckoutPageController
    participant S as CheckoutService
    participant K as ICatalog
    participant B as IWallet
    participant H as IHistory
    C->>W: POST /pago (formulario con token CSRF)
    W->>S: checkout(compradorId, método)
    Note over S: una sola transacción
    S->>K: lockForPurchase(publicaciones)
    K-->>S: filas bloqueadas (SELECT … FOR UPDATE)
    alt alguna ya está vendida
        S-->>W: ListingUnavailableException
        W-->>C: "Ya se vendió: …" (nada se cobra)
    else todas disponibles
        S->>B: debit(compradorId, total)
        alt saldo insuficiente
            B-->>S: InsufficientBalanceException
            S-->>W: se deshace toda la transacción
            W-->>C: "Saldo insuficiente"
        else hay saldo
            S->>K: markSold(publicaciones)
            S->>H: record(compra y venta)
            S-->>W: un pedido por vendedor, estado PAID
            W-->>C: redirect /compras con el mensaje de éxito
        end
    end
```

### Máquinas de estado (UML)

```mermaid
stateDiagram-v2
    direction LR
    state "Pedido" as P {
        [*] --> PAID : pago aceptado
        PAID --> SHIPPED : vendedor lo envía
        PAID --> CANCELLED : comprador o vendedor cancela (reembolso)
        SHIPPED --> DELIVERED : comprador confirma (se le paga al vendedor)
        DELIVERED --> [*]
        CANCELLED --> [*]
    }
```

```mermaid
stateDiagram-v2
    direction LR
    state "Domicilio" as D {
        [*] --> PENDING : cliente lo pide (tarifa según la ruta)
        PENDING --> ACCEPTED : un conductor lo acepta
        PENDING --> CANCELLED : cliente cancela
        ACCEPTED --> PICKED_UP : conductor lo recoge
        PICKED_UP --> DELIVERED : conductor lo entrega
        DELIVERED --> [*]
        CANCELLED --> [*]
    }
```

### Diagrama de despliegue (UML)

```mermaid
flowchart LR
    subgraph DEV["«dispositivo» Celular o PC del usuario"]
        B["«artefacto» Navegador web<br/>(Chrome, Firefox, Edge)"]
    end
    subgraph SRV["«dispositivo» Servidor"]
        subgraph JVM["«entorno de ejecución» JVM Java 21"]
            APP["«artefacto» superapp-api.jar<br/>Spring Boot 4.1 + Tomcat embebido<br/>puerto 8080"]
            H2[("«base de datos» H2 embebida<br/>archivo backend/data")]
        end
    end
    subgraph DOCK["«entorno de ejecución» Docker (opcional)"]
        PG[("«base de datos» PostgreSQL 16<br/>contenedor db:5432")]
    end
    B -->|"HTTP sobre TCP :8080<br/>páginas HTML y formularios"| APP
    APP -->|"JDBC en el mismo proceso"| H2
    APP -.->|"JDBC sobre TCP :5432<br/>con docker compose"| PG
```

Por defecto todo corre en un solo proceso Java con H2. Con `docker compose up --build` la misma aplicación
usa PostgreSQL 16 en otro contenedor; las migraciones son las mismas para los dos motores.

### Decisiones y trade-offs

| Decisión | Alternativa | Por qué |
|---|---|---|
| Vistas Thymeleaf generadas en el servidor | Cliente en JavaScript con API REST | Lo exige la especificación del Increment 2. Además, una sola pila: cada pantalla es un controlador y una plantilla, y la seguridad se prueba con MockMvc. |
| Sesión HTTP con formulario y CSRF | JWT del Increment 1 | Con vistas del servidor la sesión es lo estándar; CSRF protege cada formulario que cambia datos. |
| H2 embebida por defecto, PostgreSQL con Docker | Solo PostgreSQL | El curso exige arrancar con un solo comando sin servidores externos. Las mismas migraciones corren en los dos motores (H2 en modo PostgreSQL) y la prueba de concurrencia usa PostgreSQL real. |
| Dinero retenido hasta la entrega | Pagar al vendedor al momento | Una cancelación no obliga a quitarle dinero al vendedor y protege al comprador. |
| Ruta en cuadras de la cuadrícula de Bogotá | API externa de mapas | Ninguna dependencia externa ni llaves, se prueba sin red y se puede explicar en la defensa. Para pasar a distancias reales basta un adaptador detrás de `RouteFee`. |
| Módulos que solo se hablan por interfaces | Servicios que usan los repositorios de otros | Cada integrante trabajó su módulo sin romper los demás, y las reglas se prueban con dobles de las interfaces. |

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
| V15 | Corrige el signo de los montos del historial demo (las compras restan, las ventas sin cobrar no suman) |
| V16 | Deja la ganancia del conductor del historial demo con separador de miles, como el resto de la app |

Los números se repartieron por rol (A: V1–V9, B: V10–V19) para que nunca chocaran dos migraciones.

### Transacciones ACID

- **Pago del carrito:** una sola transacción. Bloquea las publicaciones con `SELECT … FOR UPDATE`, cobra con
  `IWallet`, marca las publicaciones como vendidas y crea los pedidos. Si algo falla (saldo, publicación ya
  vendida), se deshace todo y no se cobra nada.
- **Saldo nunca negativo:** lo revisa `WalletAccount` y además la base con `CHECK balance >= 0`.
- **Movimientos inmutables:** la billetera solo agrega movimientos; el saldo de cada cuenta es la suma de sus movimientos.
- **Historial:** `IHistory.record` exige una transacción activa, así el evento se guarda junto con la operación o no se guarda.

### Diseño de los datos semilla

V14 agrega 6 cuentas (`@demo.superapp.test`) sin tocar las de V2, para que la demo muestre casos reales:

- 18 publicaciones en total en 6 categorías, entre publicadas, vendidas y una borrada.
- Pedidos en los cuatro estados (PAID, SHIPPED, DELIVERED, CANCELLED con reembolso) y dinero retenido.
- Billeteras con movimientos en noviembre y diciembre, para el panel financiero.
- Domicilios con ruta larga (20,6 km), ruta al sur (10,1 km), ruta corta (tarifa mínima) y dirección no ubicable.
- Un cliente sin dirección, al que la app no deja pedir domicilios hasta que la agrega en su perfil.

Las pruebas comprueban que todo cuadre: el saldo de cada billetera es la suma de sus movimientos y cada tarifa
sembrada coincide con `RouteFee`.

### Seguridad

| Control | Cómo se cumple | Evidencia |
|---|---|---|
| Contraseñas | Solo se guarda el hash **BCrypt de costo 10**. Nadie puede registrarse como administrador | `AuthPageTests`, `IdentityServiceTest` |
| Sesión | Inicio de sesión por formulario; la sesión cambia de identificador al entrar (contra fijación de sesión) | `AuthPageTests` |
| CSRF | Todos los formularios llevan el token; un POST sin token recibe 403 | Pruebas «sin CSRF = 403» de cada vista |
| RBAC | Cada ruta exige su rol en `SecurityConfig`: cliente (`/carrito`, `/pago`, `/compras`, `/domicilios`), vendedor (`/catalogo/publicar`, `/ventas`), conductor (`/domicilios/disponibles`, `/domicilios/mis-entregas`) | Pruebas de permisos de cada vista |
| Datos de otros | Cada servicio filtra por el usuario de la sesión: nadie ve ni cambia pedidos, ventas o domicilios ajenos | `CheckoutService`, `OrderService`, `DeliveryService` y sus pruebas |

### Requisitos no funcionales

| RNF | Cómo se cumple | Evidencia |
|---|---|---|
| Seguridad (BCrypt, RBAC) | Ver la tabla de seguridad | Pruebas de las vistas con usuario, rol y CSRF |
| Transacciones ACID | El pago es una sola transacción con bloqueo de fila | `ConcurrentCheckoutTests`: 200 pagos simultáneos sobre PostgreSQL 16 real, exactamente 1 éxito |
| Responsive ≥ 360 px | Diseño para celular primero: una columna, botones e inputs de al menos 44 px, textos de 16 px y tablas con desplazamiento propio | Revisión de cada pantalla a 360 px |
| Mantenibilidad | Módulos con interfaces públicas y cobertura exigida por el build | Informe de JaCoCo |

### Estrategia de pruebas

- **Unitarias de la lógica de negocio** (JUnit 5 + Mockito, sin Spring ni base de datos): `RouteFeeTest`, `DeliveryServiceTest`, `OrderStateMachineTest`, `ListingServiceTest`, `WalletAccountTest`, `IdentityServiceTest`, `MonthlyStatementTest`, `HistoryEventTest`, `PaymentServiceTest`, `OrderServicesTest` (carrito, pago y cancelación con los otros módulos como mocks) y `WalletServiceTest`.
- **De las vistas** (MockMvc con H2 y las mismas migraciones, con usuario de sesión y token CSRF): `CatalogPageTests`, `AuthPageTests`, `DeliveryPageTests`, `HistoryPageTests`, `OrderWalletViewsTests`, `ProfilePageTests` y `SuperappApiApplicationTests` (revisa que los datos semilla sean coherentes).
- **De concurrencia:** `ConcurrentCheckoutTests`, con Testcontainers y PostgreSQL 16. Necesita Docker; sin Docker se salta.
- **Total:** 139 pruebas en `./mvnw verify`: 138 en verde y 1 omitida (la de concurrencia, cuando no hay Docker).

### Cobertura

`./mvnw verify` **falla** si un paquete `domain` o `service` baja del 80 % de líneas o de ramas, o el proyecto
entero del 80 % de líneas.

| Paquete | Líneas | Ramas |
|---|---|---|
| `catalog.domain` | 100 % | — |
| `catalog.service` | 98,7 % | 90,9 % |
| `history.domain` | 100 % | 100 % |
| `history.service` | 100 % | 87,5 % |
| `identity.domain` | 100 % | — |
| `identity.service` | 100 % | 100 % |
| `logistics.domain` | 100 % | 94,4 % |
| `logistics.service` | 99,2 % | 90,9 % |
| `orders.domain` | 95,8 % | 87,5 % |
| `orders.service` | 100 % | 97,8 % |
| `wallet.domain` | 98,6 % | 96,0 % |
| `wallet.service` | 91,5 % | 83,3 % |
| **Proyecto completo** | **96,3 %** | **88,4 %** |

![Informe de JaCoCo](img/jacoco.png)

---

## 4. Matriz de trazabilidad cerrada

Todos los requisitos quedan cerrados: implementados y probados, o declarados fuera de alcance.

| ID | Requisito | Clases Java | Tablas / migración | Pantalla | Pruebas | Estado |
|---|---|---|---|---|---|---|
| FR-01 | Registro e inicio de sesión | `AuthPageController`, `AuthService`, `DatabaseUserDetailsService` | `users` (V1, V3) | `/login`, `/registro` | `AuthPageTests`, `IdentityServiceTest` | Cerrado |
| FR-02 | Roles y permisos | `SecurityConfig`, `CurrentUser`, `Role` | `user_roles` (V1) | Menú según el rol | Pruebas de permisos y CSRF de cada vista | Cerrado |
| FR-03 | Publicaciones | `CatalogPageController`, `ListingService`, `Listing` | `listings` (V1, V4) | `/catalogo/publicar`, `/catalogo/mis-publicaciones` | `CatalogPageTests`, `ListingServiceTest` | Cerrado |
| FR-04 | Búsqueda y filtros | `ListingService.search` | `listings` | `/catalogo` (texto, categoría, precio) | `CatalogPageTests`, `ListingServiceTest` | Cerrado |
| FR-05 | Carrito y pago | `CartService`, `CheckoutService`, `ICatalog`, `IWallet` | `cart_items`, `orders`, `order_items` (V11) | `/carrito`, `/pago` | `OrderWalletViewsTests`, `ConcurrentCheckoutTests` | Cerrado |
| FR-06 | Estados de pedidos y domicilios | `OrderStateMachine`, `OrderService`, `DeliveryService` | `orders`, `delivery_orders` | `/compras`, `/ventas`, `/domicilios/mis-entregas` | `OrderStateMachineTest`, `OrderWalletViewsTests`, `DeliveryServiceTest`, `DeliveryPageTests` | Cerrado |
| FR-07 | Billetera inmutable | `WalletAccount`, `WalletMovement`, `WalletService` | `wallet_accounts`, `wallet_movements` (V10) | `/billetera`, `/billetera/recargar` | `WalletAccountTest`, `OrderWalletViewsTests` | Cerrado |
| FR-08 | Historial unificado | `IHistory`, `HistoryService`, `HistoryEvent` | `history_events` (V12, V15, V16) | `/historial` | `HistoryPageTests`, `HistoryEventTest` | Cerrado |
| FR-09 | Panel financiero mensual | `MonthlyStatement`, `WalletService.monthly` | `wallet_movements` | `/billetera/resumen` | `MonthlyStatementTest`, `OrderWalletViewsTests` | Cerrado |
| FR-10 | Domicilios con costo por ruta | `DeliveryService`, `RouteFee`, `DeliveryOrder` | `delivery_orders` (V1, V13) | `/domicilios/nuevo`, `/domicilios/disponibles`, `/domicilios/mis-entregas` | `RouteFeeTest`, `DeliveryServiceTest`, `DeliveryPageTests` | Cerrado (sin viajes de pasajeros) |
| FR-11 | Panel de administración | — | — | — | — | Cerrado: fuera de alcance |
| FR-12 | Notificaciones | — | — | — | — | Cerrado: fuera de alcance |
| NFR-01 | Desempeño | Índices en V1, V10, V11, V12 | — | — | — | Cerrado: sin prueba de carga (fuera de alcance) |
| NFR-02 | Consistencia | `CheckoutService` (bloqueo de fila) | `CHECK balance >= 0` | — | `ConcurrentCheckoutTests` | Cerrado |
| NFR-03 | Copias de seguridad | — | — | — | — | Cerrado: fuera de alcance |
| NFR-04 | Seguridad | `SecurityConfig`, BCrypt, CSRF | `password_hash` (V3) | Todas | Pruebas de permisos y CSRF | Cerrado (TLS y ZAP fuera de alcance) |
| NFR-05 | Mantenibilidad | Interfaces entre módulos, JaCoCo | — | — | `./mvnw verify` (≥ 80 %) | Cerrado |
| NFR-06 | Usabilidad (360 px) | `static/css/app.css` | — | Todas | Revisión a 360 px | Cerrado (SUS fuera de alcance) |
| NFR-07 | Navegadores | Plantilla común `fragments/layout.html` | — | Todas | HTML y CSS estándar, sin JavaScript propio (el menú del celular es solo CSS); revisado en Chrome a 360 px y en escritorio | Cerrado |
| NFR-08 | Portabilidad | `application.properties` (H2), `docker-compose.yml` | — | — | `./mvnw spring-boot:run` desde una copia limpia; CI | Cerrado |

---

## 5. Guía de construcción, pruebas y ejecución

**Requisito:** Java 21. No hace falta instalar ni configurar nada más.

```bash
git clone https://github.com/D13G0-G0/SuperApp.git
cd SuperApp/backend
./mvnw spring-boot:run     # app en http://localhost:8080   (Windows: mvnw.cmd spring-boot:run)
./mvnw verify              # pruebas + cobertura
```

La primera vez tarda unos minutos porque descarga las dependencias. Para empezar con la base limpia se borra
`backend/data/`. Con Docker también funciona `docker compose up --build` desde la raíz (PostgreSQL 16).

### Cuentas de prueba (contraseña de todas: `Demo1234`)

| Rol | Correo |
|---|---|
| Cliente | `cliente@superapp.test` |
| Cliente + Vendedor | `vendedor@superapp.test` |
| Conductor | `conductor@superapp.test` |
| Cuentas con datos de demostración | `andres@`, `laura@`, `mateo@`, `sofia@`, `daniela@`, `felipe@` + `demo.superapp.test` |

### Recorrido para la demo

1. Entrar con `andres@demo.superapp.test` → **Billetera → Resumen del mes**: noviembre y diciembre con ingresos, gastos y saldo.
2. **Compras**: una compra en cada estado; la cancelada muestra el reembolso.
3. Entrar con `felipe@demo.superapp.test` → **Domicilios → Nuevo**: la app pide agregar la dirección primero, desde **Perfil**.
4. Entrar con `daniela@demo.superapp.test` → **Disponibles**: domicilios con su ganancia y los km de la ruta.
5. **Historial**: filtrar por tipo y por fechas.

### Uso de asistentes de IA

Es la misma tabla de la sección "Uso de asistentes de IA" del `README.md`.

---

## 6. Retrospectiva y lecciones aprendidas

### Trade-offs técnicos

- **Probar la concurrencia de verdad:** la prueba de 200 pagos mostró que, sin el bloqueo de fila, la misma publicación se vendía 10 veces. Una prueba sobre H2 no lo habría encontrado; por eso esa prueba usa PostgreSQL real.
- **Reglas en clases puras:** `OrderStateMachine`, `RouteFee` y `MonthlyStatement` no dependen de Spring. Se prueban en milisegundos y la cobertura del 80 % salió casi sola.
- **Interfaces entre módulos:** al pasar del cliente en JavaScript a Thymeleaf solo cambió la capa de presentación. Los servicios, el dominio y sus pruebas unitarias no se tocaron.
- **Un solo comando:** pasar de "Docker obligatorio" a H2 embebida costó poco porque las migraciones ya corrían en H2 para las pruebas.

### GitHub Flow y revisión de PR

- Cada parte entró por su rama y su PR, revisado y aprobado por otro integrante antes de fusionarse en `main`.
- Los PR dependientes se encadenaron (cada uno basado en el anterior) para no bloquearse mientras se revisaba.
- Se repartieron las carpetas y los números de migración por rol, y no hubo conflictos de migraciones.
- **Lo que mejoraríamos:** los PR del Sprint 1 se quedaron semanas sin fusionar y eso complicó el cierre. Además, la base Thymeleaf entró al tercer intento (#15, #17 y #20) porque los dos primeros subieron archivos viejos; fusionar pronto y en PR pequeños habría evitado las dos reversiones.

### Evolución futura

- Distancia real con un servicio de mapas detrás de un adaptador de `RouteFee`.
- Pagos reales (Stripe en modo prueba, PayPal sandbox) detrás de `PaymentStrategy`.
- Panel de administración, notificaciones y viajes de pasajeros.
- Despliegue con TLS, caché y prueba de carga.
