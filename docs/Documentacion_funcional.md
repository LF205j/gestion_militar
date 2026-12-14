# Documentación Funcional — Sistema de Gestión Militar

> **Documento de referencia:** `Prog.2_1erTP_16_2025` — *UTN INSPT · Programación 2 · 1er Trabajo Práctico · Ministerio de Defensa (Junio 2025)*  
> **Aplicación:** `com.defensa:gestion-militar` (estado actual verificado sobre el código fuente vigente)

---

## 1. Introducción

### 1.1 Descripción general del sistema
El **Sistema de Gestión Militar** es una aplicación web y API REST diseñada para administrar el personal militar (soldados, suboficiales, oficiales y roles personalizados), sus destinos operativos (cuarteles, compañías y cuerpos del ejército), el catálogo de servicios militares y el historial de servicios asignados y realizados, bajo un esquema de autenticación con JWT y autorización granular basada en roles y permisos (RBAC) con control de jerarquía militar.

### 1.2 Objetivo principal de la aplicación
Brindar un sistema seguro, consistente y auditable que permita registrar, consultar, actualizar, dar de baja lógicamente y asignar personal y recursos militares, garantizando que cada efectivo acceda únicamente a la información y operaciones que su rol, sus permisos y su nivel jerárquico autorizan.

### 1.3 Tecnologías utilizadas
| Categoría | Tecnología / Versión real (`pom.xml`) |
| :--- | :--- |
| Lenguaje y plataforma | Java `21` · Spring Boot `4.0.2` (`spring-boot-starter-parent`) |
| Capa Web y Vistas | Spring Web MVC · Thymeleaf · `thymeleaf-extras-springsecurity6` · Bootstrap 5 · Lucide Icons · Vanilla JS (`fetch` CSR) |
| Seguridad | Spring Security · JWT (`io.jsonwebtoken:jjwt-*` `0.12.6`) · BCrypt (`BCryptPasswordEncoder`) |
| Persistencia | Spring Data JPA / Hibernate · MySQL (`com.mysql:mysql-connector-j`) |
| Mapeo y Validación | MapStruct `1.6.3` · Lombok `1.18.42` · Jakarta Bean Validation (`spring-boot-starter-validation`) |
| Documentación API | Springdoc OpenAPI / Swagger UI `3.2.1` (`/swagger-ui/index.html`) |

### 1.4 Arquitectura general
La aplicación sigue una arquitectura en capas desacoplada:
- **Frontend híbrido (Thymeleaf + CSR `fetch`):** `WebViewController` sirve las pantallas HTML y el menú dinámico; `login.html` y `static/js/gestion-csr.js` consumen la API REST en JSON (`GET`, `POST`, `PUT`, `PATCH`, `DELETE`).
- **API REST JSON:** 9 controladores `@RestController` organizados por recurso (`/api/auth`, `/api/perfil`, `/api/cuarteles`, `/api/companias`, `/api/cuerpos`, `/api/servicios`, `/api/usuarios`, `/api/roles`, `/api/asignaciones`).
- **Servicios de negocio:** 10 clases en `Services/` que implementan validaciones RBAC, jerarquía militar (`NivelJerarquia`), integridad referencial y baja lógica.
- **Persistencia:** 8 repositorios `JpaRepository` sobre MySQL y 8 entidades JPA que heredan de `Identificable` (`id` + `estado`).
- **Manejo global de excepciones:** `ApiExceptionHandler` (JSON `ErrorResponseDTO` para `@RestController`) y `WebExceptionHandler` (`error.html` para vistas).

---

## 2. Análisis de los requerimientos (`Prog.2_1erTP_16_2025`)

A continuación se desglosan todos los requerimientos funcionales y técnicos extraídos del enunciado original `Prog.2_1erTP_16_2025.pdf`, indicando fielmente su estado real en el código actual.

### 2.1 Requerimientos funcionales del enunciado

