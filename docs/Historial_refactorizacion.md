# Historial de Refactorización — Sistema de Gestión Militar

> **Proyecto:** `com.defensa:gestion-militar` (Spring Boot `4.0.2` · Java `21` · MySQL · Spring Security JWT · MapStruct `1.6.3` · Thymeleaf · OpenAPI/Swagger `3.2.1`)  
> **Alcance del documento:** Registro técnico y arquitectónico de las refactorizaciones aplicadas sobre el proyecto hasta su estado actual verificado en el código fuente.

---

## 1. Introducción

### 1.1 Motivo de la refactorización
El proyecto nació a partir de una adaptación web en Spring Boot del trabajo práctico de Gestión Militar y evolucionó de manera incremental. A medida que se incorporaron seguridad JWT, autorización dinámica basada en roles y permisos (RBAC), paginación y una API REST en JSON, surgieron acumulaciones estructurales que comprometían la claridad, la cohesión y el mantenimiento del código.

La refactorización se encaró para llevar el proyecto a una arquitectura limpia, coherente con los principios **SOLID** y **DRY**, eliminando duplicaciones entre controladores, respuestas inconsistentes entre HTML y JSON, valores hardcodeados en reglas de negocio/vistas y archivos heredados en desuso.

### 1.2 Problemas identificados en la arquitectura anterior
1. **Duplicación de controladores por formato de respuesta:** Para cada recurso del dominio existían dos controladores distintos (`CuartelController` + `CuartelRestController`, `UsuarioController` + `UsuarioRestController`, etc.) que invocaban los mismos servicios, diferenciándose únicamente en devolver una vista HTML o un JSON.
2. **Inconsistencia en el formato de respuestas y errores:** Algunos endpoints devolvían vistas HTML de Thymeleaf, otros devolvían JSON bajo `/api/v1/*`, y los errores de negocio se manejaban mediante bloques `try/catch` dispersos o `RuntimeException` genéricas sin un contrato HTTP uniforme.
3. **Acoplamiento histórico por rol (herencia rígida y nombres literales):** En etapas tempranas existía herencia JPA `SINGLE_TABLE` (`Oficial`, `Suboficial`, `Soldado`), interfaces `Capacidad*` y controladores por rango (`OficialController`, `SuboficialController`, `SoldadoController`). Incluso tras migrar a RBAC, persistían comparaciones por nombre literal (`"ROLE_OFICIAL"`, `"ROLE_SUBOFICIAL"`, `"ROLE_SOLDADO"`), niveles numéricos mágicos (`1`, `2`, `3`) y `<select>` hardcodeados en plantillas HTML.
4. **Incapacidad de inspeccionar el tráfico JSON real desde el navegador:** Al renderizar las pantallas íntegramente del lado del servidor (SSR) con formularios HTML tradicionales (`POST` + `redirect`), el navegador solo recibía documentos HTML y no utilizaba los verbos REST reales (`PUT`, `PATCH`, `DELETE`) ni cuerpos JSON observables en DevTools (`F12 → Network`).
5. **Problemas de sesión y experiencia de usuario:** El `LogoutFilter` por defecto de Spring Security interceptaba `/logout` antes de limpiar la cookie `HttpOnly` `jwtToken`, permitiendo volver atrás en el navegador (bfcache) con la sesión aparentemente activa; además, las vistas de edición mostraban el campo de ID y los formularios de asignación exigían tipear IDs numéricos a mano.
6. **Configuración sensible fija, código de debug y archivos huérfanos:** Credenciales y secreto JWT hardcodeados en `application.properties` y `UsuariosService`/`DataInitializer`, clase de prueba `GenerarPass.java`, `CommandLineRunner` de debug en `GestionMilitarApplication`, comentarios desactualizados y 25 plantillas HTML obsoletas en `templates/Oficial/`, `Soldado/` y `Suboficial/`.

### 1.3 Objetivos buscados
- Establecer **un único `@RestController` por recurso** con rutas limpias sin prefijo `/v1` y respuestas 100% JSON (`ResponseEntity<DTO>`).
- Concentrar exclusivamente la entrega de vistas Thymeleaf y cierre de sesión web en un único `@Controller` liviano (`WebViewController`) sin lógica CRUD duplicada.
- Conectar la interfaz gráfica con la API REST mediante `fetch()` (arquitectura CSR liviana) respetando los verbos HTTP (`GET`, `POST`, `PUT`, `PATCH`, `DELETE`) y haciendo inspeccionables todos los JSON en `DevTools → Network`.
- Centralizar el manejo de errores mediante excepciones de dominio y manejadores globales separados por responsabilidad (`ApiExceptionHandler` y `WebExceptionHandler`).
- Eliminar hardcodeo de roles, niveles jerárquicos, claves y selectores manuales de IDs.
- Limpiar código muerto, vistas obsoletas y comentarios inconsistentes.

---

## 2. Estado anterior del sistema

### 2.1 Evolución arquitectónica previa
Antes del ciclo final de refactorización, el sistema atravesó dos etapas anteriores relevantes:
1. **Etapa inicial (por tipo de usuario):** Entidad abstracta `Usuario` con `@Inheritance(SINGLE_TABLE)`, interfaces `CapacidadGestion*` / `CapacidadAgregar*` / `CapacidadConsultar*` / `CapacidadEditar*`, servicios `OficialService`/`SuboficialService`/`SoldadoService`, controladores por rol (`OficialController`, `SuboficialController`, `SoldadoController`) y vistas separadas en `templates/Oficial/`, `templates/Suboficial/` y `templates/Soldado/`.
2. **Etapa intermedia (migración a RBAC con controladores duales):** Se introdujeron `RolEntity`, `PermisoEntity`, `Recurso`, `Accion`, `MapStruct`, `DataInitializer`, `NavbarService` y controladores organizados por recurso, pero al agregar soporte REST JSON surgió un paralelismo completo de controladores.

