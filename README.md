# SuperApp

Ecosistema digital en una sola plataforma: una cuenta para **comprar, vender, pedir entregas y pagar**, con un historial compartido entre módulos.
Proyecto de **Ingeniería de Software I** (Universidad Nacional de Colombia), Increment 2 (versión final v1.0.0).

- **Backend:** Spring Boot 4.1 · Java 21 · Spring Security (BCrypt, sesión y CSRF) · JPA/Hibernate · H2 embebida (o PostgreSQL 16 con Docker) · Flyway
- **Vistas:** Thymeleaf generado en el servidor, pensado para celular desde 360 px
- **Arquitectura:** monolito modular por capas `Controller → Service → Repository`; los módulos solo se hablan por interfaces (`IWallet`, `ICatalog`, `IHistory`)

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
  `IdentityServiceTest`, `HistoryEventTest`, `PaymentServiceTest`, `OrderServicesTest`, `WalletServiceTest`.
- **Pruebas de las vistas** (MockMvc con la base de pruebas, usuario de sesión y token CSRF): permisos por rol, formularios con errores y flujos de punta a punta.

- **Prueba de 200 pagos simultáneos** (`ConcurrentCheckoutTests`): necesita **Docker** abierto, porque levanta un PostgreSQL 16 real con Testcontainers. Si no hay Docker, esa prueba se salta y las demás corren igual.
- **Cobertura (JaCoCo):** `verify` falla si un paquete de lógica de negocio (`domain` o `service`) baja del **80 %** de líneas o de ramas, o el proyecto del 80 % de líneas. El informe queda en `backend/target/site/jacoco/index.html`.

Cada pull request corre estas mismas pruebas en GitHub Actions (`.github/workflows/ci.yml`). Además, CI comprueba que `docker compose up` arranca y responde.

## Módulos

| Módulo | Qué hace | Estado |
|---|---|---|
| `identity` | Registro, inicio de sesión (BCrypt y sesión), roles, perfil y dirección de envío | ✅ Increment 1 + Increment 2 |
| `catalog` | Publicar, buscar, editar, eliminar (lógico si tiene pedidos), "mis publicaciones" | ✅ Increment 1 |
| `logistics` | Pedidos de entrega con conductor (pendiente → aceptado → recogido → entregado). **Costo según la ruta**: $3.000 + $800 por km sobre la cuadrícula de calles y carreras de Bogotá, mínimo $5.000 | ✅ Sprint 1 + Sprint 2 |
| `wallet` | Billetera con saldo, recarga simulada (patrones Strategy + Factory), movimientos inmutables y **panel financiero mensual** (ingresos, gastos y saldo) | ✅ Sprint 1 + Sprint 2 |
| `orders` | Carrito, pago atómico (un pedido por vendedor) y estados del pedido; el dinero queda retenido hasta la entrega | ✅ Increment 1 |
| `history` | Historial unificado de cada usuario, filtrable por tipo y fecha | ✅ Increment 1 |
| `shared` | Seguridad (`SecurityConfig`, `CurrentUser`), plantilla común de las vistas y páginas de error | ✅ |

### Seguridad
- Las contraseñas se guardan solo como hash **BCrypt (costo 10)**. Nadie puede registrarse como administrador.
- Inicio de sesión por formulario y **sesión HTTP**; al entrar, la sesión cambia de identificador.
- Todos los formularios llevan **token CSRF**; un POST sin token recibe 403.
- Las reglas por rol están en `backend/src/main/java/com/superapp/api/shared/security/SecurityConfig.java`.

### Pantallas

