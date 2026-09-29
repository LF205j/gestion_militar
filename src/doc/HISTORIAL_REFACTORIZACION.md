# 📜 Bitácora de Refactorización y Arquitectura: Sistema de Roles y Permisos (RBAC)

**Fecha:** 14 de Septiembre, 2026  
**Proyecto:** Gestión Militar – Ministerio de Defensa  
**Materia:** Programación 2 (INSPT - UTN)  

---

## 🎯 Objetivo de la Refactorización
Migrar el sistema de permisos desde un modelo rígido y acoplado basado en interfaces (`CapacidadGestion...` implementadas en entidades JPA) hacia una arquitectura moderna, escalable y profesional basada en **RBAC (Role-Based Access Control)** alineada con los principios **SOLID**.

---

## 🏛️ Justificación Teórica (Para Presentar al Profesor)

El diseño anterior rompía múltiples principios de diseño orientado a objetos:

1. **S - Single Responsibility Principle (Responsabilidad Única):**
   * *Problema:* Las entidades `Oficial` y `Suboficial` representaban a la persona en la base de datos pero a la vez contenían validaciones de DTOs ajenos (`CuartelRequestDTO`), `System.out.println` de consola y lógica de negocio.
   * *Solución:* Las entidades solo gestionan su estado. La validación de permisos y reglas de negocio residen en la capa de Servicios.

2. **I - Interface Segregation Principle (Segregación de Interfaces):**
   * *Problema:* `Suboficial` implementaba interfaces de capacidades donde muchos métodos quedaban vacíos (`{}`) porque un suboficial no debía realizar esas operaciones.
   * *Solución:* Se eliminaron las interfaces sobrecargadas. Ahora los permisos son atómicos (`Recurso` + `Accion`).

3. **L - Liskov Substitution Principle (Sustitución de Liskov):**
   * *Problema:* Si un servicio recibía `Suboficial` como una `CapacidadGestion...`, los métodos vacíos o sin comportamiento rompían el contrato esperado.
   * *Solución:* Todo usuario es evaluado por sus permisos y jerarquía militar real, garantizando comportamiento consistente.

4. **O - Open/Closed Principle (Abierto / Cerrado):**
   * *Problema:* Los servicios utilizaban `if (ejecutor instanceof CapacidadGestion...)`. Agregar un nuevo rango militar obligaba a modificar todos los servicios existentes y crear nuevas interfaces.
   * *Solución:* Agregar un nuevo rol (ej: `SARGENTO`, `GENERAL`) ahora se hace en la base de datos asignando permisos, **sin tocar una sola línea de código Java**.

5. **D - Dependency Inversion Principle (Inversión de Dependencias):**
   * *Problema:* Dependencia directa de clases concretas y casteos manuales (`instanceof`).
   * *Solución:* Dependencia de abstracciones (`tienePermiso(Recurso, Accion)` y `nivelJerarquia`).

---

## 🛠️ Cambios Implementados en Esta Sesión

### 1. Enums de Dominio (`com.defensa.gestion_militar.Enum`)
* `Recurso`: `CUARTEL`, `CUERPO`, `COMPANIA`, `SERVICIO`, `USUARIO`.
* `Accion`: `CONSULTAR`, `CREAR`, `MODIFICAR`, `BORRAR`.

### 2. Entidades y Repositorios (`Entity` y `Repositorios`)
* **`Permiso`:** Atributos `id`, `nombre` (único), `recurso` (Enum), `accion` (Enum).
* **`Repo_Permisos`:** Métodos `findByRecursoAndAccion` y `findByNombre`.
* **`Rol`:** Atributos `id`, `nombre`, `nivelJerarquia` (3: Oficial, 2: Suboficial, 1: Soldado) y `@ManyToMany Set<Permiso> permisos`.
* **`Repo_Roles`:** Método `findByNombre`.
* **`Usuario`:** Relación `@ManyToOne Rol rol` y método helper delegado:
  ```java
  public boolean tienePermiso(Recurso recurso, Accion accion) {
      return this.rol != null && this.rol.tienePermiso(recurso, accion);
  }
  ```

### 3. DTOs y Mappers (MapStruct)
* `PermisoRequestDTO`, `PermisoResponseDTO` y `PermisoMapper`.
* `RolRequestDTO`, `RolResponseDTO` y `RolMapper`.
* Actualizado `UsuarioMapper` para mapear `tipoUsuario` directamente desde `rol.nombre`.

### 4. Seguridad (`JwtService`)
* Se eliminó el `instanceof` para obtener el rol del usuario en el token JWT:
  ```java
  String rol = (usuario.getRol() != null) ? usuario.getRol().getNombre() : "ROLE_SOLDADO";
  ```

### 5. Servicios 100% Refactorizados
Todos los servicios ahora validan con `ejecutor.tienePermiso(...)` y aplican sus reglas de negocio específicas:
* **`CuartelService`:** Valida permisos y que un usuario no pueda borrar su propio cuartel asignado.
* **`CuerpoService`:** Valida permisos y que un usuario no elimine su cuerpo asignado.
* **`CompaniaService`:** Valida permisos y regla de no auto-eliminación de compañía.
* **`ServicioService`:** Valida permisos y que un usuario no elimine un servicio que tenga asignado realizar.
* **`UsuariosService`:** 
  * Unificado: no requiere métodos duplicados para suboficiales.
  * Valida regla de **Jerarquía Militar**: un usuario solo puede crear, editar o dar de baja a usuarios de **rango estrictamente menor** (`nivelEjecutor > nivelObjetivo`).
* **`AsignacionService`:** Valida permisos por recurso y verifica que el nivel del servicio asignado coincida con la jerarquía del rol del usuario.
* **`RealizarServicioService`:** Se mantiene simple ya que es una acción operativa propia de cualquier usuario asignado.