### 2.2 Controladores existentes antes de la unificación y sus responsabilidades
En la etapa inmediatamente anterior a la refactorización final coexistían **17 clases de controladores**:

| Paquete | Clases previas | Responsabilidad anterior |
| :--- | :--- | :--- |
| `Controllers/` (`@Controller`) | `CuartelController`, `CompaniaController`, `CuerpoController`, `ServicioController`, `UsuarioController`, `RolController`, `AsignacionController`, `HomeController`, `LoginWebController` | Recibían tanto `GET` de vistas HTML como `POST` de formularios CRUD (`agregar`, `editar`, `eliminar`, `asignar`, `reasignar`), devolviendo vistas Thymeleaf y `redirect:` con `RedirectAttributes`. |
| `Controllers/Rest/` (`@RestController`) | `CuartelRestController`, `CompaniaRestController`, `CuerpoRestController`, `ServicioRestController`, `UsuarioRestController`, `RolRestController`, `AsignacionRestController`, `HomeRestController` | Duplicaban exactamente las mismas operaciones contra los mismos Services, pero devolviendo JSON bajo `/api/v1/*`. |
| `Controllers/` (`@RestController`) | `AuthController` | Exponía `/api/auth/login`, `/api/auth/me` y `/api/auth/menu` (sin emitir cookie `HttpOnly` en login). |

### 2.3 Duplicaciones de código identificadas
- **8 pares de controladores duplicados** (`XController` + `XRestController`) inyectando los mismos Services y ejecutando validaciones y llamadas equivalentes.
- **Doble flujo de login:** `LoginWebController` (`POST /login` con cookie) vs. `AuthController` (`POST /api/auth/login` con JSON sin cookie).
- **Lógica de jerarquía duplicada:** Bloques idénticos validando `"ROLE_SUBOFICIAL"` / `"ROLE_OFICIAL"` repetidos en `AsignacionService.validarJerarquiaAsignacion` y `UsuariosService.asignarDestinos`, y 4 filtros idénticos en `obtenerUsuariosPorCuartel/Compania/Cuerpo/Servicio`.
- **Fallback `"ROLE_SOLDADO"` repetido** en `JwtService`, `AuthController` y `WebViewController`.
- **Archivos de frontend duplicados/huérfanos:** 25 templates legados en `Oficial/`, `Soldado/` y `Suboficial/`, copia vieja de `gestion.css` dentro de `templates/Gestion/css/`, y fragmentos SSR (`table.html`, `paginacion.html`) sin referencias.

### 2.4 Problemas de diseño detectados
- **Violación de SRP y DRY en la capa web:** Cambiar la firma de un Service obligaba a tocar dos controladores por cada módulo.
- **`GlobalNavbarAdvice` sobreejecutado:** Al aplicarse globalmente, ejecutaba consultas a BD para armar el menú incluso en peticiones REST JSON que no renderizan navbar.
- **Servicios `void` en asignaciones y errores sin tipar:** Dificultaban devolver representaciones JSON útiles y códigos HTTP semánticos (`400`, `401`, `403`, `404`, `405`, `500`).
- **Bug latente en `ServiciosMapper`:** `@Mapping(target = "descripcionRango", ignore = true)` hacía que MapStruct invocara el constructor canónico del record con `null`, devolviendo `descripcionRango: null` en el JSON.
- **Hardcodeo incompatible con roles dinámicos:** Al crear un nuevo rol desde el módulo RBAC (por ejemplo de nivel 1), las vistas `Consultar/*.html` (con `hasRole('SOLDADO')`) y varios Services (con `"ROLE_SOLDADO".equalsIgnoreCase(...)`) ignoraban los permisos reales del rol.

---

## 3. Modificaciones realizadas

### 3.1 Controllers