| ID | Síntesis del requerimiento original (`Prog.2_1erTP_16_2025`) | Funcionalidad esperada | Estado actual |
| :--- | :--- | :--- | :--- |
| **RF-01** | **Soldado / Personal militar:** definido por código único, nombre, apellidos y graduación. | Alta, consulta, edición y baja de efectivos militares con identificador único, nombre, apellido y grado/rango. | **Implementado** *(el código único es `id` y la graduación se modela mediante `RolEntity` + `nivelJerarquia`; además incluye `email` y `contrasenia` para autenticación).* |
| **RF-02** | **Cuarteles:** existen varios cuarteles, cada uno definido por código de cuartel, nombre y ubicación. | Alta, consulta, edición, baja lógica y reactivación de cuarteles con código (`id`), `nombre_cuartel` y `ubicacion`. | **Implementado** |
| **RF-03** | **Cuerpos del Ejército:** diferentes cuerpos (Infantería, Artillería, Caballería, etc.), definidos por código y denominación. | Alta, consulta, edición, baja lógica y reactivación de cuerpos con código (`id`) y `denominacion_cuerpo`. | **Implementado** |
| **RF-04** | **Compañías:** agrupación de soldados, definidas por número de compañía y actividad principal. | Alta, consulta, edición, baja lógica y reactivación de compañías con código/número (`id`) y `actividad_principal`. | **Implementado** |
| **RF-05** | **Servicios:** control de servicios realizados por soldados (correr, limpiar, barrer, guardias, etc.), definidos por código y descripción. | Alta, consulta, edición, baja lógica y reactivación de servicios con `id`, `nombre_servicio`, `descripcion_servicio` y `rango` requerido. | **Implementado** |
| **RF-06** | **Pertenencia a Cuerpo y Compañía:** un soldado pertenece a un único cuerpo y a una única compañía durante todo el servicio militar; sin relación directa entre compañías y cuerpos. | Relación `N:1` de `UsuarioEntity` hacia `CuerpoEntity` y hacia `CompaniaEntity`, sin relación directa entre ambas. | **Parcialmente implementado** *(la cardinalidad `N:1` y la independencia entre Compañía y Cuerpo están implementadas en las entidades, pero el sistema permite reasignar cuerpo/compañía luego de asignados en lugar de bloquear su cambio "durante todo el servicio militar").* |
| **RF-07** | **Destino en Cuartel:** un soldado solo está destinado en un único cuartel (`N:1`). | Relación `N:1` de `UsuarioEntity` hacia `CuartelEntity`, asignación de cuartel y consulta de efectivos por cuartel. | **Implementado** |
| **RF-08** | **Ubicación de Compañías en Cuarteles (N:M):** una compañía puede estar ubicada en varios cuarteles y en un cuartel puede haber varias compañías. | Relación `N:M` persistida y administrable entre cuarteles y compañías (vincular/desvincular y consultar qué compañías operan en cada cuartel). | **Parcialmente implementado** *(existe `@ManyToMany` con `@JoinTable(name = "cuartel_compania")` en `CuartelEntity`/`CompaniaEntity` y el contador `cantidadCompanias` en `CuartelResponseDTO`, pero no existen endpoints, métodos de servicio ni vistas para asociar o desasociar compañías con cuarteles).* |
| **RF-09** | **Realización de Servicios (N:M con fecha):** un soldado realiza varios servicios y un servicio puede ser realizado por varios soldados (independiente de la compañía), siendo significativa la fecha de realización. | Entidad asociativa `RealizaServicioEntity` con `usuario`, `servicio`, `fechaRealizacion`, `observaciones` y `realizado`; asignación, consulta y marcado como realizado. | **Implementado** *(por API REST `POST /api/asignaciones/servicio` se envían `fechaRealizacion` y `observaciones` explícitas; desde la UI `asignarServicio.html` se completa automáticamente la fecha del día actual).* |
| **RF-10** | **Rol Soldado:** solo podrá consultar. | Permisos restringidos a `CONSULTAR` sobre Cuartel, Cuerpo, Compañía y Servicio (acotados a sus propios destinos/servicios), sin permisos de alta/edición/baja. | **Implementado** *(adicionalmente, en su perfil `Home` el soldado puede marcar como realizados los servicios que le fueron asignados).* |
| **RF-11** | **Rol Suboficial:** administrará a los soldados y los servicios. | Gestión (alta, consulta, edición, baja lógica, reactivación) de personal de rango inferior y de servicios, más asignación de destinos/servicios a subordinados. | **Implementado** *(nota operativa: en `DataInitializer` recibe `CUARTEL/COMPANIA/CUERPO_MODIFICAR` para habilitar asignaciones, lo que también permite editar esas 3 entidades salvo ajuste en el módulo de Roles).* |
| **RF-12** | **Rol Oficial:** administrará todo. | Acceso total a todos los recursos y acciones del sistema (24/24 permisos), incluyendo gestión de Roles y Permisos RBAC y reasignaciones masivas. | **Implementado** |

### 2.2 Consignas técnicas del TP original vs. evolución del proyecto

| ID | Consigna original (`Prog.2_1erTP_16_2025`) | Estado actual | Observación real |
| :--- | :--- | :--- | :--- |
| **RT-01** | Abstracción, encapsulamiento, herencia y polimorfismo (POO). | **Implementado** | Clase abstracta `Identificable` (`@MappedSuperclass`) heredada por todas las entidades, encapsulamiento con DTOs/Services, polimorfismo vía interfaces Spring Data / MapStruct / Spring Security. |
| **RT-02** | Persistencia sin BD y E/S exclusivamente por consola (no GUI). | **No implementado** *(reemplazado por evolución)* | El proyecto evolucionó intencionalmente a una aplicación Web + API REST con Spring Boot 4, MySQL (JPA/Hibernate), Thymeleaf y JavaScript `fetch`. |
| **RT-03** | Entregables en GitHub: código fuente, ejecutable `.jar`, documentación Javadoc y diagramas UML (casos de uso y clases en `.png`). | **Parcialmente implementado** | El código fuente está en GitHub y genera `.jar` con Maven (`./mvnw package`), pero no existen actualmente el Javadoc HTML generado ni los diagramas UML `.png` dentro del repositorio. |

> **Capacidades adicionales implementadas (fuera del TP mínimo original):** autenticación JWT (`Bearer` + cookie `HttpOnly`), módulo dinámico de administración de Roles y Permisos (RBAC), baja lógica y reactivación (`estado`), paginación/ordenamiento/filtrado server-side, reasignación masiva de personal, manejo global de errores JSON y documentación interactiva Swagger UI (`/swagger-ui/index.html`).

---

## 3. Documentación de las funcionalidades implementadas

### 3.1 Inicio de sesión, autenticación JWT y cierre de sesión
1. **Qué permite realizar:** Autenticar usuarios activos mediante correo electrónico y contraseña, emitir un token JWT válido por 24 horas (configurable vía `jwt.expiration`) y cerrar sesión de forma segura invalidando cookie y caché.
2. **Requerimientos que satisface:** Soporte de identificación y diferenciación de roles (**RF-10**, **RF-11**, **RF-12**).
3. **Cómo se inicia desde la interfaz:** El usuario accede a `/login` (`templates/login.html`), ingresa `email` y `contrasenia` y presiona **Iniciar Sesión**. Para salir, presiona **Salir** en la barra superior (`POST /logout`).
4. **Controller que recibe la solicitud:**
   - Login JSON: `AuthController.login` (`POST /api/auth/login`). *(También existe `WebViewController.procesarLoginWeb` en `POST /login` como respaldo).*
   - Sesión actual: `AuthController.obtenerMiPerfil` (`GET /api/auth/me`).
   - Cierre de sesión: `WebViewController.logoutWeb` (`@RequestMapping("/logout")`).
