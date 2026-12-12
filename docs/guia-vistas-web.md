# Guía rápida para crear vistas web (B y C)

La base web ya está lista. Todo está pensado **primero para celular (desde 360 px)**.

## 1. Controlador
Usa `@WebView` (de `com.superapp.api.shared.web`) en vez de `@Controller`.
Eso activa las páginas de error en HTML en lugar del JSON de los `@RestController`.

```java
@WebView @RequiredArgsConstructor @RequestMapping("/carrito")
public class CartPageController { ... }
```

- Usuario actual: inyecta `CurrentUser` y usa `currentUser.id()`.
- Errores esperados (saldo insuficiente, publicación vendida): atrápalos en el controlador
  y vuelve a mostrar la vista con `model.addAttribute("error", ex.getMessage())`.
- Tras un POST exitoso: `redirect.addFlashAttribute("success", "…")` y `return "redirect:/…"`.
  El layout muestra `error` y `success` automáticamente.
- `ResourceNotFoundException`, `ForbiddenOperationException` e `IllegalArgumentException`
  que no atrapes se muestran como página de error (404/403/400).

## 2. Plantilla
Copia este esqueleto en `templates/<modulo>/<pagina>.html`:

```html
<!doctype html>
<html lang="es" xmlns:th="http://www.thymeleaf.org"
      th:replace="~{fragments/layout :: page(title=~{::title}, content=~{::main})}">
<head><title>Carrito · SuperApp</title></head>
<body>
<main class="container">
  ...
</main>
</body>
</html>
```

Todas las páginas reciben solas estas variables: `authenticated`, `roles`, `isCustomer`,
`isSeller`, `isDriver`, `isAdmin`, `currentUserId`.

## 3. Navegación
Edita `templates/fragments/layout.html` (hay comentarios marcados por rol) y agrega tu enlace
**solo cuando tu ruta ya exista**, con `th:if="${isCustomer}"`, `${isSeller}`, etc.

## 4. Seguridad
Agrega las reglas de tus rutas en la cadena `webSecurity` de `SecurityConfig`
(antes de `.anyRequest().authenticated()`). Por defecto, toda ruta nueva exige iniciar sesión.

> Caso del vendedor puro (tarea de B): hoy `/api/wallet/**` y `/api/orders/**` exigen `CUSTOMER`.
> Para las vistas, usa `hasAnyRole("CUSTOMER", "SELLER")` en las rutas de billetera y ventas.

## 5. Estilos (`static/css/app.css`)
Clases listas: `.container` (`.narrow` para formularios), `.card`, `.stack`, `.grid`,
`.btn` + `.primary` / `.secondary` / `.danger` / `.block`, `.badge` (`.ok`, `.sold`),
`.alert`, `.success`, `.muted`, `.empty`, `.field-error`, `.table-scroll` (envuelve cualquier tabla).
Reglas del diseño: botones e inputs de mínimo 44 px de alto, inputs a 16 px (evita el zoom de iOS),
una sola columna en móvil.

## 6. Pruebas de las vistas (MockMvc)
Hay un ejemplo por módulo: `catalog/web/CatalogPageTests`, `identity/web/AuthPageTests`,
`logistics/web/DeliveryPageTests` y `history/web/HistoryPageTests`. El molde:

```java
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test") @Transactional
class CartPageTests {
    @Autowired MockMvc mvc;
    @Autowired UserDetailsService users;

    // Usuario con sesión real (SessionUser), así CurrentUser.id() funciona igual que en la app
    private RequestPostProcessor as(String email) { return user(users.loadUserByUsername(email)); }

    @Test void ejemplo() throws Exception {
        mvc.perform(post("/carrito/pagar").with(as("andres@demo.superapp.test")).with(csrf()))
           .andExpect(redirectedUrl("/compras"))
           .andExpect(flash().attributeExists("success"));
    }
}
```

- Todo POST lleva `.with(csrf())`; sin él la respuesta es 403 (y conviene probarlo una vez).
- Login y logout por formulario: `formLogin("/login").user(...).password("Demo1234")` y `logout("/logout")`.
- Para leer listas del modelo (son `record`), usar `andReturn().getModelAndView().getModel().get("...")`:
  `hasProperty` de Hamcrest no funciona con records.
- Cuentas útiles de los datos demo (V14): `andres@` (cliente con saldo y dirección), `felipe@` (sin dirección
  ni saldo), `laura@` (vendedora y clienta), `mateo@` (solo vendedor), `daniela@` (conductora).