| Archivo / Clase | Responsabilidad anterior | Modificación realizada | Motivo | Beneficio |
| :--- | :--- | :--- | :--- | :--- |
| `Controllers/CuartelController.java`, `CompaniaController.java`, `CuerpoController.java`, `ServicioController.java`, `UsuarioController.java`, `RolController.java`, `AsignacionController.java`, `HomeController.java` | Controladores `@Controller` que mezclaban vistas Thymeleaf y `POST` CRUD. | Convertidos a `@RestController` puros con rutas plurales limpias sin `/v1` (`/api/cuarteles`, `/api/companias`, `/api/cuerpos`, `/api/servicios`, `/api/usuarios`, `/api/roles`, `/api/asignaciones`, `/api/perfil`), devolviendo `ResponseEntity<DTO>` y códigos `200`/`201`. | Eliminar la duplicación de 2 controladores por recurso y unificar el formato de respuesta de negocio en JSON. | Única fuente de verdad por recurso, verbos HTTP semánticos (`GET/POST/PUT/PATCH/DELETE`) y compatibilidad directa con SPA/mobile/Swagger/Postman. |
| `Controllers/Rest/*RestController.java` (8 archivos eliminados) | Duplicaban los endpoints REST bajo `/api/v1/*`. | Carpeta y clases eliminadas completamente tras migrar sus endpoints a los controladores únicos por recurso. | Evitar colisiones de rutas, mantenimiento doble y prefijo `/v1` innecesario. | Reducción directa de 8 clases redundantes. |
| `Controllers/WebViewController.java` (nueva clase) y eliminación de `LoginWebController.java` | La entrega de vistas y el login/logout web estaban repartidos en 9 `@Controller`. | Centralización en un único `@Controller` que solo despacha vistas Thymeleaf (`GET /api/{recurso}/*`, `/api/home/{id}`, `/login`) y `/logout`. Además: redirige a `/consultar` si `editar`/`eliminar` se invoca sin `?id=`; inyecta listas activas para `<select>` dinámicos, `NivelJerarquia.values()` y flags RBAC (`soloLectura`, `alcanceRestringido`, `alcanceJerarquicoIntermedio`); calcula `maxAge` de cookie desde `jwt.expiration`. | Separar limpiamente la navegación HTML de la API de datos sin duplicar lógica CRUD ni requerir IDs manuales. | Un único punto de entrada para vistas HTML, cero lógica de escritura duplicada y protección de logout con headers `no-cache`. |
| `Controllers/AuthController.java` | `POST /api/auth/login` devolvía JSON `AuthResponseDTO` pero no emitía la cookie `jwtToken`; usaba fallback literal `"ROLE_SOLDADO"`. | Emite la cookie `HttpOnly` `jwtToken` (usando `${jwt.expiration}`) junto con el JSON `AuthResponseDTO` y usa `usuario.getNombreRol()`. | Permitir que el login web consuma el mismo endpoint REST JSON que Swagger/Postman. | Autenticación híbrida unificada (cookie para navegador + `Bearer` token para clientes API) y `POST /api/auth/login` visible en Network. |
| `Controllers/GlobalNavbarAdvice.java` | Se aplicaba a todos los controladores, consultando el menú incluso en peticiones REST JSON. | Acotado a `@ControllerAdvice(assignableTypes = WebViewController.class)`. | Evitar consultas innecesarias a BD en cada llamada `fetch()` JSON. | Mejor rendimiento y separación estricta entre capa web y capa REST. |

### 3.2 Services

| Archivo / Clase | Responsabilidad anterior | Modificación realizada | Motivo | Beneficio |
| :--- | :--- | :--- | :--- | :--- |
| `Services/CuartelService.java`, `CompaniaService.java`, `CuerpoService.java`, `ServicioService.java` | Validaban alcance restringido comparando `"ROLE_SOLDADO".equalsIgnoreCase(...)` y no exponían listados filtrados de activos para formularios. | Reemplazo de comparaciones por nombre literal por `!ejecutor.tieneAlcanceGlobal(Recurso.X)`, agregado de `listar*Activos()` y uso consistente de excepciones de dominio (`AccesoDenegadoException`, `RecursosNoEncontradoException`, `ReglaNegocioException`). | Hacer que el alcance respete la jerarquía y permisos RBAC de cualquier rol (incluidos roles creados dinámicamente). | Comportamiento consistente con RBAC y selects poblados desde BD. |
| `Services/UsuariosService.java` | Filtraba por `"ROLE_SUBOFICIAL"` / `"ROLE_SOLDADO"`, repetía 4 filtros iguales en consultas de asignaciones, tenía `"12345"` hardcodeado, `"SOLDADO"` por defecto y método muerto `eliminarUsuarioSuboficial`. | Refactorización de `listarUsuariosPaginados` y `obtenerUserPorId` usando `nivelJerarquia`; extracción del helper `filtrarPorJerarquiaEjecutor`; agregado de `listarUsuariosActivosAsignables(idEjecutor)`; inyección de `@Value("${app.security.default-user-password:12345}")`; exigencia de rol explícito en `guardarUsuario`; eliminación de código muerto y duplicado en `asignarDestinos`. | Eliminar hardcodeo de roles/claves y permitir que mandos intermedios gestionen también roles personalizados de nivel inferior. | Código más corto, sin duplicación, seguro ante nuevos roles y configuración externalizada. |
| `Services/AsignacionService.java` | Métodos `void`, falta de chequeo de permisos RBAC en reasignaciones masivas, validación redundante por nombres de rol y método muerto `asignarCompaniaSuboficial`. | Retorno de DTOs (`UsuarioResponseDTO`, `ServicioHistorialDTO`, `List<UsuarioResponseDTO>`), validación RBAC en `ReasignarCuartel`/`ReasignarCompania`/`ReasignarCuerpo`, simplificación de `validarJerarquiaAsignacion` a `ejecutor.getNivelJerarquia() <= usuarioDestino.getNivelJerarquia()` y eliminación del método sin uso. | Garantizar respuestas JSON reales tras cada asignación/reasignación y seguridad consistente. | Trazabilidad completa en JSON y eliminación de brechas de permisos en traslados masivos. |
| `Services/RolService.java` | Bloqueaba baja de roles comparando los 3 nombres `"ROLE_OFICIAL"`, `"ROLE_SUBOFICIAL"`, `"ROLE_SOLDADO"` y usaba literal `1`. | Uso de `rol.esRolSistema()` (protegiendo tanto borrado como renombrado), `NivelJerarquia.BASICO.getNivel()`, agregado de `listarRolesActivos(idEjecutor)` y `obtenerMatrizPermisos(idEjecutor)` con validación RBAC. | Desacoplar la protección de roles base de nombres fijos en código. | Integridad del modelo RBAC gobernada por datos de BD. |
| `Services/JwtService.java` | Fallback `"ROLE_SOLDADO"` hardcodeado al construir el claim `rol`. | Uso de `usuario.getNombreRol()`. | Centralizar la resolución del rol en la entidad. | Menos literales repetidos. |
| `Services/NavbarService.java` | Condicionaba "Reasignación Masiva" únicamente al permiso `CUARTEL/MODIFICAR`. | Habilitada si el usuario posee `MODIFICAR` en `CUARTEL`, `COMPANIA` o `CUERPO`. | Coherencia con las 3 unidades que admite la reasignación masiva. | Menú dinámico fiel a los permisos efectivos del usuario. |