5. **Métodos del Service que intervienen:** `UsuariosService.validarLogin(email, contrasenia)` y `JwtService.generarToken(usuario)`. En cada petición posterior, `JwtAuthenticationFilter.doFilterInternal` valida el token con `JwtService.esTokenValido`.
6. **Repository utilizado:** `Repo_Usuarios.findByEmail(cleanEmail)` (y `save` en caso de migración automática desde contraseña legacy a BCrypt).
7. **Entidades participantes:** `UsuarioEntity`, `RolEntity`, `PermisoEntity`.
8. **Respuesta al frontend:** `POST /api/auth/login` devuelve `200 OK` con `AuthResponseDTO` (`token`, `tipo: "Bearer"`, `id`, `email`, `rol`, `nombreCompleto`) y cabecera `Set-Cookie: jwtToken=...; HttpOnly; Path=/`. Si las credenciales son inválidas o el usuario está inactivo, `ApiExceptionHandler` devuelve `401 Unauthorized` con `ErrorResponseDTO`. Al cerrar sesión, `/logout` borra la cookie (`maxAge=0`), limpia `SecurityContextHolder`, agrega encabezados `Cache-Control: no-cache, no-store, must-revalidate` y redirige a `/login?logout`.
9. **Resultado que observa el usuario:** Al autenticar correctamente, el navegador redirige a `/api/home/{id}`; si falla, muestra la alerta de error en el formulario. Al salir, vuelve a `/login` y el botón *Atrás* del navegador no permite reingresar (reforzado por el evento `pageshow` en `navbar.html`).

---

### 3.2 Perfil del usuario (Home) y marcado de servicios realizados
1. **Qué permite realizar:** Visualizar la ficha completa de un efectivo (nombre, apellido, email, rol, cuerpo, cuartel y compañía asignados), consultar su historial de servicios y marcar un servicio pendiente como realizado.
2. **Requerimientos que satisface:** **RF-01**, **RF-06**, **RF-07**, **RF-09**, **RF-10**.
3. **Cómo se inicia desde la interfaz:** Al ingresar al sistema o presionar **Inicio** en el navbar (`/api/home` → `/api/home/{id}`, vista `templates/home.html`), `GestionCSR.initHome(usuarioId)` dispara automáticamente la carga. Para completar un servicio pendiente, el usuario hace clic en el botón **Completar**.
4. **Controller que recibe la solicitud:**
   - Vista HTML: `WebViewController.vistaHome` (`GET /api/home/{id}`).
   - Datos JSON: `HomeController.verDatos` (`GET /api/perfil/{id}`) y `HomeController.verMiPerfil` (`GET /api/perfil`).
   - Completar servicio: `HomeController.completarServicio` (`PATCH /api/perfil/servicios/{id}/completar`).
5. **Métodos del Service que intervienen:** `UsuariosService.obtenerUsuarioLogueado()`, `UsuariosService.obtenerUserPorId(idEjecutor, id)`, `RealizarServicioService.obtenerTodosLosServiciosPorId(id)` y `RealizarServicioService.marcarComoRealizado(id)`.
6. **Repositories utilizados:** `Repo_Usuarios.findById`, `Repo_RealizarServicio.findByUsuarioId` y `Repo_RealizarServicio.findById`/`save`.
7. **Entidades participantes:** `UsuarioEntity`, `RolEntity`, `CuartelEntity`, `CuerpoEntity`, `CompaniaEntity`, `RealizaServicioEntity`, `ServiciosEntity`.
8. **Respuesta al frontend:** `GET /api/perfil/{id}` retorna `200 OK` con `HomeResponseDTO(UsuarioResponseDTO usuario, List<ServicioHistorialDTO> servicios)`. `PATCH /api/perfil/servicios/{id}/completar` retorna `200 OK` con `ServicioHistorialDTO` (`realizado: true`).
9. **Resultado que observa el usuario:** Tarjeta de perfil militar con sus destinos y tabla de historial de servicios (con fecha y estado `Pendiente` / `Realizado`). Al pulsar **Completar**, el servicio cambia a `Realizado` y se actualiza la tabla sin recargar la página.

---

### 3.3 Navegación dinámica según permisos (Navbar RBAC)
1. **Qué permite realizar:** Construir el menú de navegación superior mostrando únicamente los módulos y acciones para los cuales el rol del usuario autenticado posee permiso efectivo.
2. **Requerimientos que satisface:** **RF-10**, **RF-11**, **RF-12** y principio OCP.
3. **Cómo se inicia desde la interfaz:** Automáticamente al renderizar cualquier vista que incluya `templates/fragments/navbar.html`, o vía API en `GET /api/auth/menu`.
4. **Controller que recibe la solicitud:** `GlobalNavbarAdvice.agregarMenuNavbar()` (inyectado automáticamente en todas las respuestas de `WebViewController`) y `AuthController.obtenerMenuDinamico()` (`GET /api/auth/menu`).
5. **Métodos del Service que intervienen:** `NavbarService.obtenerMenu()`, que llama a `UsuariosService.obtenerUsuarioLogueado()` e itera `Recurso.values()` × `Accion.values()` evaluando `usuario.tienePermiso(recurso, accion)`. Agrega la categoría `Asignaciones` si el usuario tiene `MODIFICAR` sobre Cuartel, Compañía, Cuerpo o Servicio.
6. **Repository utilizado:** `Repo_Usuarios.findByEmail` (carga eager de `RolEntity` y sus `PermisoEntity`).
7. **Entidades participantes:** `UsuarioEntity`, `RolEntity`, `PermisoEntity` (y enums `Recurso`, `Accion`).
8. **Respuesta al frontend:** Lista `List<MenuCategoriaDTO>` (cada categoría con su `List<MenuSubItemDTO>`).
9. **Resultado que observa el usuario:** Barra de navegación con desplegables adaptados a su rol (por ejemplo, un Soldado solo ve opciones de *Consultar*, mientras un Oficial ve los 6 recursos completos más *Asignaciones*).

---

### 3.4 Gestión de Cuarteles (CRUD + Baja lógica + Reactivación)
1. **Qué permite realizar:** Listar cuarteles con paginación/filtro/ordenamiento, consultar un cuartel por ID, registrar nuevos cuarteles, editar nombre/ubicación, dar de baja lógica y reactivar registros inactivos.
2. **Requerimientos que satisface:** **RF-02**, **RF-10**, **RF-11**, **RF-12**.
3. **Cómo se inicia desde la interfaz:** Desde el menú **Cuartel** (`/api/cuartel/consultar`, `/agregar`, `/editar?id=X`, `/eliminar?id=X`). En la tabla (`consultarCuartel.html`), `GestionCSR.initTablaCrud` carga los datos y el botón de restaurar reactiva inactivos; en los formularios (`agregarCuartel.html`, `editarCuartel.html`, `eliminarCuartel.html`), `autoWireFormsJson` intercepta el envío.
4. **Controller que recibe la solicitud:**
   - Vistas: `WebViewController.vista{Consultar,Agregar,Editar,Eliminar}Cuartel` (si `editar`/`eliminar` llega sin `id`, redirige a `/api/cuartel/consultar`).
   - API JSON: `CuartelController` (`/api/cuarteles`): `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`, `PATCH /{id}/reactivar`.