---

## 🛠️ Sesión 2: Desacoplamiento de Entidades y Correcciones Críticas (20 de Septiembre, 2026)

### 6. Concretización y Limpieza de la Entidad `Usuario` (`Entity/Usuario.java`)
* Se removió la condición de clase abstracta (`public abstract class Usuario` $\rightarrow$ `public class Usuario extends Identificable`).
* Se eliminaron las anotaciones de herencia reliquia de JPA (`@Inheritance(strategy = InheritanceType.SINGLE_TABLE)` y `@DiscriminatorColumn(name = "tipo_usuario")`), ya que todo el personal es ahora modelado de forma homogénea mediante la relación con `Rol`.
* Se eliminaron las interfaces `CapacidadServicio` y `CapacidadVerSusDatos`.
* Se eliminó el método abstracto `public abstract void mostrarMenu()`.
* Se añadieron `@NoArgsConstructor` y `@AllArgsConstructor` de Lombok para permitir la correcta instanciación por JPA y código.

### 7. Unificación de Instanciación en `UsuariosService` (`Services/UsuariosService.java`)
* En el método `guardarUsuario()`, se eliminó la bifurcación condicional que instanciaba clases inexistentes (`new Oficial()`, `new Suboficial()`, `new Soldado()`).
* Ahora se instancia directamente la entidad unificada:
  ```java
  Usuario entidad = new Usuario();
  entidad.setNombre(dto.nombre());
  entidad.setApellido(dto.apellido());
  entidad.setEmail(dto.email());
  entidad.setContrasenia(passwordEncoder.encode(dto.contrasenia()));
  entidad.setRol(rolAAsignar);
  ```

### 8. Limpieza de Imports en `JwtService` (`Services/JwtService.java`)
* Se eliminaron los imports huérfanos de `Oficial` y `Suboficial` que rompían la compilación.

### 9. Migración Definitiva de `CuerpoService` (`Services/CuerpoService.java`)
* Se eliminaron todas las referencias a `instanceof CapacidadGestionCuerpo`.
* Todos sus métodos (`obtenerCuerpoPorId`, `guardarCuerpo`, `editarCuerpo`, `eliminarCuerpo`) ahora validan permisos mediante la tupla atómica:
  * `ejecutor.tienePermiso(Recurso.CUERPO, Accion.CONSULTAR)`
  * `ejecutor.tienePermiso(Recurso.CUERPO, Accion.CREAR)`
  * `ejecutor.tienePermiso(Recurso.CUERPO, Accion.MODIFICAR)`
  * `ejecutor.tienePermiso(Recurso.CUERPO, Accion.BORRAR)`
* Se añadió la regla de negocio para evitar que un usuario elimine el cuerpo militar al que pertenece actualmente.

### 10. Corrección de Asignación de Roles en `AuthController` (`Controllers/AuthController.java`)
* Se corrigió la generación del nombre de rol en las respuestas de `/login` y `/me`.
* Se sustituyó la lógica de reflexión de clase (`"ROLE_" + usuario.getClass().getSimpleName().toUpperCase()`, la cual producía `"ROLE_USUARIO"`) por la extracción dinámica del rol real asignado en base de datos:
  ```java
  String rol = (usuario.getRol() != null) ? usuario.getRol().getNombre() : "ROLE_SOLDADO";
  ```
  Esto garantiza que el cliente reciba `ROLE_OFICIAL`, `ROLE_SUBOFICIAL` o `ROLE_SOLDADO` y Spring Security no rechace las peticiones.

---

## 🛠️ Sesión 3: Inicialización, Navbar Dinámico OCP y Estabilización de Build (22 de Septiembre, 2026)

### 11. Implementación de `DataInitializer` (Seeder Automático de BD) (`Security/DataInitializer.java`)
* Se implementó la clase `DataInitializer` anotada con `@Component` e implementando `CommandLineRunner` para ejecutarse en el arranque de la aplicación.
* **Carga de Permisos:** Se automatizó la creación de los 19 permisos atómicos combinando `Recurso` $\times$ `Accion` (ej: `CUARTEL_CONSULTAR`, `USUARIO_CREAR`, etc.).
* **Carga de Roles:** Se configuraron y persistieron los 3 roles del sistema con sus permisos respectivos:
  * `ROLE_OFICIAL` (Nivel 3): Posee todos los permisos del sistema.
  * `ROLE_SUBOFICIAL` (Nivel 2): Permisos de consulta y gestión operativa (creación/modificación de soldados y servicios).
  * `ROLE_SOLDADO` (Nivel 1): Permisos estrictos de solo lectura (`CONSULTAR`).
* **Usuario Inicial Administrador:** Si no existe, se crea automáticamente `admin@defensa.gob.ar` con contraseña `12345` codificada con BCrypt y rol `ROLE_OFICIAL`.
* **Migración de Datos Huérfanos:** Asignación automática de `ROLE_SOLDADO` a cualquier usuario preexistente en la base de datos que tuviera `id_rol == null`.

### 12. Configuración de Sincronización de Base de Datos (`application.properties`)
* Se agregó la propiedad `spring.jpa.hibernate.ddl-auto=update` para garantizar la actualización automática de las tablas relacionales (`permiso`, `rol`, `rol_permisos`, etc.) sin pérdida de datos.

### 13. Arquitectura del Navbar Dinámico con Principio Abierto/Cerrado (OCP / SOLID)
* **Enums Enriquecidos (`Enum/Recurso.java` y `Enum/Accion.java`):**
  * Se añadieron métodos semánticos (`getTitulo()`, `getSlug()`, `getLabel()`, `getAccionPath()`) para desacoplar las URLs y títulos visibles de la lógica de código.