### 3.3 Repositories

| Archivo / Clase | Responsabilidad anterior | Modificación realizada | Motivo | Beneficio |
| :--- | :--- | :--- | :--- | :--- |
| `Repositorios/Repo_Usuarios.java` | Exponía `findByRol_Nombre` y `findByRol_NombreAndEstado` (acoplados a `"ROLE_SOLDADO"`). | Reemplazados por `findByRol_NivelJerarquiaLessThan`, `findByRol_NivelJerarquiaLessThanAndEstado`, `findByEstadoTrueAndRol_NivelJerarquiaLessThan` y `findByEstadoTrue`. | Permitir consultas paginadas y selects dinámicos basados en jerarquía en lugar de nombres de rol. | Soporte nativo para roles personalizados de cualquier nivel. |
| `Repositorios/Repo_Servicios.java` | Tenía `findByRangoGreaterThanEqual` con comentario de escala invertida. | Actualizado a `findByRangoLessThanEqual` y limpieza de comentario erróneo. | Corregir la semántica respecto a `NivelJerarquia` (`1` básico → `3` comando). | Consistencia entre repositorio y dominio. |

### 3.4 DTOs y Mappers

| Archivo / Clase | Responsabilidad anterior | Modificación realizada | Motivo | Beneficio |
| :--- | :--- | :--- | :--- | :--- |
| `DTOs/Response/ErrorResponseDTO.java` (nuevo) | No existía un DTO estándar de error JSON. | Record inmutable `(timestamp, status, error, mensaje, path)` con factory `of(...)` y serializador `toJson()` sin dependencia de Jackson 2 (compatibilidad con Jackson 3 en Spring Boot 4.0.2). | Estandarizar todas las respuestas de error JSON entre `ApiExceptionHandler` y `SecurityConfig`. | Contrato de error predecible y libre de conflictos de dependencias. |
| `DTOs/Response/ServiciosResponseDTO.java` y `Mappers/ServiciosMapper.java` | `switch` hardcodeado en el DTO y `@Mapping(target="descripcionRango", ignore=true)` que dejaba `descripcionRango` en `null`. | Delegación en `NivelJerarquia.descripcionServicioPorNivel(rango)` tanto en el constructor compacto del record como en expresión explícita de `ServiciosMapper`. | Corregir el `null` en JSON y eliminar strings hardcodeados. | `descripcionRango` siempre poblado y consistente con el enum. |
| `DTOs/Request/ServiciosRequestDTO.java` | `@Min(1)` y `@Max(3)` con textos hardcodeados. | Referencia a constantes `NivelJerarquia.NIVEL_MIN` y `NivelJerarquia.NIVEL_MAX`. | Única fuente de verdad de límites de rango. | Facilidad de cambio si se agregan niveles. |
| `DTOs/Response/RolResponseDTO.java` y `Mappers/RolMapper.java` | Solo exponía `(id, nombre, nivelJerarquia, nombresPermisos, estado)`. | Incorporación de `descripcionJerarquia` y `esSistema` mapeados automáticamente. | Eliminar `rolesBase` y textos de jerarquía hardcodeados en `consultarRol.html`. | El frontend renderiza metadatos reales desde el backend. |
| `DTOs/Response/UsuarioResponseDTO.java` y `Mappers/UsuarioMapper.java` | No incluía `nivelJerarquia`. | Incorporación de `nivelJerarquia` mapeado desde `rol.nivelJerarquia`. | Permitir badges y listados dinámicos para cualquier rol sin comparar nombres en JS. | UI adaptable a roles creados en ejecución. |
| `Mappers/CuerpoMapper.java` | Contenía comentario informal de chat. | Limpieza de comentario. | Prolijidad del código fuente. | Código limpio para mantenimiento y entrega. |

### 3.5 Entidades y Enums

| Archivo / Clase | Responsabilidad anterior | Modificación realizada | Motivo | Beneficio |
| :--- | :--- | :--- | :--- | :--- |
| `Enum/NivelJerarquia.java` (nuevo) | No existía; los niveles `1/2/3` y sus descripciones se repetían en HTML, JS, DTOs y Services. | Creación del enum con `BASICO (1)`, `OPERATIVO (2)`, `COMANDO (3)`, etiquetas completas/cortas, descripciones de servicio y métodos de consulta (`fromNivel`, `descripcionServicioPorNivel`, `etiquetaCortaPorNivel`). | Centralizar la escala jerárquica militar en una sola clase tipada. | Elimina literales mágicos y garantiza coherencia en toda la aplicación. |
| `Entity/RolEntity.java` | Solo almacenaba `nombre`, `nivelJerarquia` y `permisos`. | Agregado de columna `es_sistema` (`Boolean esSistema = false`) y método `esRolSistema()`. | Identificar roles protegidos en BD en lugar de hardcodear sus nombres en Java/HTML/JS. | Protección extensible y libre de hardcodeo. |
| `Entity/UsuarioEntity.java` | Solo exponía `tienePermiso(Recurso, Accion)`. | Agregado de `getNombreRol()`, `getNivelJerarquia()` y `tieneAlcanceGlobal(Recurso)`. | Encapsular reglas de consulta de rol y alcance en el dominio (evitando lógica repetida en Services y Controllers). | Mayor cohesión y menor acoplamiento a nulos/literales. |
| `Entity/ServiciosEntity.java`, `CuerpoEntity.java`, `CompaniaEntity.java`, `CuartelEntity.java`, `Identificable.java`, `RealizaServicioEntity.java` | Contenían comentarios erróneos (escala invertida en `ServiciosEntity`, copy-paste en `CuerpoEntity`, referencia a `'codigo'` en `RealizaServicioEntity`) o redundantes. | Corrección y eliminación de comentarios obsoletos e import no usado (`ArrayList` en `CuartelEntity`). | Evitar documentación interna contradictoria con el comportamiento real. | Código fuente claro y confiable. |