5. **Métodos del Service que intervienen:** `CuartelService.listarCuartelesPaginados`, `obtenerCuartelPorId`, `guardarCuartel`, `editarCuartel`, `eliminarCuartel`, `reactivarCuartel`. Reglas: valida permiso `CUARTEL/{ACCION}`, nombre >= 3 caracteres, ubicación no vacía, alcance restringido para usuarios sin `tieneAlcanceGlobal(CUARTEL)` (solo ven su cuartel), bloqueo de baja si es el cuartel propio o si tiene efectivos asignados.
6. **Repositories utilizados:** `Repo_Cuarteles` (`findAll`, `findByEstado`, `findById`, `save`) y `Repo_Usuarios` (`findById`, `findByEmail`, `findByCuartelId`).
7. **Entidades participantes:** `CuartelEntity`, `UsuarioEntity`, `CompaniaEntity`.
8. **Respuesta al frontend:** `Page<CuartelResponseDTO>` (`200`) en listados, `CuartelResponseDTO` (`201` en `POST`, `200` en `GET/PUT/DELETE/PATCH`), o `ErrorResponseDTO` (`400/403/404`).
9. **Resultado que observa el usuario:** Tabla paginada con filtros por estado (`Todos`, `Activos`, `Inactivos`) y ordenamiento; formularios sin campo ID visible en edición; alertas de confirmación o de regla de negocio (por ejemplo, si intenta dar de baja un cuartel con personal asignado).

---

### 3.5 Gestión de Compañías (CRUD + Baja lógica + Reactivación)
1. **Qué permite realizar:** Consultar, crear, modificar, dar de baja lógica y reactivar compañías militares definidas por su actividad principal.
2. **Requerimientos que satisface:** **RF-04**, **RF-10**, **RF-11**, **RF-12**.
3. **Cómo se inicia desde la interfaz:** Menú **Compañía** → vistas `consultarCompania.html`, `agregarCompania.html`, `editarCompania.html`, `eliminarCompania.html` operadas por `gestion-csr.js`.
4. **Controller que recibe la solicitud:** `WebViewController` (vistas HTML) y `CompaniaController` (`/api/companias`: `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`, `PATCH /{id}/reactivar`).
5. **Métodos del Service que intervienen:** `CompaniaService.listarCompaniasPaginadas`, `obtenerCompaniaPorId`, `guardarCompania`, `editarCompania`, `eliminarCompania`, `reactivarCompania`. Reglas: permiso `COMPANIA/{ACCION}`, `actividadPrincipal` >= 3 caracteres, alcance restringido a compañía propia si `!tieneAlcanceGlobal(COMPANIA)`, bloqueo de baja si es la compañía propia o si tiene usuarios asignados.
6. **Repositories utilizados:** `Repo_Companias` (`findAll`, `findByEstado`, `findById`, `save`) y `Repo_Usuarios` (`findById`, `findByEmail`, `findByCompaniaId`).
7. **Entidades participantes:** `CompaniaEntity`, `UsuarioEntity`.
8. **Respuesta al frontend:** `Page<CompaniaResponseDTO>` (`200`) o `CompaniaResponseDTO` (`200`/`201`).
9. **Resultado que observa el usuario:** Listado paginado con estado Activo/Inactivo, edición sin campo ID visible, confirmación de alta/modificación/baja/reactivación o mensaje de error si hay personal asignado.

---

### 3.6 Gestión de Cuerpos del Ejército (CRUD + Baja lógica + Reactivación)
1. **Qué permite realizar:** Administrar los cuerpos/armas del ejército (Infantería, Artillería, etc.) mediante consulta paginada, alta, edición, baja lógica y reactivación.
2. **Requerimientos que satisface:** **RF-03**, **RF-10**, **RF-11**, **RF-12**.
3. **Cómo se inicia desde la interfaz:** Menú **Cuerpo** → `consultarCuerpo.html`, `agregarCuerpo.html`, `editarCuerpo.html`, `eliminarCuerpo.html`.
4. **Controller que recibe la solicitud:** `WebViewController` (vistas) y `CuerpoController` (`/api/cuerpos`: `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`, `PATCH /{id}/reactivar`).
5. **Métodos del Service que intervienen:** `CuerpoService.listarCuerposPaginados`, `obtenerCuerpoPorId`, `guardarCuerpo`, `editarCuerpo`, `eliminarCuerpo`, `reactivarCuerpo`. Reglas: permiso `CUERPO/{ACCION}`, alcance restringido a cuerpo propio si `!tieneAlcanceGlobal(CUERPO)`, bloqueo de baja del cuerpo propio o con efectivos asignados.
6. **Repositories utilizados:** `Repo_Cuerpos` (`findAll`, `findByEstado`, `findById`, `save`) y `Repo_Usuarios` (`findById`, `findByEmail`, `findByCuerpoId`).
7. **Entidades participantes:** `CuerpoEntity`, `UsuarioEntity`.
8. **Respuesta al frontend:** `Page<CuerpoResponseDTO>` (`200`) o `CuerpoResponseDTO` (`200`/`201`).
9. **Resultado que observa el usuario:** Tabla paginada y formularios de alta/edición/baja con alertas en pantalla y respuestas JSON observables en Network.

---