* **DTOs de Navegación Inmutables (`DTOs/Response`):**
  * `MenuSubItemDTO`: Record con `label` y `url`.
  * `MenuCategoriaDTO`: Record con `titulo` y la lista de sub-ítems permitidos.
* **`NavbarService` (`Services/NavbarService.java`):**
  * Se eliminó cualquier condicional basado en nombres de roles (`ROLE_OFICIAL`, `ROLE_SUBOFICIAL`).
  * Implementa un algoritmo genérico que itera dinámicamente sobre `Recurso.values()` y `Accion.values()`, consultando únicamente `usuario.tienePermiso(recurso, accion)`. Cumple 100% con el **Principio Abierto/Cerrado (OCP)**: si en el futuro se añade un nuevo recurso o permiso, el menú se actualiza automáticamente sin tocar el servicio.
* **Delegación de Portal en `Rol` (`Entity/Rol.java`):**
  * Se agregó el método `getRutaPortal()` que determina la URL base según `nivelJerarquia` (`/api/oficial`, `/api/suboficial`, `/api/soldado`).
* **`GlobalNavbarAdvice` (`Controllers/GlobalNavbarAdvice.java`):**
  * Se creó un `@ControllerAdvice` que inyecta automáticamente el modelo `menuNavbar` en todas las vistas de Thymeleaf para el usuario autenticado.
* **Vista Desacoplada (`templates/fragments/navbar.html`):**
  * Se refactorizó la plantilla Thymeleaf para iterar sobre `${menuNavbar}`, renderizando dinámicamente las categorías desplegables y opciones permitidas sin bloques condicionales fijos por rol.

### 14. Corrección de Controladores Web (`Controllers/LoginWebController.java`)
* Se normalizó el endpoint de logout a `@RequestMapping("/logout")` para aceptar peticiones tanto GET como POST de forma transparente, eliminando conflictos de importación y tipado con `RequestMethod`.

### 15. Estabilización de Build y Compatibilidad con JDKs Modernas (`pom.xml`)
* **Lombok en JDKs Recientes (JDK 21/24+):**
  * Se actualizó `lombok.version` a `1.18.42` para corregir la incompatibilidad fatal con el compilador de Java (`java.lang.ExceptionInInitializerError: com.sun.tools.javac.code.TypeTag :: UNKNOWN`).
* **Resolución de Conflicto MapStruct vs Lombok Builder en Herencia (`Identificable`):**
  * Al heredar `id` desde `@MappedSuperclass Identificable`, el `@Builder` de Lombok no incluía el setter de `id`, provocando errores de compilación en MapStruct (`Unknown property "id" in result type *.Builder`).
  * Se configuró el argumento del compilador `<compilerArg>-Amapstruct.disableBuilders=true</compilerArg>` en `maven-compiler-plugin`, obligando a MapStruct a usar constructores y setters convencionales.
  * Se actualizaron los mappers (`CuartelMapper`, `ServiciosMapper`, `PermisoMapper`, `UsuarioMapper`, `UsuarioRegistroMapper`) asegurando la compilación limpia sin advertencias.

---

## 🛠️ Sesión 4: Refactorización Integral de Modelos/Entidades, Sincronización JPA y Estabilización de Inicio (23 de Septiembre, 2026)

### 16. Limpieza y Reorganización del Dominio de Negocio (`Model/`)
* **Corrección de Ciclo de Herencia:**
  * Se corrigió la auto-referencia cíclica accidental en `IdentificableModel.java` (`Cycle detected: the type IdentificableModel cannot extend/implement itself`).
* **Jerarquía Unificada:**
  * Todos los modelos de negocio (`CompaniaModel`, `CuartelModel`, `CuerpoModel`, `PermisoModel`, `RealizaServicioModel`, `RolModel`, `ServiciosModel`, `UsuarioModel`) ahora extienden de `IdentificableModel` sin duplicar el atributo `id`.
  * Se limpió el boilerplate de getters y setters redundantes, delegando la generación a anotaciones Lombok.
* **Modelo Intermedio N:M:**
  * Se creó `RolPermisoModel.java` para representar de forma explícita en el dominio la relación Muchos a Muchos entre roles y permisos militares.

### 17. Estandarización Sufijo `*Entity` en Capa de Persistencia (`Entity/`)
* Se renombraron todas las entidades JPA para diferenciarlas inequívocamente de los modelos de dominio:
  * `CompaniaEntity`, `CuartelEntity`, `CuerpoEntity`, `PermisoEntity`, `RealizaServicioEntity`, `RolEntity`, `ServiciosEntity`, `UsuarioEntity`.
* **Propagación Exhaustiva en Todo el Sistema:**
  * **Repositorios:** Actualización de tipos genéricos en `Repo_Companias`, `Repo_Cuarteles`, `Repo_Cuerpos`, `Repo_Permisos`, `Repo_RealizarServicio`, `Repo_Roles`, `Repo_Servicios`, `Repo_Usuarios`.
  * **Mappers MapStruct:** Actualización de firmas en todos los mappers de entidad a DTO y viceversa.
  * **Servicios:** Ajuste de tipos en `JwtService`, `NavbarService`, `CompaniaService`, `CuartelService`, `CuerpoService`, `ServicioService`, `RealizarServicioService`, `UsuariosService`.
  * **Controladores:** Migración en `AuthController`, `HomeController`, `LoginWebController`, `OficialController`, `SuboficialController`.
  * **Seguridad:** Adaptación en `DataInitializer`, `JwtAuthenticationFilter` y `GestionMilitarApplication`.

### 18. Diagnóstico y Resolución de Errores de Compilación y Runtime