### 3.6 Excepciones, Seguridad y Configuraciones

| Archivo / Clase | Responsabilidad anterior | Modificación realizada | Motivo | Beneficio |
| :--- | :--- | :--- | :--- | :--- |
| `Exceptions/CredencialInvalidaException.java`, `AccesoDenegadoException.java`, `RecursosNoEncontradoException.java`, `ReglaNegocioException.java` | Errores lanzados con excepciones genéricas o sin uniformidad. | Estandarización de las 4 excepciones de dominio (`401`, `403`, `404`, `400`). | Diferenciar semánticamente cada tipo de falla de negocio. | Códigos HTTP precisos y legibles. |
| `Exceptions/ApiExceptionHandler.java` y `Exceptions/WebExceptionHandler.java` (nuevos) | No existía manejo global de excepciones. | `ApiExceptionHandler` (`@RestControllerAdvice`, máxima prioridad) captura errores de todos los `@RestController` y devuelve `ErrorResponseDTO` en JSON (incluyendo `@Valid`, JSON malformado, parámetros faltantes, `405`, `404`, `500`). `WebExceptionHandler` (`@ControllerAdvice(WebViewController.class)`) atiende errores de vistas HTML devolviendo `error.html` o flash redirect. | Garantizar respuestas de error consistentes sin mezclar HTML con JSON y sin `try/catch` repetidos. | Contratos HTTP limpios y trazables. |
| `Security/SecurityConfig.java` | El `LogoutFilter` por defecto impedía limpiar la cookie `jwtToken`; las rutas API usaban `/api/v1/**`; comentario obsoleto sobre `LoginWebController`. | `.logout(logout -> logout.disable())`, habilitación de rutas de Swagger y favicon, actualización de `esPeticionApiJson()` a los 9 prefijos plurales sin `/v1`, emisión de `ErrorResponseDTO` JSON en `401`/`403` para API vs. redirect `/login` para vistas web. | Corregir el cierre de sesión con cookie JWT y alinear seguridad con los nuevos endpoints. | Cierre de sesión real (sin retorno por caché) y respuestas `401`/`403` coherentes. |
| `Security/OpenApiConfig.java` y `pom.xml` | Sin documentación OpenAPI/Swagger interactiva. | Incorporación de `springdoc-openapi-starter-webmvc-ui:3.2.1` y configuración `OpenApiConfig` con esquema `BearerAuth` y grupo `api-rest` sobre las rutas finales sin `/v1`. | Permitir probar e inspeccionar todos los endpoints REST desde `/swagger-ui/index.html`. | Documentación viva de la API ejecutable desde el navegador. |
| `Security/DataInitializer.java` | Sobrescribía `"12345"` en cada arranque, imprimía contraseñas con `System.out.println`, hardcodeaba niveles y permisos como strings y dejaba comentario de "20 permisos". | Inyección de `@Value("${app.security.default-user-password:12345}")`, asignación de contraseña inicial solo al crear usuario (sin pisar modificaciones posteriores), uso de `SLF4J Logger` sin exponer claves, `NivelJerarquia`, helper `clavePermiso(Recurso, Accion)` y marcado de `esSistema=true` en los 3 roles base. | Evitar pérdida de cambios de contraseña al reiniciar y eliminar exposición de credenciales en consola. | Inicialización idempotente y profesional. |
| `resources/application.properties` | Credenciales de MySQL y `jwt.secret` fijos en texto plano; comentarios informales. | Externalización mediante placeholders con fallback para desarrollo local (`${DB_URL:...}`, `${DB_USERNAME:...}`, `${DB_PASSWORD:...}`, `${JWT_SECRET:...}`, `${JWT_EXPIRATION:...}`, `${APP_DEFAULT_PASSWORD:12345}`). | Buenas prácticas de configuración sin romper la ejecución local inmediata. | Preparado para distintos entornos sin tocar código. |
| `GestionMilitarApplication.java` y eliminación de `GenerarPass.java` | `GestionMilitarApplication` implementaba `CommandLineRunner` volcando tablas por consola e inyectaba 3 repos sin usar; existía clase de prueba `GenerarPass.java`. | Eliminación de `CommandLineRunner` de debug y eliminación del archivo `GenerarPass.java`. | Limpiar código de depuración antes de la entrega final. | Arranque limpio y clase principal mínima. |

### 3.7 Vistas HTML, Assets y Comunicación Frontend–Backend