| Ruta | Quién |
|---|---|
| `/catalogo`, `/catalogo/{id}` | público (búsqueda por texto, categoría y precio) |
| `/login`, `/registro` | público |
| `/catalogo/publicar`, `/catalogo/mis-publicaciones`, `/catalogo/{id}/editar` | vendedor (solo sus publicaciones) |
| `/carrito`, `/pago`, `/compras` | cliente |
| `/ventas` | vendedor (solo sus ventas) |
| `/billetera`, `/billetera/recargar`, `/billetera/resumen` | cliente o vendedor |
| `/domicilios`, `/domicilios/nuevo` | cliente (la tarifa sale de la ruta) |
| `/domicilios/disponibles`, `/domicilios/mis-entregas` | conductor |
| `/historial` | cualquier usuario con sesión (solo su historial) |
| `/perfil` | cualquier usuario con sesión (datos y dirección de envío) |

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
        │   ├── identity/         # controller (vistas) · service · repository · domain · dto
        │   ├── catalog/
        │   ├── logistics/
        │   ├── wallet/
        │   ├── orders/
        │   ├── history/
        │   └── shared/           # security · web (plantilla común y errores) · exception
        ├── main/resources/
        │   ├── application.properties
        │   ├── db/migration/     # V1__…, V15__… (Flyway). A: V1–V9 · B: V10–V19
        │   ├── templates/        # vistas Thymeleaf, una carpeta por módulo
        │   └── static/           # css/app.css e imágenes
        └── test/                 # pruebas unitarias, de las vistas (MockMvc) y de concurrencia (Testcontainers)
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
| Claude Code (Anthropic) | Jesús Cáceres | `wallet`, `orders`, `history`, costo por ruta en `logistics`, perfil web, pruebas, README, documentos v2.0/v3.0 y diagramas UML | Generar y revisar código y pruebas a partir de los requisitos del documento, encontrar casos borde (200 pagos simultáneos, bordes de mes, direcciones de Bogotá) y redactar la documentación. Todo se revisó, se probó y se puede explicar en la defensa. |
| Claude (Anthropic) y Claude Code | Juan Basabe | Plan del Increment 1, `identity`, Flyway y Docker; vistas de domicilios e historial y sus pruebas | Revisar el código inicial, repartir el trabajo, apoyar la implementación de seguridad y persistencia, y generar y revisar las vistas de la parte C. |
| Claude (Anthropic, Claude Sonnet 5.5, chat web) | Diego Andres Rodriguez Cuaran | Capa web (Thymeleaf): `shared/web`, `shared/security` (`SecurityConfig`), `identity` (`AuthPageController`), `catalog` (`CatalogPageController`), plantillas `templates/`, `static/css`, `docs/guia-vistas-web.md` | Herramienta de apoyo para auditar el repositorio con los objetivos planteados en el Spring y para implementar y refinar la base web: layout con fragmentos parametrizados y navegación por rol, diseño mobile-first (desde 360 px), autenticación por sesión con `formLogin`, BCrypt y CSRF en una cadena de seguridad separada de la API JWT, vistas de login, registro (sin rol ADMIN) y catálogo (búsqueda, filtros, detalle, publicar, editar, eliminar, mis publicaciones), manejo de errores HTML con `@ControllerAdvice` e interceptor de modelo, y corrección de los `401/403` en JSON de la API. También se usó para interpretar fallos de `mvn test` y de CI (permiso de `mvnw`), orientar el flujo Git/Pull Request y la resolución de conflictos. El código generado se revisó, se ejecutó con la suite existente y en el navegador, y se integró y resolvió en la rama por el integrante, quien puede explicarlo en la defensa. |
| Gemini, modelo Nano Banana 3 (Google) | Diego Andres Rodriguez Cuaran | Identidad visual: logo de SuperApp Delivery (`static/images`, `favicon.ico`) | Generación del logo a partir de un prompt descriptivo. Luego se recortó y se exportó en variantes (completo, ícono y favicon) para integrarlo a la interfaz. |
| Claude (Anthropic) | Santiago Durán | Vistas de la parte B: carrito, pago, billetera, compras y ventas. `orders/controller` (`CartPageController`, `CheckoutPageController`, `OrderPageController`), `wallet/controller` (`WalletPageController`), plantillas `templates/orders` y `templates/wallet`, botón "Agregar al carrito" en `catalog/detail.html`, reglas web y de la API de billetera en `SecurityConfig`, enlaces por rol en `layout.html`, estilos en `static/css` y pruebas `OrderWalletViewsTests` | Herramienta de apoyo para generar y explicar las vistas web a partir de las indicaciones del Sprint: pantalla de carrito y de pago con los mensajes de error de saldo insuficiente y de publicación ya vendida, billetera (saldo, movimientos, recarga y resumen mensual), compras y ventas con cambio de estado (enviar, confirmar entrega, cancelar), y la solución para el vendedor puro, que ahora puede entrar a la billetera y a sus ventas. También se usó para generar las pruebas de las vistas, para aplicar el parche sobre mi rama y fusionarlo con los cambios de las partes A y C, y para entender y resolver errores de Git. El código generado se revisó, se integró en la rama y se ejecutó con la suite del proyecto (`./mvnw verify`)|
| _Por completar_ | Marita Urteaga| _Interfaz para celular, documento_ | _Cada integrante agrega aquí qué usó y para qué._ |

## Equipo

- Diego Andrés Rodríguez Cuaran
- Santiago Andrés Durán González
- Jesús David Cáceres Fonseca
- Juan Sebastián Basabe Hernández

Docente: Magda Lucía Mejía Torres · Ingeniería de Software I · UNAL