#### A. Desincronización de Caché en VS Code (Language Server JDT LS)
* **Síntoma:** Tras ejecutar `./mvnw clean compile` con resultado `[INFO] BUILD SUCCESS`, VS Code mostraba "Problems (94)" y marcaba en rojo los mappers generados en `target/generated-sources`.
* **Causa:** El Language Server de Java en VS Code retiene diagnósticos en memoria de archivos no abiertos en el editor. Al abrir un archivo (`CompaniaMapperImpl.java`), los errores se limpiaban en tiempo real.
* **Solución:** Recompilación limpia y reinicio del espacio de trabajo del Language Server (`Java: Clean Java Language Server Workspace -> Restart and delete`).

#### B. Error de Formato de Bytecode (`ClassFormatError: Duplicate method name "toEntity"`)
* **Síntoma:** `java.lang.ClassFormatError: Duplicate method name "toEntity" with signature "(LCuartelRequestDTO;)LCuartelEntity;" in class file CuartelMapperImpl.class`.
* **Causa:** Recompilación incremental en caliente efectuada por Spring Boot DevTools / VS Code sobre `.class` generados previamente por MapStruct en `target/classes`, corrompiendo la tabla de métodos del bytecode binario.
* **Solución:** Limpieza completa de la carpeta de salida mediante `./mvnw clean compile`.

#### C. Conflicto DDL en MySQL con Tabla Intermedia (`rol_permisos`)
* **Síntoma:** Error al iniciar Hibernate:
  ```text
  alter table rol_permisos add column id bigint not null auto_increment
  [Incorrect table definition; there can be only one auto column and it must be defined as a key]
  ```
* **Causa:** Se había creado `RolPermisoEntity` con `@Entity` y `@Table(name = "rol_permisos")` heredando de `Identificable` (`@Id id`). Sin embargo, en MySQL `rol_permisos` ya existía como tabla de unión Many-to-Many generada por `@JoinTable` en `RolEntity`. MySQL rechaza agregar una columna `AUTO_INCREMENT` a una tabla existente sin definirla simultáneamente como clave primaria.
* **Solución:** Se retiraron las anotaciones `@Entity`, `@Table` y `@Column` de `RolPermisoEntity.java`. La relación se gestiona de manera transparente y nativa a través de `@ManyToMany @JoinTable` en `RolEntity.java`.

#### D. Bucle Infinito y `StackOverflowError` en `toString()`
* **Síntoma:** Riesgo de recursión infinita en la serialización/impresión de entidades bidireccionales en consola.
* **Solución:** Se agregó `@ToString(exclude = { "historialDeUso" })` en `ServiciosEntity.java` y se verificaron las exclusiones bidireccionales en todas las demás entidades.

#### E. Silenciamiento de Advertencias de Compilación en MapStruct
* **Causa:** Advertencias `Unmapped target properties` en los métodos de actualización `updateEntity`.
* **Solución:** Se añadieron ignores explícitos en `CuartelMapper`, `CuerpoMapper`, `CompaniaMapper` y `ServiciosMapper` para propiedades no editables vía formulario (`usuarios`, `companias`, `cuarteles`, `historialDeUso`).

#### F. Flujo de Login Silencioso y Sincronización de Credenciales
* **Síntoma:** Al ingresar el usuario `admin@defensa.gob.ar`, la pantalla no mostraba error pero tampoco redirigía al panel principal (`/api/home/{id}`).
* **Causas y Soluciones:**
  1. **Visualización de Errores en `login.html`:** Se incorporó el bloque de alerta Thymeleaf `<div th:if="${error}">` para reflejar visualmente credenciales incorrectas.
  2. **Garantía del Admin en `DataInitializer.java`:** Se modificó la inicialización para que `admin@defensa.gob.ar` sea forzado/actualizado en cada inicio con contraseña `12345` codificada con BCrypt y rol `ROLE_OFICIAL`.
  3. **Compatibilidad en `UsuariosService.validarLogin`:** Se agregó `.trim()` para sanear el correo y soporte para detectar contraseñas históricas en texto plano en MySQL, autenticándolas y migrándolas automáticamente al formato BCrypt.
  4. **Seguridad en Navegación Web:** Registro explícito en `SecurityContextHolder` al autenticar en `LoginWebController` y agregado de comprobación nula en `HomeController` para historiales de servicio.

#### G. Conflicto de Puerto 8080 Ocupado
* **Síntoma:** `Web server failed to start. Port 8080 was already in use`.
* **Causa:** Proceso residual de Tomcat/Java ejecutándose en segundo plano en Windows.
* **Solución:** Terminación del proceso mediante PowerShell (`Stop-Process -Id (Get-NetTCPConnection -LocalPort 8080).OwningProcess -Force`).

---

## 🛠️ Sesión 5: Migración a Controladores por Recurso (OCP) y Desacoplamiento de Roles en Capa Web (26 de Septiembre, 2026)

### 19. Desacoplamiento de la Capa de Controladores (Open/Closed Principle)
* **Problema diagnosticado:** Existían controladores acoplados rígidamente a nombres de roles (`OficialController`, `SuboficialController`, `SoldadoController`). Si la organización creaba un nuevo rol o rango militar (`SARGENTO`, `CORONEL`, `MEDICO`), obligaba a modificar el software, duplicar endpoints y crear nuevos controladores, violando el Principio Abierto/Cerrado (**OCP**) y el principio de Responsabilidad Única (**SRP**).
* **Solución arquitectónica:**
  * Se crearon controladores modulares por **Entidad / Recurso**:
    * `CuartelController` (`/api/cuartel/*`): Gestiona operaciones sobre cuarteles.
    * `CompaniaController` (`/api/compania/*`): Gestiona operaciones sobre compañías.
    * `CuerpoController` (`/api/cuerpo/*`): Gestiona operaciones sobre cuerpos militares.
    * `ServicioController` (`/api/servicio/*`): Gestiona operaciones sobre servicios militares.
    * `UsuarioController` (`/api/usuario/*`): Gestiona operaciones sobre usuarios/personal.
    * `AsignacionController` (`/api/asignacion/*`): Gestiona traslados y asignaciones operativas.
  * Se deprecaron y desactivaron `OficialController`, `SuboficialController` y `SoldadoController`.
  * **Autorización limpia y universal:** Todos los endpoints están disponibles universalmente para cualquier usuario autenticado; la autorización de cada acción (`CREAR`, `MODIFICAR`, `BORRAR`, `CONSULTAR`) se valida dinámicamente en la capa de servicios mediante `ejecutor.tienePermiso(recurso, accion)`.