| Archivo / Módulo | Responsabilidad anterior | Modificación realizada | Motivo | Beneficio |
| :--- | :--- | :--- | :--- | :--- |
| `static/js/gestion-csr.js` (nuevo) | No existía; todas las vistas dependían de SSR Thymeleaf y `POST` tradicionales. | Cliente CSR centralizado (`window.GestionCSR`) cargado desde `navbar.html`: provee `apiFetch` (cookie JWT automática y redirección en `401`), `initHome` (`GET /api/perfil/{id}` + `PATCH /api/perfil/servicios/{id}/completar`), `initTablaCrud` (`GET` paginado/filtrado/ordenado + `PATCH /reactivar`) y `autoWireFormsJson` (intercepta formularios CRUD, asignaciones y reasignación masiva enviando JSON por `POST`/`PUT`/`DELETE`/`PATCH`). Sin redirección forzada al completar escritura para que la petición quede visible en `DevTools → Network`, y sin incrustar bloques de JSON en el HTML. | Unificar toda la comunicación de datos en JSON con los `@RestController` sin introducir un framework frontend pesado ni duplicar scripts. | Tráfico 100% JSON observable en `F12 → Network → Fetch/XHR`, uso real de verbos HTTP y reutilización en todos los módulos. |
| `templates/login.html` | Enviaba formulario tradicional `POST /login` con redirect. | Consume `POST /api/auth/login` vía `fetch()` enviando `{ email, contrasenia }` en JSON, recibe el `AuthResponseDTO` y la cookie `HttpOnly`, muestra errores JSON limpios y redirige a `/api/home/{id}`. Corrección ortográfica en textos. | Hacer inspeccionable el login JSON (`POST /api/auth/login`) en Network y unificarlo con `AuthController`. | Mismo endpoint para web y clientes externos. |
| `templates/home.html` y `templates/Gestion/Consultar/*.html` (7 vistas) | Tablas y ficha pobladas por Thymeleaf SSR; chequeos `hasRole('SOLDADO')`/`hasRole('SUBOFICIAL')` y badges/roles hardcodeados en JS. | Migración a CSR consumiendo `/api/perfil/{id}`, `/api/cuarteles`, `/api/companias`, `/api/cuerpos`, `/api/servicios`, `/api/usuarios`, `/api/roles` y `/api/asignaciones`; permisos y avisos derivados del modelo RBAC (`soloLectura`, `alcanceRestringido`, `alcanceJerarquicoIntermedio`); badges basados en `nivelJerarquia`, `descripcionRango`, `descripcionJerarquia` y `esSistema`. | Mostrar JSON real en Network y soportar roles dinámicos sin hardcodeo. | Vistas desacopadas de los nombres de rol. |
| `templates/Gestion/Editar/*.html` (5 vistas) y `Agregar/*.html` | Las vistas de edición mostraban el campo `Identificador (ID)`; los formularios de Rol y Servicio hardcodeaban `<option value="1|2|3">`; `editarRol.html` comparaba `'ROLE_OFICIAL'`. | Campo ID reemplazado por `<input type="hidden">` en `editarCuartel`, `editarCompania`, `editarCuerpo`, `editarServicio` y `editarUsuario`; niveles cargados con `th:each="nivel : ${nivelesJerarquia}"`; `editarRol` protegido con `esRolSistema()`; `agregarUsuario` y `editarUsuario` con `<select>` de roles desde `rolService.listarRolesActivos(...)` (server-side Thymeleaf, sin JS). | Impedir visualización/edición del ID y eliminar listas estáticas. | Integridad de formularios y actualización automática al agregar roles o niveles. |
| `templates/Gestion/Asignar/*.html` (5 vistas) y `consultarAsignacion.html` / `consultarRol.html` / `eliminarRol.html` | Pedían escribir IDs numéricos en `<input type="number">` y `eliminarRol.html` listaba nombres base en el texto. | Reemplazo por `<select>` dinámicos poblados desde BD (`usuariosDisponibles`, `cuartelesDisponibles`, `companiasDisponibles`, `cuerposDisponibles`, `serviciosDisponibles`, `rolesDisponibles`) y deshabilitación visual de roles `esSistema` en `eliminarRol.html`. | Evitar memorizar IDs y mejorar la usabilidad. | Selección segura por nombres legibles. |
| `templates/fragments/navbar.html`, `encabezado.html`, `static/css/navbar.css`, `static/css/gestion.css`, `static/css/Home.css`, `static/favicon.svg`/`.ico`, `templates/error.html` | Menú desplegable con espacio que cerraba el hover, doble símbolo `+` en botones de alta, sin favicon, sin vista `error.html`, y retorno con botón Atrás tras logout (bfcache). | Corrección de puente hover en `navbar.css`, eliminación de `+` duplicado, agregado de favicon táctico, creación de `error.html`, listener `pageshow` en `navbar.html` contra bfcache y limpieza de comentarios CSS. | Pulido de UX y seguridad de navegación. | Interfaz estable, coherente y sin filtración visual tras cerrar sesión. |
| Eliminación de 28 archivos muertos | Existían `templates/Oficial/` (20), `Soldado/` (3), `Suboficial/` (2), `templates/Gestion/css/gestion.css`, `fragments/table.html` y `fragments/paginacion.html`. | Eliminación completa del repositorio. | Quitar código obsoleto que ya ningún controlador utilizaba. | Menos ruido y mantenimiento más claro. |

### 3.8 Endpoints y respuestas JSON unificadas

| Módulo | Ruta anterior (duplicada) | Ruta actual única (`@RestController`) | Métodos HTTP soportados |
| :--- | :--- | :--- | :--- |
| Autenticación | `/login` (Web) + `/api/auth/login` (REST) | `/api/auth` (`/login`, `/me`, `/menu`) | `POST`, `GET` |
| Perfil / Home | `/api/home/{id}` (HTML) + `/api/v1/home/{id}` (REST) | `/api/perfil` (``, `/{id}`, `/servicios/{id}/completar`) | `GET`, `PATCH` |
| Cuarteles | `/api/cuartel/*` (HTML+POST) + `/api/v1/cuarteles` | `/api/cuarteles` | `GET`, `POST`, `PUT`, `DELETE`, `PATCH` |
| Compañías | `/api/compania/*` (HTML+POST) + `/api/v1/companias` | `/api/companias` | `GET`, `POST`, `PUT`, `DELETE`, `PATCH` |
| Cuerpos | `/api/cuerpo/*` (HTML+POST) + `/api/v1/cuerpos` | `/api/cuerpos` | `GET`, `POST`, `PUT`, `DELETE`, `PATCH` |
| Servicios | `/api/servicio/*` (HTML+POST) + `/api/v1/servicios` | `/api/servicios` | `GET`, `POST`, `PUT`, `DELETE`, `PATCH` |
| Usuarios | `/api/usuario/*` (HTML+POST) + `/api/v1/usuarios` | `/api/usuarios` | `GET`, `POST`, `PUT`, `DELETE`, `PATCH` |
| Roles | `/api/rol/*` (HTML+POST) + `/api/v1/roles` | `/api/roles` (+ `/permisos`) | `GET`, `POST`, `PUT`, `DELETE`, `PATCH` |
| Asignaciones | `/api/asignacion/*` (HTML+POST) + `/api/v1/asignaciones` | `/api/asignaciones` | `GET`, `POST`, `PATCH` |