### 3.7 Gestión de Servicios Militares (CRUD + Baja lógica + Reactivación)
1. **Qué permite realizar:** Administrar el catálogo de servicios militares con nombre, descripción operativa y nivel jerárquico requerido (`1` a `3`).
2. **Requerimientos que satisface:** **RF-05**, **RF-10**, **RF-11**, **RF-12**.
3. **Cómo se inicia desde la interfaz:** Menú **Servicio** → `consultarServicio.html`, `agregarServicio.html`, `editarServicio.html`, `eliminarServicio.html`. Los desplegables de nivel jerárquico se cargan dinámicamente desde `NivelJerarquia.values()`.
4. **Controller que recibe la solicitud:** `WebViewController` (vistas + `nivelesJerarquia`) y `ServicioController` (`/api/servicios`: `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`, `PATCH /{id}/reactivar`).
5. **Métodos del Service que intervienen:** `ServicioService.listarServiciosPaginados`, `obtenerServicioPorId`, `guardarServicio`, `editarServicio`, `eliminarServicio`, `reactivarServicio`. Reglas: permiso `SERVICIO/{ACCION}`, nombre >= 3 caracteres, descripción obligatoria, `rango` entre `1` y `3` (`@Min`/`@Max`); usuarios sin alcance global solo listan/consultan servicios que tienen asignados en `realiza_servicio`; no se puede dar de baja un servicio si lo realiza el ejecutor o cualquier otro efectivo.
6. **Repositories utilizados:** `Repo_Servicios`, `Repo_RealizarServicio.findByUsuarioId`, `Repo_Usuarios` (`findById`, `findByEmail`, `findByServiciosRealizados_Servicio_Id`).
7. **Entidades participantes:** `ServiciosEntity`, `RealizaServicioEntity`, `UsuarioEntity`.
8. **Respuesta al frontend:** `Page<ServiciosResponseDTO>` o `ServiciosResponseDTO` (incluyendo `descripcionRango` calculada por `NivelJerarquia`).
9. **Resultado que observa el usuario:** Tabla con badge de nivel requerido (`Soldado / Operativo`, `Suboficial / Intermedio`, `Oficial / Alto Mando`), filtros y formularios de administración.

---

