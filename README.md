# SuperApp

Ecosistema digital en una sola plataforma: una cuenta para **comprar, vender, pedir entregas y pagar**, con un historial compartido entre módulos.
Proyecto de **Ingeniería de Software I** (Universidad Nacional de Colombia), Increment 2 (versión final v1.0.0).

- **Backend:** Spring Boot 4.1 · Java 21 · Spring Security (BCrypt + JWT) · JPA/Hibernate · H2 embebida (o PostgreSQL 16 con Docker) · Flyway
- **Frontend:** aplicación web para celular (`index.html`), servida por el mismo backend
- **Arquitectura:** monolito modular por capas `Controller → Service → Repository`, con DTOs

## Cómo correrlo (un solo comando)

Requisito: **Java 21**. No hace falta instalar ni configurar nada más.

```bash
git clone https://github.com/D13G0-G0/SuperApp.git
cd SuperApp/backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

Abre **http://localhost:8080**. La primera vez tarda unos minutos porque descarga las dependencias.

> Usa una base **H2 embebida** (archivo en `backend/data/`, modo PostgreSQL). Flyway crea las tablas y carga
> los datos de prueba solo. Para empezar de cero, borra `backend/data/`.
> Si no defines `JWT_SECRET`, la app genera uno aleatorio al arrancar (las sesiones se cierran al reiniciar).

### Con Docker y PostgreSQL 16 (opcional)

```bash
docker compose up --build       # desde la raíz del repositorio
```

Levanta PostgreSQL 16 (con healthcheck) y la app. Para borrar la base: `docker compose down -v`.
Las credenciales del `docker-compose.yml` son **únicamente de desarrollo**.

### Cuentas de prueba

Todas tienen la contraseña **`Demo1234`**.

| Rol | Correo | Qué puede hacer |
|---|---|---|
| Administrador | `admin@superapp.test` | Rutas `/api/admin/**` y ver cualquier usuario |
| Cliente | `cliente@superapp.test` | Buscar, pedir y pagar |
| Cliente + Vendedor | `vendedor@superapp.test` | Lo del cliente, y además publicar, editar y eliminar (tiene 6 publicaciones) |
| Conductor | `conductor@superapp.test` | Ver pedidos disponibles, aceptarlos y entregarlos |

**Cuentas con datos de demostración** (misma contraseña), para ver casos ya armados:

| Cuenta | Qué tiene |
|---|---|
| `andres@demo.superapp.test` (Cliente) | Compras entregada, enviada y cancelada con reembolso; billetera con noviembre y diciembre; domicilio entregado y uno pendiente con dirección no ubicable |
| `laura@demo.superapp.test` (Cliente + Vendedora) | Ventas con dinero cobrado y retenido, una publicación borrada, una compra pagada |
| `mateo@demo.superapp.test` (Vendedor) | 6 publicaciones, una venta pagada con el dinero retenido |
| `sofia@demo.superapp.test` (Cliente) | Domicilio aceptado (ruta de 10,1 km = $11.100) y uno pendiente con tarifa mínima |
| `daniela@demo.superapp.test` (Conductora) | Una entrega hecha (20,6 km = $19.500) y una en curso |
| `felipe@demo.superapp.test` (Cliente) | Sin dirección: la app no lo deja pedir domicilios hasta que la agregue |

También puedes crear una cuenta nueva desde la pantalla de inicio de sesión. Nadie puede registrarse como administrador.

## Correr las pruebas

Con **Java 21** instalado. Las pruebas usan H2 en modo PostgreSQL con las mismas migraciones:

```bash
cd backend
./mvnw test            # solo las pruebas       (Windows: mvnw.cmd test)
./mvnw verify          # pruebas + cobertura    (Windows: mvnw.cmd verify)
```

- **Pruebas unitarias de la lógica de negocio** (JUnit 5 + Mockito, sin Spring ni base de datos): `RouteFeeTest`,
  `DeliveryServiceTest`, `MonthlyStatementTest`, `WalletAccountTest`, `OrderStateMachineTest`, `ListingServiceTest`,
  `IdentityServiceTest`, `HistoryEventTest`, `PaymentServiceTest`.
- **Pruebas de API** (MockMvc con la base de pruebas): permisos 401/403 y flujos de punta a punta.

- **Prueba de 200 pagos simultáneos** (`ConcurrentCheckoutTests`): necesita **Docker** abierto, porque levanta un PostgreSQL 16 real con Testcontainers. Si no hay Docker, esa prueba se salta y las demás corren igual.
- **Cobertura (JaCoCo):** `verify` falla si un paquete de lógica de negocio (`domain` o `service`) baja del **80 %** de líneas o de ramas, o el proyecto del 80 % de líneas. El informe queda en `backend/target/site/jacoco/index.html`.

Cada pull request corre estas mismas pruebas en GitHub Actions (`.github/workflows/ci.yml`). Además, CI comprueba que `docker compose up` arranca y responde.

## Módulos

| Módulo | Qué hace | Estado |
|---|---|---|
| `identity` | Registro, inicio de sesión (BCrypt + JWT de 30 min), roles, perfil y dirección | ✅ Increment 1 |
| `catalog` | Publicar, buscar, editar, eliminar (lógico si tiene pedidos), "mis publicaciones" | ✅ Increment 1 |
| `logistics` | Pedidos de entrega con conductor (pendiente → aceptado → recogido → entregado). **Costo según la ruta**: $3.000 + $800 por km sobre la cuadrícula de calles y carreras de Bogotá, mínimo $5.000 | ✅ Sprint 1 + Sprint 2 |
| `wallet` | Billetera con saldo, recarga simulada (patrones Strategy + Factory), movimientos inmutables y **panel financiero mensual** (ingresos, gastos y saldo) | ✅ Sprint 1 + Sprint 2 |
| `orders` | Carrito, pago atómico (un pedido por vendedor) y estados del pedido; el dinero queda retenido hasta la entrega | ✅ Increment 1 |
| `history` | Historial unificado de cada usuario, filtrable por tipo y fecha | ✅ Increment 1 |
| `shared` | Seguridad (`SecurityConfig`, `CurrentUser`), errores en JSON, salud | ✅ |

### Seguridad
- Las contraseñas se guardan solo como hash **BCrypt (costo 10)**.
- `POST /api/auth/login` devuelve un **JWT que vence en 30 minutos**. Se envía en `Authorization: Bearer <token>`.
- Sin token, la API responde **401**; con un rol que no corresponde, **403**. Ambos en JSON: `{"error": "..."}`.
- Todas las reglas por rol están en `backend/src/main/java/com/superapp/api/shared/security/SecurityConfig.java`.
- El secreto del JWT llega por la variable de entorno `JWT_SECRET`; sin ella se genera uno aleatorio al arrancar. Nunca se suben claves reales.

### API principal

| Método y ruta | Quién |
|---|---|
| `POST /api/auth/register`, `POST /api/auth/login` | público |
| `GET /api/listings?keyword=&category=`, `GET /api/listings/{id}` | público |
| `POST /api/listings`, `PUT /api/listings/{id}`, `DELETE /api/listings/{id}`, `GET /api/listings/mine` | vendedor (solo sus publicaciones) |
| `GET /api/users/me`, `PATCH /api/users/me/shipping-address` | con sesión |
| `POST /api/deliveries`, `GET /api/deliveries/mine` | cliente (la tarifa sale de la ruta) |
| `PATCH /api/deliveries/{id}/status` | conductor asignado (aceptar, recoger, entregar) o cliente (cancelar) |
| `GET /api/deliveries/available`, `GET /api/deliveries/assigned` | conductor |
| `GET /api/wallet`, `POST /api/wallet/top-up`, `GET /api/wallet/monthly?month=AAAA-MM` | cliente |
| `GET /api/cart`, `POST /api/cart/items`, `DELETE /api/cart/items/{listingId}` | cliente |
| `POST /api/orders/checkout`, `GET /api/orders`, `PATCH /api/orders/{id}/status` | cliente (comprador) |
| `GET /api/sales`, `PATCH /api/sales/{id}/status` | vendedor (solo sus ventas) |
| `GET /api/history?type=&from=&to=` | con sesión (solo su historial) |
| `GET /api/health` | público |

## Estructura de carpetas

```
SuperApp/
├── docker-compose.yml            # opcional: PostgreSQL + app con docker compose up --build
├── .github/workflows/ci.yml      # pruebas en cada pull request
├── docs/                         # documento v2.0 (Increment 1) y v3.0 (entrega final)
└── backend/
    ├── Dockerfile                # build multi-stage (Maven → JRE)
    ├── pom.xml
    └── src/
        ├── main/java/com/superapp/api/
        │   ├── identity/         # controller · service · repository · domain · dto
        │   ├── catalog/
        │   ├── logistics/
        │   ├── wallet/
        │   ├── orders/
        │   ├── history/
        │   └── shared/           # security · exception · controller
        ├── main/resources/
        │   ├── application.properties
        │   ├── db/migration/     # V1__…, V13__… (Flyway). A: V1–V9 · B: V10–V19
        │   └── static/index.html # frontend para celular
        └── test/                 # pruebas unitarias, de API (MockMvc) y de concurrencia (Testcontainers)
```

## Cómo trabajamos con git
- Nadie sube cambios directo a `main`: siempre se crea una rama y un pull request, y otra persona lo aprueba.
- Commits pequeños y con mensaje claro (`feat:`, `fix:`, `test:`, `docs:`, `build:`).
- Una migración que ya está en `main` nunca se edita. Para cualquier cambio se crea una migración nueva.

## Uso de asistentes de IA

El curso permite usar IA si se declara aquí. Cada integrante responde por todo el código, también por el que
no escribió.

| Herramienta | Quién | Módulos o capas | Para qué |
|---|---|---|---|
| Claude Code (Anthropic) | Jesús Cáceres | `wallet`, `orders`, `history`, costo por ruta en `logistics`, pruebas, README y documentos v2.0/v3.0 | Generar y revisar código y pruebas a partir de los requisitos del documento, encontrar casos borde (200 pagos simultáneos, bordes de mes, direcciones de Bogotá) y redactar la documentación. Todo se revisó, se probó y se puede explicar en la defensa. |
| Claude (Anthropic) | Juan Basabe | Plan del Increment 1, `identity` (BCrypt + JWT), Flyway y Docker | Revisar el código inicial, repartir el trabajo y apoyar la implementación de seguridad y persistencia. |
| _Por completar_ | Diego Rodríguez, Marita Urteaga, Santiago Durán | _Interfaz para celular, documento_ | _Cada integrante agrega aquí qué usó y para qué._ |

## Equipo

- Diego Andrés Rodríguez Cuaran
- Santiago Andrés Durán González
- Jesús David Cáceres Fonseca
- Juan Sebastián Basabe Hernández
- Marita Paola Urteaga Cueva

Docente: Magda Lucía Mejía Torres · Ingeniería de Software I · UNAL