### 20. Actualización de Rutas en NavbarService y Plantillas
* **Navbar Dinámico Universal:** Se simplificó la construcción de URLs en `NavbarService`: ahora genera rutas limpias `/api/{recurso.slug}/{accion.slug}` sin depender de prefijos por rol (`/api/oficial`).
* **Sección de Asignaciones Dinámica:** Se incorporó en el Navbar la categoría de asignaciones condicional a los permisos de modificación del usuario.
* **Seguridad Spring Security:** Se actualizó `SecurityConfig` para proteger `/api/**` con `.authenticated()`, delegando el control granular de permisos a la capa de servicios RBAC.
* **Plantillas Thymeleaf:** Se actualizaron las referencias de formularios y enlaces hacia las nuevas rutas universales de recursos (`/api/cuartel/...`, `/api/compania/...`, etc.).

---

## 🛠️ Sesión 6: Unificación de Vistas en `templates/Gestion/` (26 de Septiembre, 2026)

### 21. Reorganización y Poblado de Vistas por Operación (`templates/Gestion/`)
* **Eliminación de la duplicidad por roles:** Se eliminó la necesidad de mantener carpetas separadas `Oficial/`, `Suboficial/` y `Soldado/` en la capa de presentación. Las vistas ahora residen de manera unificada y modular bajo `src/main/resources/templates/Gestion/`:
  * **`Agregar/`:** `agregarCuartel.html`, `agregarCompania.html`, `agregarCuerpo.html`, `agregarServicio.html`, `agregarUsuario.html`.
  * **`Consultar/`:** `consultarCuartel.html`, `consultarCompania.html`, `consultarCuerpo.html`, `consultarServicio.html`, `consultarUsuario.html`, `consultarAsignacion.html`.
  * **`Editar/`:** `editarCuartel.html`, `editarCompania.html`, `editarCuerpo.html`, `editarServicio.html`, `editarUsuario.html`.
  * **`Eliminar/`:** `eliminarCuartel.html`, `eliminarCompania.html`, `eliminarCuerpo.html`, `eliminarServicio.html`, `eliminarUsuario.html`.
  * **`Asignar/`:** `asignarCuartel.html`, `asignarCompania.html`, `asignarCuerpo.html`, `asignarServicio.html`, `reasignarAsignaciones.html`.
* **Sincronización Total con Controladores:** Todos los controladores modulares (`CuartelController`, `CompaniaController`, `CuerpoController`, `ServicioController`, `UsuarioController`, `AsignacionController`) retornan de forma consistente las rutas normalizadas (`"Gestion/..."`), asegurando portabilidad multiplataforma y consistencia semántica.