### 3.8 Gestión de Usuarios / Personal Militar
1. **Qué permite realizar:** Consultar el padrón de personal (filtrado automáticamente por jerarquía), registrar nuevos efectivos seleccionando cualquier rol activo de la BD, editar datos personales/rol/contraseña opcional, dar de baja lógica y reactivar cuentas.
2. **Requerimientos que satisface:** **RF-01**, **RF-11**, **RF-12**.
3. **Cómo se inicia desde la interfaz:** Menú **Usuarios** → `consultarUsuario.html`, `agregarUsuario.html`, `editarUsuario.html`, `eliminarUsuario.html`. En alta y edición el `<select>` de roles se puebla desde `RolService.listarRolesActivos(idEjecutor)`.
4. **Controller que recibe la solicitud:** `WebViewController` (vistas + `rolesDisponibles` + `alcanceJerarquicoIntermedio`) y `UsuarioController` (`/api/usuarios`: `GET`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}`, `PATCH /{id}/reactivar`).
5. **Métodos del Service que intervienen:** `UsuariosService.listarUsuariosPaginados`, `obtenerUserPorId`, `guardarUsuario`, `editarUsuario`, `eliminarUsuario`, `reactivarUsuario`.
   - **Reglas de jerarquía:** un usuario de nivel `BASICO` no lista terceros; un usuario de nivel intermedio (ej. Suboficial nivel 2) solo visualiza y administra usuarios con `nivelJerarquia < propio`; nadie puede crear, editar, dar de baja ni reactivar a personal de igual o mayor jerarquía, ni darse de baja a sí mismo.
   - **Gestión de contraseñas:** en alta, si `dto.contrasenia()` es nulo/vacío (como ocurre desde `agregarUsuario.html`), se asigna `app.security.default-user-password` (`12345` por defecto en dev) cifrada con BCrypt; en edición (`editarUsuario.html`), el campo `nuevaPass` es opcional: si queda vacío mantiene el hash actual y si se completa lo reemplaza cifrado con BCrypt.
6. **Repositories utilizados:** `Repo_Usuarios` (`findAll`, `findByEstado`, `findByRol_NivelJerarquiaLessThan`, `findByRol_NivelJerarquiaLessThanAndEstado`, `findById`, `save`), `Repo_Roles.findByNombre`, `Repo_Cuarteles`, `Repo_Cuerpos`, `Repo_Companias`.
7. **Entidades participantes:** `UsuarioEntity`, `RolEntity`, `CuartelEntity`, `CuerpoEntity`, `CompaniaEntity`.
8. **Respuesta al frontend:** `Page<UsuarioResponseDTO>` o `UsuarioResponseDTO` (incluyendo `tipoUsuario`, `nivelJerarquia`, nombres de destinos y lista `nombresServicios`).
9. **Resultado que observa el usuario:** Tabla con legajo, correo, badge dinámico de rol (compatible con roles creados en ejecución), cuartel asignado y estado; formularios de alta/edición sin mostrar el ID en edición.

---

### 3.9 Asignaciones individuales, consulta de asignaciones y reasignación masiva
1. **Qué permite realizar:**
   - **Asignación individual:** destinar un efectivo activo subordinado a un Cuartel, Compañía o Cuerpo, o asignarle un Servicio acorde a su nivel jerárquico.
   - **Consulta de asignaciones:** listar el personal asignado a un Cuartel, Compañía, Cuerpo o Servicio seleccionado.
   - **Reasignación masiva:** trasladar en lote a todo el personal de un Cuartel, Compañía o Cuerpo de origen hacia una unidad destino del mismo tipo.
2. **Requerimientos que satisface:** **RF-06**, **RF-07**, **RF-09**, **RF-11**, **RF-12**.
3. **Cómo se inicia desde la interfaz:** Menú **Asignaciones** → `consultarAsignacion.html`, `asignarCuartel.html`, `asignarCompania.html`, `asignarCuerpo.html`, `asignarServicio.html`, `reasignarAsignaciones.html`. Todos los campos son `<select>` dinámicos poblados desde BD por `WebViewController`.
4. **Controller que recibe la solicitud:**
   - Vistas: `WebViewController.vista{ConsultarAsignaciones,AsignarCuartel,AsignarCompania,AsignarCuerpo,AsignarServicio,Reasignar}`.
   - API JSON: `AsignacionController` (`/api/asignaciones`):
     - `GET /api/asignaciones?idCuartel|idCompania|idCuerpo|idServicio=...`
     - `POST /api/asignaciones/{cuartel|compania|cuerpo|servicio|destinos}`
     - `PATCH /api/asignaciones/reasignar/{cuartel|compania|cuerpo}?idOrigen=&idDestino=`
5. **Métodos del Service que intervienen:**
   - `UsuariosService.obtenerUsuariosPor{Cuartel,Compania,Cuerpo,Servicio}` (filtrados por `filtrarPorJerarquiaEjecutor`) y `asignarDestinos`.
   - `AsignacionService.Asignar{Cuartel,Compania,Cuerpo}`, `asignarServicioConDTO` y `Reasignar{Cuartel,Compania,Cuerpo}`.
   - **Validaciones:** permiso `MODIFICAR` sobre el recurso correspondiente, bloqueo de auto-asignación, `nivelEjecutor > nivelDestino`, coincidencia exacta `servicio.rango == usuario.nivelJerarquia` al asignar un servicio, y existencia de usuarios en origen para traslados masivos.
6. **Repositories utilizados:** `Repo_Usuarios`, `Repo_Cuarteles`, `Repo_Companias`, `Repo_Cuerpos`, `Repo_Servicios`, `Repo_RealizarServicio`.
7. **Entidades participantes:** `UsuarioEntity`, `CuartelEntity`, `CompaniaEntity`, `CuerpoEntity`, `ServiciosEntity`, `RealizaServicioEntity`.
8. **Respuesta al frontend:** `List<UsuarioResponseDTO>` en consultas y reasignaciones masivas (`200`), `UsuarioResponseDTO` en asignaciones de destino (`200`), `ServicioHistorialDTO` en asignación de servicio (`201`).
9. **Resultado que observa el usuario:** En consulta, tabla detallada de efectivos asignados con todos sus destinos y servicios; en asignaciones y traslados, alerta de confirmación indicando el efectivo o la cantidad de efectivos trasladados.

---

### 3.10 Gestión de Roles y Permisos (RBAC dinámico)
1. **Qué permite realizar:** Listar roles paginados, consultar el detalle de permisos de un rol, crear nuevos roles asignando nivel jerárquico y matriz de permisos (`Recurso × Accion`), editar permisos/nivel de roles existentes, dar de baja lógica roles personalizados y reactivarlos.
2. **Requerimientos que satisface:** **RF-12** y extensibilidad de **RF-10** / **RF-11**.
3. **Cómo se inicia desde la interfaz:** Menú **Roles** → `consultarRol.html`, `agregarRol.html`, `editarRol.html`, `eliminarRol.html`.
4. **Controller que recibe la solicitud:** `WebViewController` (vistas + `matrizPermisos`, `Accion.values()`, `NivelJerarquia.values()`, `rolesDisponibles`) y `RolController` (`/api/roles`: `GET`, `GET /{id}`, `GET /permisos`, `POST`, `PUT /{id}`, `DELETE /{id}`, `PATCH /{id}/reactivar`).
5. **Métodos del Service que intervienen:** `RolService.listarRolesPaginados`, `obtenerRolPorId`, `obtenerMatrizPermisos`, `guardarRol`, `editarRol`, `eliminarRol`, `reactivarRol`. Reglas: permiso `ROL/{ACCION}`, normalización automática con prefijo `ROLE_`, unicidad de nombre, imposibilidad de renombrar o dar de baja roles protegidos (`esSistema == true`) e imposibilidad de dar de baja roles con usuarios asociados (`existsByRol_Id`).
6. **Repositories utilizados:** `Repo_Roles`, `Repo_Permisos`, `Repo_Usuarios`.
7. **Entidades participantes:** `RolEntity`, `PermisoEntity`, `UsuarioEntity`.
8. **Respuesta al frontend:** `Page<RolResponseDTO>`, `RolResponseDTO` (con `descripcionJerarquia`, `esSistema` y `nombresPermisos`) o `List<PermisoResponseDTO>`.
9. **Resultado que observa el usuario:** Matriz interactiva de checkboxes de los 24 permisos, consulta rápida de permisos por rol y disponibilidad inmediata de los roles recién creados en los formularios de alta/edición de usuarios.

---

### 3.11 Validaciones y manejo centralizado de errores
1. **Qué permite realizar:** Validar campos obligatorios, formatos (`@Email`, `@Size`, `@Min`, `@Max`, `@NotBlank`, `@NotNull`, `@FutureOrPresent`), reglas de negocio, autenticación y permisos, devolviendo siempre respuestas uniformes.
2. **Requerimientos que satisface:** Transversal a todos los requerimientos (**RF-01** a **RF-12**).
3. **Cómo actúa en el sistema:**
   - Las peticiones JSON inválidas o que violan reglas de negocio lanzan excepciones capturadas por `ApiExceptionHandler` (`@RestControllerAdvice`) o `SecurityConfig` (`AuthenticationEntryPoint`/`AccessDeniedHandler`), devolviendo `ErrorResponseDTO` JSON con código `400`, `401`, `403`, `404`, `405` o `500`.
   - `gestion-csr.js` (`apiFetch`) y `login.html` leen `data.mensaje` del JSON y muestran una alerta roja en pantalla; si reciben `401`, redirigen a `/login`.
   - Los errores al abrir una vista en `WebViewController` son capturados por `WebExceptionHandler` y renderizados en `templates/error.html`.

---

## 4. Relación entre requerimientos y código

| Req. | Controller y Endpoints | Métodos de Service | Repositories | Entidades | Vistas HTML / JS | DTO de Respuesta |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **RF-01** (Personal) | `UsuarioController`: `GET/POST /api/usuarios`, `GET/PUT/DELETE /api/usuarios/{id}`, `PATCH /api/usuarios/{id}/reactivar` | `UsuariosService`: `listarUsuariosPaginados`, `obtenerUserPorId`, `guardarUsuario`, `editarUsuario`, `eliminarUsuario`, `reactivarUsuario` | `Repo_Usuarios`, `Repo_Roles`, `Repo_Cuarteles`, `Repo_Cuerpos`, `Repo_Companias` | `UsuarioEntity`, `RolEntity` | `Gestion/{Consultar,Agregar,Editar,Eliminar}/{...}Usuario.html`, `gestion-csr.js` | `UsuarioResponseDTO`, `Page<UsuarioResponseDTO>` |
| **RF-02** (Cuarteles) | `CuartelController`: `GET/POST /api/cuarteles`, `GET/PUT/DELETE /api/cuarteles/{id}`, `PATCH /{id}/reactivar` | `CuartelService`: `listarCuartelesPaginados`, `obtenerCuartelPorId`, `guardarCuartel`, `editarCuartel`, `eliminarCuartel`, `reactivarCuartel`, `listarCuartelesActivos` | `Repo_Cuarteles`, `Repo_Usuarios` | `CuartelEntity`, `UsuarioEntity` | `Gestion/{Consultar,Agregar,Editar,Eliminar}/{...}Cuartel.html`, `gestion-csr.js` | `CuartelResponseDTO`, `Page<CuartelResponseDTO>` |
| **RF-03** (Cuerpos) | `CuerpoController`: `GET/POST /api/cuerpos`, `GET/PUT/DELETE /api/cuerpos/{id}`, `PATCH /{id}/reactivar` | `CuerpoService`: `listarCuerposPaginados`, `obtenerCuerpoPorId`, `guardarCuerpo`, `editarCuerpo`, `eliminarCuerpo`, `reactivarCuerpo`, `listarCuerposActivos` | `Repo_Cuerpos`, `Repo_Usuarios` | `CuerpoEntity`, `UsuarioEntity` | `Gestion/{Consultar,Agregar,Editar,Eliminar}/{...}Cuerpo.html`, `gestion-csr.js` | `CuerpoResponseDTO`, `Page<CuerpoResponseDTO>` |
| **RF-04** (Compañías) | `CompaniaController`: `GET/POST /api/companias`, `GET/PUT/DELETE /api/companias/{id}`, `PATCH /{id}/reactivar` | `CompaniaService`: `listarCompaniasPaginadas`, `obtenerCompaniaPorId`, `guardarCompania`, `editarCompania`, `eliminarCompania`, `reactivarCompania`, `listarCompaniasActivas` | `Repo_Companias`, `Repo_Usuarios` | `CompaniaEntity`, `UsuarioEntity` | `Gestion/{Consultar,Agregar,Editar,Eliminar}/{...}Compania.html`, `gestion-csr.js` | `CompaniaResponseDTO`, `Page<CompaniaResponseDTO>` |
| **RF-05** (Servicios) | `ServicioController`: `GET/POST /api/servicios`, `GET/PUT/DELETE /api/servicios/{id}`, `PATCH /{id}/reactivar` | `ServicioService`: `listarServiciosPaginados`, `obtenerServicioPorId`, `guardarServicio`, `editarServicio`, `eliminarServicio`, `reactivarServicio`, `listarServiciosActivos` | `Repo_Servicios`, `Repo_RealizarServicio`, `Repo_Usuarios` | `ServiciosEntity`, `RealizaServicioEntity` | `Gestion/{Consultar,Agregar,Editar,Eliminar}/{...}Servicio.html`, `gestion-csr.js` | `ServiciosResponseDTO`, `Page<ServiciosResponseDTO>` |
| **RF-06 / RF-07** (Destinos del soldado) | `AsignacionController`: `GET /api/asignaciones`, `POST /api/asignaciones/{cuartel,compania,cuerpo,destinos}`, `PATCH /api/asignaciones/reasignar/{cuartel,compania,cuerpo}` | `AsignacionService.Asignar*`, `Reasignar*`; `UsuariosService.asignarDestinos`, `obtenerUsuariosPor*` | `Repo_Usuarios`, `Repo_Cuarteles`, `Repo_Companias`, `Repo_Cuerpos` | `UsuarioEntity`, `CuartelEntity`, `CompaniaEntity`, `CuerpoEntity` | `Gestion/Asignar/{asignarCuartel,asignarCompania,asignarCuerpo,reasignarAsignaciones}.html`, `consultarAsignacion.html`, `gestion-csr.js` | `UsuarioResponseDTO`, `List<UsuarioResponseDTO>` |
| **RF-08** (Cuartel ↔ Compañía N:M) | *(Parcial)* Solo lectura del contador en `CuartelController` (`GET /api/cuarteles`) | *(Sin método de vinculación en Services)* | `Repo_Cuarteles`, `Repo_Companias` | `CuartelEntity.companias` ↔ `CompaniaEntity.cuarteles` (`cuartel_compania`) | `consultarCuartel.html` (muestra `cantidadCompanias`) | `CuartelResponseDTO` (`cantidadCompanias`) |
| **RF-09** (Servicios realizados N:M + fecha) | `AsignacionController`: `POST /api/asignaciones/servicio`, `GET /api/asignaciones?idServicio=`; `HomeController`: `GET /api/perfil/{id}`, `PATCH /api/perfil/servicios/{id}/completar` | `AsignacionService.asignarServicioConDTO`, `RealizarServicioService.obtenerTodosLosServiciosPorId`, `marcarComoRealizado` | `Repo_RealizarServicio`, `Repo_Servicios`, `Repo_Usuarios` | `RealizaServicioEntity`, `ServiciosEntity`, `UsuarioEntity` | `asignarServicio.html`, `home.html`, `consultarAsignacion.html`, `gestion-csr.js` | `ServicioHistorialDTO`, `HomeResponseDTO` |
| **RF-10 / RF-11 / RF-12** (Roles, permisos y autenticación) | `AuthController` (`/api/auth/login`, `/me`, `/menu`), `RolController` (`/api/roles`, `/permisos`), `WebViewController` (`/login`, `/logout`, vistas), `GlobalNavbarAdvice` | `RolService`, `NavbarService`, `JwtService`, `UsuariosService.validarLogin`, `DataInitializer` | `Repo_Roles`, `Repo_Permisos`, `Repo_Usuarios` | `RolEntity`, `PermisoEntity`, `UsuarioEntity` | `login.html`, `fragments/navbar.html`, `Gestion/{Consultar,Agregar,Editar,Eliminar}/{...}Rol.html` | `AuthResponseDTO`, `RolResponseDTO`, `PermisoResponseDTO`, `MenuCategoriaDTO` |

---

## 5. Requerimientos pendientes o parcialmente implementados

A continuación se detallan con precisión los puntos que **no están completamente cubiertos** o que presentan matices respecto al enunciado original `Prog.2_1erTP_16_2025`:

### 5.1 Asociación N:M entre Cuarteles y Compañías (`RF-08` — *Parcialmente implementado*)
- **Qué existe actualmente:** Las entidades `CuartelEntity` y `CompaniaEntity` definen la relación `@ManyToMany` con tabla intermedia `cuartel_compania`, y `CuartelResponseDTO` incluye `cantidadCompanias`. `CompaniaRequestDTO` también declara un campo `cuartelId`.
- **Qué falta:** `CompaniaMapper` ignora `cuarteles` (`@Mapping(target = "cuarteles", ignore = true)`), ni `CuartelService` ni `CompaniaService` agregan o quitan relaciones en `cuartel_compania`, y no existen endpoints ni vistas para asignar compañías a uno o varios cuarteles. Por lo tanto, `cantidadCompanias` siempre devuelve `0` salvo carga manual en BD.
- **Qué habría que desarrollar:** Crear endpoints REST (por ejemplo `POST /api/cuarteles/{idCuartel}/companias/{idCompania}` y `DELETE` equivalente, o gestión de lista `idsCuarteles` en `CompaniaService`), los métodos transaccionales correspondientes en `CuartelService`/`CompaniaService` validando permisos RBAC, y un selector múltiple o vista de asignación en el frontend.

### 5.2 Inmutabilidad de Cuerpo y Compañía durante todo el servicio militar (`RF-06` — *Parcialmente implementado*)
- **Qué existe actualmente:** Cada usuario posee una relación `N:1` a un único `CuerpoEntity` y a una única `CompaniaEntity`, sin relación directa entre compañías y cuerpos.
- **Qué falta / diferencia:** El enunciado establece que *"un soldado pertenece a un único cuerpo y a una única compañía, durante todo el servicio militar"*. Actualmente `AsignacionService.AsignarCompania`, `AsignarCuerpo`, `ReasignarCompania` y `ReasignarCuerpo` permiten cambiar el cuerpo o la compañía de un usuario incluso si ya tenía uno asignado.
- **Qué habría que desarrollar (si se desea aplicar estrictamente la regla):** Validar en `AsignacionService` que `usuario.getCuerpo() == null` y `usuario.getCompania() == null` antes de asignar (lanzando `ReglaNegocioException` si ya están establecidos) y restringir las reasignaciones masivas solo a Cuarteles.

### 5.3 Selección de fecha y observaciones desde la interfaz de asignación de servicios (`RF-09` — *Detalle funcional de UI*)
- **Qué existe actualmente:** La entidad `RealizaServicioEntity` y el endpoint `POST /api/asignaciones/servicio` (`AsignacionServicioRequestDTO`) soportan `fechaRealizacion` y `observaciones` completas.
- **Qué falta en la UI:** `templates/Gestion/Asignar/asignarServicio.html` solo contiene los desplegables `usuarioId` e `idServicio`; `gestion-csr.js` completa automáticamente `fechaRealizacion` con la fecha actual y `observaciones: null`.
- **Qué habría que desarrollar:** Agregar `<input type="date" name="fechaRealizacion">` y `<input type="text" name="observaciones">` en `asignarServicio.html` para poder planificar servicios a fechas futuras y cargar observaciones desde la interfaz web (la lógica en `gestion-csr.js` ya lee ambos campos si están presentes).

### 5.4 Separación fina de permisos del rol Suboficial (`RF-11` — *Matiz operativo*)
- **Qué existe actualmente:** `DataInitializer` otorga a `ROLE_SUBOFICIAL` los permisos `CUARTEL_MODIFICAR`, `COMPANIA_MODIFICAR` y `CUERPO_MODIFICAR` para permitirle asignar destinos a soldados.
- **Qué falta / matiz:** Como los endpoints `PUT /api/cuarteles/{id}`, `PUT /api/companias/{id}` y `PUT /api/cuerpos/{id}` validan esos mismos permisos, un Suboficial puede además editar datos de cuarteles/compañías/cuerpos, cuando el TP limitaba al Suboficial a administrar soldados y servicios.
- **Qué habría que desarrollar:** Introducir un recurso dedicado `Recurso.ASIGNACION` (o una acción específica `ASIGNAR`) en el modelo RBAC para separar la facultad de asignar destinos de la facultad de editar entidades maestras.

### 5.5 Consignas académicas originales no aplicadas en el repositorio (`RT-02` y `RT-03`)
- **Consola y persistencia en memoria/archivos (`RT-02` — *No implementado por cambio de arquitectura*):** Reemplazado por la evolución a Spring Boot Web/REST + MySQL.
- **Entregables documentales (`RT-03` — *Parcialmente implementado*):** Falta generar y versionar (si la cátedra los exige) el Javadoc HTML (`./mvnw javadoc:javadoc`), los diagramas UML de casos de uso y de clases en `.png` y el artefacto `.jar` compilado (`./mvnw clean package`).

---

## 6. Conclusión

El sistema cumple en un **alto grado funcional** con el dominio planteado en `Prog.2_1erTP_16_2025`: están plenamente operativos los 5 módulos de entidades principales (Personal/Soldados, Cuarteles, Cuerpos, Compañías y Servicios), el control de servicios realizados con fecha, las asignaciones de destino `N:1`, el perfil con historial de servicios y la segregación de acceso entre Soldado, Suboficial y Oficial — superando además el alcance base del TP con una API REST JSON unificada, autenticación JWT, RBAC dinámico extensible desde la interfaz, bajas lógicas, paginación y Swagger UI.

Las brechas identificadas con transparencia respecto al enunciado original son acotadas y puntuales: la falta de endpoints/vistas para administrar la relación `N:M` ya modelada en `cuartel_compania` (**RF-08**), la posibilidad actual de reasignar cuerpo/compañía frente a la inmutabilidad estricta del enunciado (**RF-06**), la carga manual de fecha/observaciones en `asignarServicio.html` y la inclusión de diagramas UML/Javadoc en el repositorio (**RT-03**).