---

## 4. Arquitectura actual

### 4.1 Estructura de paquetes vigente
```text
src/main/java/com/defensa/gestion_militar/
├── Controllers/
│   ├── AuthController.java          (@RestController  -> /api/auth)
│   ├── HomeController.java          (@RestController  -> /api/perfil)
│   ├── CuartelController.java       (@RestController  -> /api/cuarteles)
│   ├── CompaniaController.java      (@RestController  -> /api/companias)
│   ├── CuerpoController.java        (@RestController  -> /api/cuerpos)
│   ├── ServicioController.java      (@RestController  -> /api/servicios)
│   ├── UsuarioController.java       (@RestController  -> /api/usuarios)
│   ├── RolController.java           (@RestController  -> /api/roles)
│   ├── AsignacionController.java    (@RestController  -> /api/asignaciones)
│   ├── WebViewController.java       (@Controller      -> vistas HTML + /login + /logout)
│   └── GlobalNavbarAdvice.java      (@ControllerAdvice solo para WebViewController)
├── DTOs/
│   ├── Request/                     (10 records con Bean Validation)
│   └── Response/                    (15 records JSON, incluido ErrorResponseDTO)
├── Entity/                          (Identificable + 8 entidades JPA)
├── Enum/                            (Recurso, Accion, NivelJerarquia)
├── Exceptions/                      (4 excepciones de dominio + ApiExceptionHandler + WebExceptionHandler)
├── Mappers/                         (8 interfaces MapStruct)
├── Repositorios/                    (8 interfaces JpaRepository)
├── Security/                        (SecurityConfig, JwtAuthenticationFilter, OpenApiConfig, DataInitializer)
├── Services/                        (10 servicios de negocio y soporte)
└── GestionMilitarApplication.java
```

### 4.2 Responsabilidades por capa y flujo de comunicación
1. **Capa de Seguridad (`Security/`):** `JwtAuthenticationFilter` intercepta cada solicitud entrante, lee el token desde `Authorization: Bearer <token>` o desde la cookie `HttpOnly` `jwtToken`, valida la firma con `JwtService` y establece el `SecurityContextHolder` (sesión completamente `STATELESS`).
2. **Capa de Controladores (`Controllers/`):**
   - **API REST (`@RestController`):** Recibe peticiones JSON, valida `@Valid` sobre `*RequestDTO`, obtiene el usuario ejecutor vía `usuariosService.obtenerUsuarioLogueado()`, delega la operación al Service y retorna `ResponseEntity<*ResponseDTO>`. No contiene lógica de negocio ni acceso directo a repositorios.
   - **Despachador de vistas (`WebViewController`):** Solo resuelve rutas de navegación HTML (`GET`) preparando catálogos mínimos para `<select>` (roles, niveles, entidades activas) y gestiona el cierre de sesión web (`/logout`).
3. **Capa de Servicios (`Services/`):** Concentra toda la lógica de negocio, validaciones RBAC (`usuario.tienePermiso(Recurso, Accion)`), reglas de jerarquía (`nivelJerarquia`), integridad referencial ante bajas lógicas y conversión Entity ↔ DTO mediante `Mappers/`. Es totalmente agnóstica al formato de respuesta HTTP.
4. **Capa de Persistencia (`Repositorios/` + `Entity/`):** Interfaces `JpaRepository` sobre MySQL con herencia `@MappedSuperclass` (`Identificable`) que unifica clave primaria `id` y baja lógica `estado`.
5. **Capa de Manejo Global de Errores (`Exceptions/`):**
   - Cualquier excepción originada en un `@RestController` es capturada por `ApiExceptionHandler` y transformada en `ErrorResponseDTO` JSON con el código HTTP correspondiente.
   - Cualquier excepción originada al abrir una vista en `WebViewController` es capturada por `WebExceptionHandler` y renderizada en `templates/error.html` (o flash redirect).

### 4.3 Diferenciación entre respuestas HTML y JSON
La convivencia limpia entre interfaz web y API REST sin colisión de rutas se resolvió mediante una separación explícita:
- **Rutas singulares (`/api/{recurso}/consultar|agregar|editar|eliminar`, `/api/home/{id}`, `/login`):** Atendidas por `WebViewController`, devuelven documentos HTML (`text/html`).
- **Rutas plurales y de API (`/api/cuarteles`, `/api/companias`, `/api/cuerpos`, `/api/servicios`, `/api/usuarios`, `/api/roles`, `/api/asignaciones`, `/api/perfil`, `/api/auth`):** Atendidas por los 9 `@RestController`, devuelven siempre `application/json`.
- Cuando el usuario abre una pantalla HTML, `gestion-csr.js` (y el script de `login.html`) realiza llamadas `fetch()` con `credentials: 'same-origin'` contra los endpoints plurales JSON, permitiendo visualizar todas las peticiones y respuestas reales en `DevTools → Network → Fetch/XHR`.