### 22. Centralización de Estilos en `gestion.css` y Limpieza de HTMLs (Clean Code & DRY)
* **Principio DRY (Don't Repeat Yourself):** Se desacopló la presentación visual de la estructura semántica de las vistas HTML, resolviendo la saturación de estilos inline y etiquetas `<style>` dispersas.
* **Hoja de Estilos Centralizada (`static/css/gestion.css`):**
  * Se concentraron todos los patrones visuales y componentes del sistema militar: contenedores y tarjetas (`.militar-card`, `.profile-card`, `.tarjeta-principal`), cabeceras temáticas (`.profile-header`, `.danger`, `.warning`), grupos de formulario (`.militar-input-group`, `.info-box`, `.input-estilizado`), botones de acción, grillas de filtro, tablas de asignación (`.results-table`, `.badge-rol`) y controles dinámicos de reasignación (`.tipo-btn`).
  * Disponible en `src/main/resources/static/css/gestion.css` (servida de forma nativa por Spring Boot) y reflejada en `src/main/resources/templates/Gestion/css/gestion.css`.
* **Erradicación de Bloques `<style>` en Plantillas:**
  * Se eliminaron por completo las etiquetas `<style>` que sobrecargaban `editarUsuario.html`, `consultarAsignacion.html` y `reasignarAsignaciones.html`.
* **Vinculación Universal:** Las 26 plantillas de `Gestion/` incorporaron el enlace centralizado `<link rel="stylesheet" th:href="@{/css/gestion.css}">`.
* **Reubicación de `consultarAsignacion.html`:** Se trasladó semánticamente desde `Gestion/Asignar/` a `Gestion/Consultar/`, actualizando los endpoints en `AsignacionController.java` (`paginaConsultaMultiple` y `procesarConsulta`).

---

## 🛠️ Sesión 7: Módulo Integral de Administración de Roles y Matriz de Permisos RBAC (27 de Septiembre, 2026)

### 23. Incorporación del Recurso `ROL` al Vocabulario de Dominio
* Se incorporó `ROL("Roles", "rol")` en `Enum/Recurso.java`.
* Gracias al diseño OCP de `NavbarService.java`, la categoría **"Roles"** con sus sub-ítems (`Consultar`, `Agregar`, `Editar`, `Eliminar`) se genera de manera 100% automática sin alterar la lógica de navegación.

### 24. Sincronización Automática en `DataInitializer`
* Se automatizó la creación de los permisos atómicos del recurso Rol (`ROL_CONSULTAR`, `ROL_CREAR`, `ROL_MODIFICAR`, `ROL_BORRAR`).
* Se actualizó la inicialización para garantizar que `ROLE_OFICIAL` sincronice y reciba todos los permisos del sistema (incluyendo los nuevos) en cada arranque.

### 25. Capa de Negocio y Controladores: `RolService` y `RolController`
* **`RolService`:** Implementa la lógica de autorización RBAC (`tienePermiso(Recurso.ROL, ...)`), creación de roles, asignación de permisos, protección contra borrado de roles base del sistema (`ROLE_OFICIAL`, `ROLE_SUBOFICIAL`, `ROLE_SOLDADO`) e integridad relacional con usuarios asociados (`existsByRol_Id`).
* **`RolController`:** Expone las rutas REST/Web bajo `/api/rol/*` (`consultar`, `agregar`, `editar`, `eliminar`).
* **Matriz de Permisos:** Se diseñó el método `obtenerMatrizPermisos()` que estructura los permisos en `Map<Recurso, Map<Accion, PermisoEntity>>` para renderizar grillas interactivas en Thymeleaf.

### 26. Vistas de Administración (`templates/Gestion/`)
* **`Consultar/consultarRol.html`:** Listado completo con badges de jerarquía militar, cantidad de permisos asignados, buscador rápido por ID y acciones de edición/baja.
* **`Agregar/agregarRol.html`:** Formulario de alta con asignación interactiva mediante cuadrícula de permisos (*checkboxes* con botones de selección/deselección masiva).
* **`Editar/editarRol.html`:** Selector dinámico de rol y precarga de los permisos actuales del rol seleccionado para modificación en tiempo real.
* **`Eliminar/eliminarRol.html`:** Formulario de baja segura con confirmación y alertas de validación.

---

## 🛠️ Sesión 8: Componentización Integral con Thymeleaf Fragments y Tablas SaaS (27 de Septiembre, 2026)

### 27. Arquitectura de Fragmentos Reutilizables (`templates/fragments/`)
* Se crearon y desacoplaron 5 fragmentos atómicos transversales a todo el sistema:
  * **`alertas.html` (`alertas_sistema`):** Renderiza mensajes de éxito (`${mensaje}`) y error (`${error}`) con consistencia de estilos.
  * **`encabezado.html` (`encabezado_gestion`):** Título de módulo, subtítulo y botón de acción principal `+ Nuevo [Recurso]`.
  * **`table.html` (`columna_acciones`, `fila_vacia`):** Acciones de fila (✏️ Lápiz para editar, 🗑️ Tacho para eliminar con hover suave) y mensaje de listado vacío.
  * **`cardFormulario.html` (`header_formulario`, `botones_formulario`):** Contenedor unificado para operaciones de alta y modificación.
  * **`cardEliminacion.html` (`card_eliminacion`):** Confirmación de baja segura de registros con soporte para ID precargado o ingreso manual.

### 28. Modernización de Controladores y Vistas de Consulta (Patrón CRUD Dashboard)
* **Controladores actualizados:** `CuartelController`, `CompaniaController`, `CuerpoController`, `ServicioController` y `UsuarioController` ahora envían la lista completa de entidades al modelo en sus endpoints `@GetMapping("/consultar")`.
* **Soporte de Navegación Contextual:** Los endpoints `@GetMapping("/editar")` y `@GetMapping("/eliminar")` reciben el parámetro opcional `id`, precargando la entidad seleccionada directamente desde la tabla de consulta.
* **Eliminación masiva de CSS inline:** Se refactorizaron las 20+ plantillas bajo `templates/Gestion/` (`Agregar/`, `Consultar/`, `Editar/`, `Eliminar/`, `Asignar/`) erradicando estilos en línea y unificando el diseño bajo `static/css/gestion.css`.

---

## 🛠️ Sesión 9: Blindaje del Navbar, Fondo Táctico Unificado y Optimización de Vistas (27 de Septiembre, 2026)

### 29. Aislamiento y Rediseño del Navbar Militar (`navbar.html` y `navbar.css`)
* **Erradicación de Colisiones CSS:** Se eliminaron las reglas obsoletas en `Home.css` que sobreescribían el menú (`gap: 30px`, `.btn-logout` circular de 38px) y causaban el desborde a dos líneas.
* **Aislamiento BEM:** Se crearon clases únicas (`.navbar-militar-*`) inmunes a Bootstrap 5 (`flex-wrap: wrap`) y estilos de terceros.
* **Aumento de Presencia y Legibilidad:**
  * Altura de la barra optimizada (padding `0.65rem 0`, ~56px de alto).
  * Tipografía ampliada (`0.92rem`, peso 600, color `#e2e8f0` con hover blanco brillante).
  * Escudo ampliado a 26px y texto del logo a `1.18rem` con enlace directo a `/api/home`.
  * Botón de cierre de sesión rediseñado como botón de acción con icono y etiqueta de texto legible.

### 30. Fondo Oscuro Táctico Global y Tipografía de Alto Contraste
* **Fondo Unificado en Toda la Aplicación:** Se definió el fondo oscuro táctico de fibra de carbono (`radial-gradient` + `carbon-fibre.png`) en el `body` de `gestion.css`.
* **Vistas de "Agregar", "Editar", "Eliminar" y "Asignar":** Se configuró `.area-gestion-militar` como `background: transparent !important`, eliminando el fondo gris claro `#f4f7f6` que tapaba el degradado militar.
* **Encabezado Blanco de Alto Contraste:** Se blindaron los encabezados en `encabezado.html` con `color: #ffffff !important` y subtítulo `#cbd5e1 !important`. Se corrigió `consultarRol.html` para unificar su encabezado con el componente oficial.

### 31. Rediseño Completo de la Vista de Asignaciones (`consultarAsignacion.html`)
* **Eliminación del Cuello de Botella Grid:** Se removió `.profile-card` (tope de 600px) y `.profile-body` (grilla interna de 250px) que comprimían los formularios.
* **Grilla de 4 Columnas:** Se implementó `.tarjeta-filtro-asignacion` con grilla responsiva de 4 campos horizontales (**ID Cuartel**, **ID Compañía**, **ID Cuerpo**, **ID Servicio**).
* **Tabla de Resultados SaaS:** Se adaptó a `.tarjeta-tabla-saas` con `.tabla-moderna`, badges de jerarquía y estado de lista vacía.

---

## 🛠️ Sesión 10: Bajas Lógicas, Paginación y Filtros Dinámicos (28 de Septiembre, 2026)

### 32. Atributo `estado` y Soporte de Bajas Lógicas
* **Herencia en `Identificable.java`:** Se incorporó el atributo `Boolean estado = true` con anotación `@Column(name = "estado", nullable = false, columnDefinition = "boolean default true")` y `@PrePersist` para garantizar que toda entidad persista con estado activo.
* **Refactorización de Servicios para Soft-Delete:** En `CuartelService`, `CompaniaService`, `CuerpoService`, `ServicioService`, `UsuariosService` y `RolService`, los métodos de eliminación fueron migrados a bajas lógicas (`setEstado(false)`), preservando la trazabilidad histórica e integridad referencial en la base de datos.
* **Endpoints y Métodos de Reactivación:** Se implementaron flujos de reactivación (`setEstado(true)`) para dar de alta nuevamente entidades dadas de baja lógica.

### 33. Paginación Server-Side y Filtros en Vistas de Consulta
* **Paginación Dinámica (10 registros por página):** Integración con `Pageable`, `PageRequest.of(page, 10, sort)` y `Page<T>` en repositorios (`findAll(Pageable)` y `findByEstado(Boolean, Pageable)`).
* **Filtros de Estado y Criterio de Ordenamiento:** Incorporación en los controladores de parámetros `estado` (Todos, Activo/1, Inactivo/0), `sortBy` y `sortDir` para ordenamiento dinámico por campos del recurso.
* **Componente de Paginación en Vistas:** Se actualizaron `consultarCuartel.html`, `consultarCompania.html`, `consultarCuerpo.html`, `consultarServicio.html`, `consultarUsuario.html` y `consultarRol.html` con formularios de filtrado rápido y barra de navegación con botones Anterior, Siguiente y números de página.

---

## 🛠️ Sesión 11: Integridad Relacional, Jerarquía Militar y Alcance por Rango (28 de Septiembre, 2026)

### 34. Restricciones de Integridad y Bloqueo de Eliminación de Recursos Ligados
* **Validación de Dependencias Activas:** Se implementaron bloqueos en la eliminación de Cuarteles, Compañías, Cuerpos y Servicios si existen usuarios u otras dependencias operativas asociadas activas (`repoUsuarios.findBy...`), evitando dejar personal militar huérfano.
* **Políticas de Reasignación:** Soporte para la transferencia y reasignación de personal militar a otro recurso antes de permitir la baja del recurso afectado.
* **Bloqueo de Auto-Asignación:** Se blindó `AsignacionService` para impedir que un usuario se auto-asigne o desasigne recursos a sí mismo, garantizando la cadena de mando.

### 35. Reglas de Negocio por Jerarquía Militar (Suboficial y Soldado)
* **Alcance de Suboficiales (`ROLE_SUBOFICIAL`):**
  * En `consultarUsuario.html`, los Suboficiales tienen su alcance acotado exclusivamente al personal de rango `SOLDADO`.
  * Bloqueo estricto en servicios para impedir que un Suboficial intente crear, modificar, asignar recursos o dar de baja a un Oficial (`ROLE_OFICIAL` o nivel >= 3).
* **Alcance Restringido de Soldados (`ROLE_SOLDADO`):**
  * Los soldados únicamente visualizan en las pantallas de consulta su propio Cuartel, su Compañía, su Cuerpo y sus Servicios asignados, protegiendo información confidencial del resto de la fuerza.
  * **Cartel de Aviso Militar:** Se diseñó el componente `.aviso-perfil-militar` en `gestion.css` con fondo degradado y tipografía cian/blanca de alto contraste para notificar de manera clara las restricciones de alcance según la normativa.
* **Resolución de Error 500 en Perfil:** Se flexibilizó `UsuariosService.obtenerUserPorId` permitiendo que cualquier militar autenticado consulte su propio perfil (`ejecutor.getId().equals(objetivo.getId())`).

---

## 🛠️ Sesión 12: Limpieza de UI en Login y Aprovisionamiento Completo del Oficial (28 de Septiembre, 2026)

### 36. Depuración de la Interfaz de Login (`login.html`)
* **Remoción de Opciones Inactivas:** Se eliminó el bloque `.form-options` que contenía el checkbox *"Recordarme"* y el enlace *"¿Olvidaste tu contraseña?"*.
* **Remoción de Registro Público:** Se eliminó el texto *"¿No tienes una cuenta? Regístrate aquí"*, garantizando que el alta de credenciales militares se realice exclusivamente por los canales jerárquicos autorizados.
* **Normalización de Tags:** Limpieza de etiquetas `<html lang="es">` duplicadas y unificación del título de la pestaña a *"Gestión Militar - Iniciar Sesión"*.

### 37. Aprovisionamiento Automático de Recursos y Permisos a Oficial (`DataInitializer.java`)
* **24 Permisos Atómicos Sincronizados:** Sincronización asegurada de todos los 24 permisos (`Recurso` × `Accion`) sobre `ROLE_OFICIAL` con jerarquía 3 y estado activo.
* **Aprovisionamiento Base:** Creación garantizada de Cuartel base (*"Cuartel General Libertador"*), Cuerpo base (*"Comando de Estado Mayor"*), Compañía base (*"Comando y Operaciones Estratégicas"*) y Servicios escalonados por rango (Nivel 3: *Comando y Dirección Operativa*, Nivel 2: *Supervisión y Logística*, Nivel 1: *Guardia de Prevención*).
* **Asignación Integral al Oficial:** Al usuario `admin@defensa.gob.ar` y a todos los usuarios con rol Oficial se les asigna automáticamente Cuartel, Compañía y Cuerpo Militar (resolviendo las leyendas *"Sin asignar"* en su ficha).
* **Asignación de Servicio de Mando:** Se registra automáticamente un servicio de jerarquía Nivel 3 en estado realizado para todo Oficial, resolviendo la notificación de *"Este usuario no tiene servicios asignados actualmente"*.
* **Consistencia en Usuarios de Prueba:** Se actualizó la carga inicial para garantizar recursos asignados a los usuarios de prueba Suboficial (`suboficial@defensa.gob.ar`) y Soldado (`soldado@defensa.gob.ar`).

---

## ⚠️ Observaciones Pendientes y Deuda Técnica Detectada

### 38. Deficiencia en Carteles y Feedback Visual en Asignaciones
* **Diagnóstico:** Al realizar una asignación operativa (`/api/asignacion/asignar/*`), el usuario final no visualiza el cartel de confirmación o error en pantalla.
* **Causa Identificada:** Discordancia entre los atributos cargados por `AsignacionController` (`mensajeExito`, `mensajeError`) y las variables evaluadas por el componente centralizado de plantillas `alertas.html` (`${mensaje}`, `${error}`).
* **Mejora Requerida:** Estandarizar `alertas.html` para unificar soporte de variables (`${mensaje != null ? mensaje : mensajeExito}`) y asegurar que todo formulario de asignación comunique claramente el resultado exitoso o la causa exacta del rechazo.

### 39. Ausencia de DTO Response en Métodos de Negocio y Controladores
* **Diagnóstico:** Diversos métodos en la capa de servicios (notablemente `AsignacionService` con firmas `void`: `AsignarCuartel`, `AsignarCompania`, `AsignarCuerpo`, `AsignarServicio`) y operaciones de persistencia no retornan un DTO de Respuesta estructurado que refleje lo cargado/actualizado.
* **Causa Identificada:** Falta de implementación de DTOs de salida específicos (ej: `AsignacionResponseDTO` o retorno del `UsuarioResponseDTO` actualizado) que certifiquen el nuevo estado de la entidad tras la operación.
* **Mejora Requerida:** Refactorizar los métodos de servicio y controladores para que, en lugar de retornar `void` o tipos primitivos, devuelvan un `DTO Response` detallando los datos cargados (ID usuario, recurso asignado, nombre del recurso, fecha de operación y estado), maximizando la trazabilidad tanto en la API como en las vistas web.

---

## 📌 Estado de los Próximos Pasos

* [x] **Crear `DataInitializer` (Seeder):** Completado el 22/9/2026.
* [x] **Configuración en `application.properties`:** Completado el 22/9/2026 y optimizado el 23/9/2026.
* [x] **Navbar Dinámico RBAC (OCP):** Diseñado e implementado el 22/9/2026.
* [x] **Estandarización de `*Entity` y modelos:** Completado el 23/9/2026.
* [x] **Estabilización de compilación con MapStruct y Lombok:** Completado el 23/9/2026.
* [x] **Resolución de conflictos DDL y autenticación en Login:** Completado el 23/9/2026.
* [x] **Prueba integral de arranque y login exitoso:** Verificado el 23/9/2026.
* [x] **Migración a Controladores por Recurso (OCP):** Completado el 26/9/2026.
* [x] **Unificación de Vistas en `templates/Gestion/` (26 archivos):** Completado el 26/9/2026.
* [x] **Centralización de Estilos en `gestion.css` y Limpieza de `<style>`:** Completado el 26/9/2026.
* [x] **Módulo Integral de Roles y Matriz de Permisos RBAC:** Completado el 27/9/2026.
* [x] **Componentización con Thymeleaf Fragments y Tablas SaaS:** Completado el 27/9/2026.
* [x] **Blindaje del Navbar, Fondo Táctico Global y Rediseño de Asignaciones:** Completado el 27/9/2026.
* [x] **Implementación de Bajas Lógicas (Soft-Delete) con atributo `estado`:** Completado el 28/9/2026.
* [x] **Paginación server-side (10 registros) y filtros dinámicos:** Completado el 28/9/2026.
* [x] **Restricciones de jerarquía militar e integridad relacional:** Completado el 28/9/2026.
* [x] **Depuración de UI en pantalla de login (`login.html`):** Completado el 28/9/2026.
* [x] **Aprovisionamiento de recursos y permisos completos al Oficial:** Completado el 28/9/2026.
* [ ] **Incorporación de carteles/banners de feedback en asignaciones:** Pendiente de resolver en vistas y controladores de asignación.
* [ ] **Retorno de DTO Response en métodos de negocio:** Pendiente de refactorizar firmas de métodos en servicios para retornar lo cargado.
* [ ] **Eliminar carpetas legacy obsoletas (`Oficial`, `Suboficial`, `Soldado`) y paquete `Capacidad`:** Pendiente tras verificación de usuario.