---

## 5. Resultados de la refactorización

### 5.1 Problemas solucionados
- Eliminada la duplicación entre controladores HTML y REST (`Controllers/Rest/` y `LoginWebController` suprimidos).
- Eliminada la inconsistencia de respuestas y de manejo de errores mediante `ApiExceptionHandler` + `WebExceptionHandler`.
- Eliminado el hardcodeo de roles por nombre literal (`ROLE_OFICIAL`, `ROLE_SUBOFICIAL`, `ROLE_SOLDADO`), niveles jerárquicos y selectores de IDs manuales.
- Corregido el bug de `descripcionRango: null` en `ServiciosMapper`.
- Corregido el cierre de sesión con cookie JWT y bloqueo de caché `bfcache`.
- Corregida la sobrescritura de contraseñas en `DataInitializer` y externalizada la configuración sensible.

### 5.2 Código duplicado y obsoleto eliminado
- **9 clases Java obsoletas eliminadas:** los 8 `*RestController` duplicados + `LoginWebController.java` + `GenerarPass.java` (10 archivos Java removidos en total incluyendo el utilitario).
- **28 archivos de recursos obsoletos eliminados:** 25 plantillas en `Oficial/`, `Soldado/` y `Suboficial/`, la copia vieja de `gestion.css` y los 2 fragmentos SSR sin uso (`table.html`, `paginacion.html`).
- **Métodos muertos removidos:** `UsuariosService.eliminarUsuarioSuboficial`, `AsignacionService.asignarCompaniaSuboficial`, bloque duplicado de jerarquía en `AsignacionService`/`UsuariosService` y `CommandLineRunner` de debug en `GestionMilitarApplication`.

### 5.3 Mejoras en organización, mantenibilidad y escalabilidad
- **Mantenibilidad:** Cada recurso tiene un único controlador REST, un servicio, un repositorio y un mapper. Agregar un nuevo campo o validación impacta un solo punto por capa.
- **Escalabilidad:** El backend REST en JSON queda completamente desacoplado de Thymeleaf; puede ser consumido simultáneamente por la interfaz web actual, Swagger UI, Postman o un futuro frontend independiente (React/Angular/mobile) sin modificar código Java.
- **Extensibilidad RBAC:** Agregar un nuevo rol desde la interfaz funciona de punta a punta en tablas, filtros, permisos, menú dinámico y validaciones jerárquicas sin tocar código fuente.

### 5.4 Funcionalidades conservadas
- Autenticación con JWT (`Bearer` y cookie `HttpOnly`) y cifrado de contraseñas con BCrypt.
- Sistema RBAC completo de 24 permisos atómicos (6 recursos × 4 acciones) y matriz interactiva de permisos.
- CRUD completo con baja lógica, reactivación, paginación, filtrado por estado y ordenamiento en todos los módulos.
- Reglas de integridad operativa (bloqueo de baja con personal asignado, bloqueo de auto-eliminación y auto-asignación) y control de alcance jerárquico.
- Asignación individual de destinos y servicios, reasignación masiva y marcado de servicios como realizados desde el Home.

---

## 6. Consideraciones finales

### 6.1 Resumen de los cambios más importantes
1. Unificación de la capa web en **9 `@RestController` por recurso sin `/v1`** + **1 `WebViewController`** único para vistas HTML.
2. Comunicación integral Frontend ↔ Backend en **JSON vía `fetch()`** (`gestion-csr.js` + `login.html`) con soporte Swagger/OpenAPI (`BearerAuth`).
3. Manejo global de excepciones tipado (`ApiExceptionHandler` + `WebExceptionHandler` + `ErrorResponseDTO`).
4. Eliminación de hardcodeo mediante `NivelJerarquia`, `RolEntity.esSistema`, `UsuarioEntity.tieneAlcanceGlobal`, `<select>` dinámicos desde BD y externalización en `application.properties`.
5. Limpieza general del repositorio (clases muertas, templates legados, comentarios desactualizados y compilación limpia verificada con `mvnw clean compile`).

### 6.2 Posibles mejoras futuras *(no implementadas actualmente)*
Para diferenciarlas claramente de lo ya ejecutado, se identifican las siguientes líneas de evolución futuras:
- **Gestión explícita de la relación N:M `Cuartel ↔ Compañía`:** Exponer endpoints y vistas para asociar/desasociar compañías a múltiples cuarteles en la tabla `cuartel_compania`.
- **Migración completa de `Model/`:** Evaluar la eliminación del paquete `Model/` (POJOs legacy no referenciados por la arquitectura JPA/DTO actual).
- **Suite de pruebas automatizadas:** Implementar tests unitarios (JUnit 5 + Mockito) para Services/RBAC y tests de integración (`@WebMvcTest` / `MockMvc`) para los 9 `@RestController` y `ApiExceptionHandler`.
- **Refresh Tokens y revocación (blacklist):** Incorporar tokens de refresco y revocación en servidor para escenarios multi-dispositivo de producción.
- **Migraciones versionadas de base de datos:** Reemplazar `spring.jpa.hibernate.ddl-auto=update` por Flyway o Liquibase en ambientes productivos.
- **Eliminación de atributos legacy en DTOs/formularios:** Unificar nombres `snake_case` residuales en `ServiciosEntity` (`nombre_servicio`, `descripcion_servicio`) y limpiar métodos alias de compatibilidad en `ServiciosRequestDTO`/`ServiciosResponseDTO`.
