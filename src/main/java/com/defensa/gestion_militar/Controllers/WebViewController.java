package com.defensa.gestion_militar.Controllers;

import com.defensa.gestion_militar.DTOs.Request.*;
import com.defensa.gestion_militar.DTOs.Response.*;
import com.defensa.gestion_militar.Entity.PermisoEntity;
import com.defensa.gestion_militar.Entity.RolEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.NivelJerarquia;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Services.*;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Controlador único para despachar vistas HTML (Thymeleaf) y sesión web (/login, /logout).
 * No duplica endpoints de escritura ni lógica de negocio: todas las consultas y operaciones
 * CRUD se consumen en JSON desde los @RestController por recurso (/api/cuarteles, /api/usuarios, etc.).
 */
@Controller
public class WebViewController {

    @Autowired
    private UsuariosService usuariosService;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private CuartelService cuartelService;
    @Autowired
    private CompaniaService companiaService;
    @Autowired
    private CuerpoService cuerpoService;
    @Autowired
    private ServicioService servicioService;
    @Autowired
    private RolService rolService;

    @Value("${jwt.expiration:86400000}")
    private long jwtExpirationMs;

    private void cargarContextoConsulta(Model model, Recurso recurso) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        boolean puedeModificar = usuario.tienePermiso(recurso, Accion.MODIFICAR);
        boolean puedeBorrar = usuario.tienePermiso(recurso, Accion.BORRAR);
        model.addAttribute("soloLectura", !puedeModificar && !puedeBorrar);
        model.addAttribute("alcanceRestringido", !usuario.tieneAlcanceGlobal(recurso));
        model.addAttribute("alcanceJerarquicoIntermedio",
                usuario.getNivelJerarquia() > NivelJerarquia.BASICO.getNivel()
                        && usuario.getNivelJerarquia() < NivelJerarquia.COMANDO.getNivel());
    }

    // ==========================================
    // LOGIN / LOGOUT WEB
    // ==========================================

    @GetMapping("/login")
    public String mostrarLogin() {
        return "login";
    }

    @PostMapping("/login")
    public String procesarLoginWeb(@RequestParam String email,
            @RequestParam String contrasenia,
            HttpServletResponse response) {
        UsuarioEntity usuario = usuariosService.validarLogin(email, contrasenia);
        String token = jwtService.generarToken(usuario);

        Cookie jwtCookie = new Cookie("jwtToken", token);
        jwtCookie.setHttpOnly(true);
        jwtCookie.setPath("/");
        jwtCookie.setMaxAge((int) Math.max(60, jwtExpirationMs / 1000));
        response.addCookie(jwtCookie);

        var authorities = List.of(new SimpleGrantedAuthority(usuario.getNombreRol()));
        var authToken = new UsernamePasswordAuthenticationToken(usuario.getEmail(), null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authToken);

        return "redirect:/api/home/" + usuario.getId();
    }

    @RequestMapping("/logout")
    public String logoutWeb(HttpServletRequest request, HttpServletResponse response) {
        Cookie jwtCookie = new Cookie("jwtToken", "");
        jwtCookie.setHttpOnly(true);
        jwtCookie.setPath("/");
        jwtCookie.setMaxAge(0);
        response.addCookie(jwtCookie);

        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }

        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        return "redirect:/login?logout";
    }

    // ==========================================
    // VISTAS: HOME
    // ==========================================

    @GetMapping("/api/home")
    public String vistaHomeInicio() {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        return "redirect:/api/home/" + usuario.getId();
    }

    @GetMapping("/api/home/{id}")
    public String vistaHome(@PathVariable Long id, Model model) {
        model.addAttribute("usuarioId", id);
        return "home";
    }

    // ==========================================
    // VISTAS: CUARTEL
    // ==========================================

    @GetMapping("/api/cuartel/consultar")
    public String vistaConsultarCuarteles(Model model) {
        cargarContextoConsulta(model, Recurso.CUARTEL);
        return "Gestion/Consultar/consultarCuartel";
    }

    @GetMapping("/api/cuartel/agregar")
    public String vistaAgregarCuartel(Model model) {
        model.addAttribute("nuevoCuartel", new CuartelRequestDTO());
        model.addAttribute("targetAction", "/api/cuartel/agregar");
        return "Gestion/Agregar/agregarCuartel";
    }

    @GetMapping("/api/cuartel/editar")
    public String vistaEditarCuartel(@RequestParam(value = "id", required = false) Long id, Model model) {
        if (id == null) {
            return "redirect:/api/cuartel/consultar";
        }
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        CuartelResponseDTO dto = cuartelService.obtenerCuartelPorId(usuario.getId(), id);
        model.addAttribute("cuartelDto", dto);
        model.addAttribute("targetAction", "/api/cuartel/editar");
        return "Gestion/Editar/editarCuartel";
    }

    @GetMapping("/api/cuartel/eliminar")
    public String vistaEliminarCuartel(@RequestParam(value = "id", required = false) Long id, Model model) {
        if (id == null) {
            return "redirect:/api/cuartel/consultar";
        }
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        CuartelResponseDTO c = cuartelService.obtenerCuartelPorId(usuario.getId(), id);
        String detalle = "Cuartel: " + c.nombreCuartel() + " (ID: #" + c.id() + ")";
        model.addAttribute("id", id);
        model.addAttribute("detalleElemento", detalle);
        model.addAttribute("targetAction", "/api/cuartel/eliminar");
        return "Gestion/Eliminar/eliminarCuartel";
    }

    // ==========================================
    // VISTAS: COMPAÑÍA
    // ==========================================

    @GetMapping("/api/compania/consultar")
    public String vistaConsultarCompanias(Model model) {
        cargarContextoConsulta(model, Recurso.COMPANIA);
        return "Gestion/Consultar/consultarCompania";
    }

    @GetMapping("/api/compania/agregar")
    public String vistaAgregarCompania(Model model) {
        model.addAttribute("nuevaCompania", new CompaniaRequestDTO());
        model.addAttribute("targetAction", "/api/compania/agregar");
        return "Gestion/Agregar/agregarCompania";
    }

    @GetMapping("/api/compania/editar")
    public String vistaEditarCompania(@RequestParam(value = "id", required = false) Long id, Model model) {
        if (id == null) {
            return "redirect:/api/compania/consultar";
        }
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        CompaniaResponseDTO dto = companiaService.obtenerCompaniaPorId(usuario.getId(), id);
        model.addAttribute("companiaDto", dto);
        model.addAttribute("targetAction", "/api/compania/editar");
        return "Gestion/Editar/editarCompania";
    }

    @GetMapping("/api/compania/eliminar")
    public String vistaEliminarCompania(@RequestParam(value = "id", required = false) Long id, Model model) {
        if (id == null) {
            return "redirect:/api/compania/consultar";
        }
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        CompaniaResponseDTO c = companiaService.obtenerCompaniaPorId(usuario.getId(), id);
        String detalle = "Compañía: " + c.actividadPrincipal() + " (ID: #" + c.id() + ")";
        model.addAttribute("id", id);
        model.addAttribute("detalleElemento", detalle);
        model.addAttribute("targetAction", "/api/compania/eliminar");
        return "Gestion/Eliminar/eliminarCompania";
    }

    // ==========================================
    // VISTAS: CUERPO
    // ==========================================

    @GetMapping("/api/cuerpo/consultar")
    public String vistaConsultarCuerpos(Model model) {
        cargarContextoConsulta(model, Recurso.CUERPO);
        return "Gestion/Consultar/consultarCuerpo";
    }

    @GetMapping("/api/cuerpo/agregar")
    public String vistaAgregarCuerpo(Model model) {
        model.addAttribute("nuevoCuerpo", new CuerpoRequestDTO());
        model.addAttribute("targetAction", "/api/cuerpo/agregar");
        return "Gestion/Agregar/agregarCuerpo";
    }

    @GetMapping("/api/cuerpo/editar")
    public String vistaEditarCuerpo(@RequestParam(value = "id", required = false) Long id, Model model) {
        if (id == null) {
            return "redirect:/api/cuerpo/consultar";
        }
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        CuerpoResponseDTO dto = cuerpoService.obtenerCuerpoPorId(usuario.getId(), id);
        model.addAttribute("cuerpoDto", dto);
        model.addAttribute("targetAction", "/api/cuerpo/editar");
        return "Gestion/Editar/editarCuerpo";
    }

    @GetMapping("/api/cuerpo/eliminar")
    public String vistaEliminarCuerpo(@RequestParam(value = "id", required = false) Long id, Model model) {
        if (id == null) {
            return "redirect:/api/cuerpo/consultar";
        }
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        CuerpoResponseDTO c = cuerpoService.obtenerCuerpoPorId(usuario.getId(), id);
        String detalle = "Cuerpo: " + c.denominacionCuerpo() + " (ID: #" + c.id() + ")";
        model.addAttribute("id", id);
        model.addAttribute("detalleElemento", detalle);
        model.addAttribute("targetAction", "/api/cuerpo/eliminar");
        return "Gestion/Eliminar/eliminarCuerpo";
    }

    // ==========================================
    // VISTAS: SERVICIO
    // ==========================================

    @GetMapping("/api/servicio/consultar")
    public String vistaConsultarServicios(Model model) {
        cargarContextoConsulta(model, Recurso.SERVICIO);
        return "Gestion/Consultar/consultarServicio";
    }

    @GetMapping("/api/servicio/agregar")
    public String vistaAgregarServicio(Model model) {
        model.addAttribute("nuevoServicio", new ServiciosRequestDTO());
        model.addAttribute("nivelesJerarquia", NivelJerarquia.values());
        model.addAttribute("targetAction", "/api/servicio/agregar");
        return "Gestion/Agregar/agregarServicio";
    }

    @GetMapping("/api/servicio/editar")
    public String vistaEditarServicio(@RequestParam(value = "id", required = false) Long id, Model model) {
        if (id == null) {
            return "redirect:/api/servicio/consultar";
        }
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        ServiciosResponseDTO dto = servicioService.obtenerServicioPorId(usuario.getId(), id);
        model.addAttribute("servicioDto", dto);
        model.addAttribute("nivelesJerarquia", NivelJerarquia.values());
        model.addAttribute("targetAction", "/api/servicio/editar");
        return "Gestion/Editar/editarServicio";
    }

    @GetMapping("/api/servicio/eliminar")
    public String vistaEliminarServicio(@RequestParam(value = "id", required = false) Long id, Model model) {
        if (id == null) {
            return "redirect:/api/servicio/consultar";
        }
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        ServiciosResponseDTO s = servicioService.obtenerServicioPorId(usuario.getId(), id);
        String detalle = "Servicio: " + s.nombreServicio() + " (ID: #" + s.id() + ")";
        model.addAttribute("id", id);
        model.addAttribute("detalleElemento", detalle);
        model.addAttribute("targetAction", "/api/servicio/eliminar");
        return "Gestion/Eliminar/eliminarServicio";
    }

    // ==========================================
    // VISTAS: USUARIO
    // ==========================================

    @GetMapping("/api/usuario/consultar")
    public String vistaConsultarUsuarios(Model model) {
        cargarContextoConsulta(model, Recurso.USUARIO);
        return "Gestion/Consultar/consultarUsuario";
    }

    @GetMapping("/api/usuario/agregar")
    public String vistaAgregarUsuario(Model model) {
        UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
        model.addAttribute("rolesDisponibles", rolService.listarRolesActivos(usuarioLogueado.getId()));
        model.addAttribute("targetAction", "/api/usuario/agregar");
        model.addAttribute("usuarioDto", new UsuarioRegistradoRequestDTO());
        return "Gestion/Agregar/agregarUsuario";
    }

    @GetMapping("/api/usuario/editar")
    public String vistaEditarUsuario(@RequestParam(value = "id", required = false) Long id, Model model) {
        if (id == null) {
            return "redirect:/api/usuario/consultar";
        }
        UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
        UsuarioResponseDTO dto = usuariosService.obtenerUserPorId(usuarioLogueado.getId(), id);
        model.addAttribute("rolesDisponibles", rolService.listarRolesActivos(usuarioLogueado.getId()));
        model.addAttribute("usuarioDto", dto);
        model.addAttribute("targetAction", "/api/usuario/editar");
        return "Gestion/Editar/editarUsuario";
    }

    @GetMapping("/api/usuario/eliminar")
    public String vistaEliminarUsuario(@RequestParam(value = "id", required = false) Long id, Model model) {
        if (id == null) {
            return "redirect:/api/usuario/consultar";
        }
        UsuarioEntity usuarioLogueado = usuariosService.obtenerUsuarioLogueado();
        UsuarioResponseDTO u = usuariosService.obtenerUserPorId(usuarioLogueado.getId(), id);
        String detalle = u != null
                ? u.nombre() + " " + u.apellido() + " (" + u.email() + ") - Rango: " + u.tipoUsuario()
                : null;
        model.addAttribute("id", id);
        model.addAttribute("detalleElemento", detalle);
        model.addAttribute("targetAction", "/api/usuario/eliminar");
        return "Gestion/Eliminar/eliminarUsuario";
    }

    // ==========================================
    // VISTAS: ROL
    // ==========================================

    @GetMapping("/api/rol/consultar")
    public String vistaConsultarRoles(Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        model.addAttribute("rolesDisponibles", rolService.listarTodosLosRoles(usuario.getId()));
        return "Gestion/Consultar/consultarRol";
    }

    @GetMapping("/api/rol/agregar")
    public String vistaAgregarRol(Model model) {
        model.addAttribute("matrizPermisos", rolService.obtenerMatrizPermisos());
        model.addAttribute("acciones", Accion.values());
        model.addAttribute("nivelesJerarquia", NivelJerarquia.values());
        model.addAttribute("targetAction", "/api/rol/agregar");
        return "Gestion/Agregar/agregarRol";
    }

    @GetMapping("/api/rol/editar")
    public String vistaEditarRol(@RequestParam(value = "id", required = false) Long id, Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        List<RolEntity> listaRoles = rolService.listarEntidadesRoles(usuario.getId());
        model.addAttribute("rolesDisponibles", listaRoles);
        model.addAttribute("matrizPermisos", rolService.obtenerMatrizPermisos());
        model.addAttribute("acciones", Accion.values());
        model.addAttribute("nivelesJerarquia", NivelJerarquia.values());
        model.addAttribute("targetAction", "/api/rol/editar");

        if (id != null) {
            RolEntity rol = rolService.obtenerEntidadPorId(usuario.getId(), id);
            model.addAttribute("rolSeleccionado", rol);
            Set<Long> permisosIds = rol.getPermisos().stream()
                    .map(PermisoEntity::getId)
                    .collect(Collectors.toSet());
            model.addAttribute("rolPermisosIds", permisosIds);
        }
        return "Gestion/Editar/editarRol";
    }

    @GetMapping("/api/rol/editar/{id}")
    public String vistaEditarRolPorRuta(@PathVariable Long id) {
        return "redirect:/api/rol/editar?id=" + id;
    }

    @GetMapping("/api/rol/eliminar")
    public String vistaEliminarRol(@RequestParam(value = "id", required = false) Long id, Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        List<RolResponseDTO> listaRoles = rolService.listarTodosLosRoles(usuario.getId());
        model.addAttribute("rolesDisponibles", listaRoles);
        model.addAttribute("idSeleccionado", id);
        model.addAttribute("targetAction", "/api/rol/eliminar");
        return "Gestion/Eliminar/eliminarRol";
    }

    @GetMapping("/api/rol/eliminar/{id}")
    public String vistaEliminarRolPorRuta(@PathVariable Long id) {
        return "redirect:/api/rol/eliminar?id=" + id;
    }

    // ==========================================
    // VISTAS: ASIGNACIONES
    // ==========================================

    @GetMapping("/api/asignacion/consultar")
    public String vistaConsultarAsignaciones(Model model) {
        model.addAttribute("asignacionDto", new AsignacionRequestDTO());
        model.addAttribute("cuartelesDisponibles", cuartelService.listarCuartelesActivos());
        model.addAttribute("companiasDisponibles", companiaService.listarCompaniasActivas());
        model.addAttribute("cuerposDisponibles", cuerpoService.listarCuerposActivos());
        model.addAttribute("serviciosDisponibles", servicioService.listarServiciosActivos());
        return "Gestion/Consultar/consultarAsignacion";
    }

    @GetMapping("/api/asignacion/asignar/cuartel")
    public String vistaAsignarCuartel(Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        model.addAttribute("asignacionDto", new AsignacionRequestDTO());
        model.addAttribute("usuariosDisponibles", usuariosService.listarUsuariosActivosAsignables(usuario.getId()));
        model.addAttribute("cuartelesDisponibles", cuartelService.listarCuartelesActivos());
        model.addAttribute("targetAction", "/api/asignacion/asignar/cuartel");
        return "Gestion/Asignar/asignarCuartel";
    }

    @GetMapping("/api/asignacion/asignar/compania")
    public String vistaAsignarCompania(Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        model.addAttribute("asignacionDto", new AsignacionRequestDTO());
        model.addAttribute("usuariosDisponibles", usuariosService.listarUsuariosActivosAsignables(usuario.getId()));
        model.addAttribute("companiasDisponibles", companiaService.listarCompaniasActivas());
        model.addAttribute("targetAction", "/api/asignacion/asignar/compania");
        return "Gestion/Asignar/asignarCompania";
    }

    @GetMapping("/api/asignacion/asignar/cuerpo")
    public String vistaAsignarCuerpo(Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        model.addAttribute("asignacionDto", new AsignacionRequestDTO());
        model.addAttribute("usuariosDisponibles", usuariosService.listarUsuariosActivosAsignables(usuario.getId()));
        model.addAttribute("cuerposDisponibles", cuerpoService.listarCuerposActivos());
        model.addAttribute("targetAction", "/api/asignacion/asignar/cuerpo");
        return "Gestion/Asignar/asignarCuerpo";
    }

    @GetMapping("/api/asignacion/asignar/servicio")
    public String vistaAsignarServicio(Model model) {
        UsuarioEntity usuario = usuariosService.obtenerUsuarioLogueado();
        model.addAttribute("asignacionDto", new AsignacionRequestDTO());
        model.addAttribute("usuariosDisponibles", usuariosService.listarUsuariosActivosAsignables(usuario.getId()));
        model.addAttribute("serviciosDisponibles", servicioService.listarServiciosActivos());
        model.addAttribute("targetAction", "/api/asignacion/asignar/servicio");
        return "Gestion/Asignar/asignarServicio";
    }

    @GetMapping("/api/asignacion/reasignar")
    public String vistaReasignar(Model model) {
        model.addAttribute("asignacionDto", new AsignacionRequestDTO());
        model.addAttribute("cuartelesDisponibles", cuartelService.listarCuartelesActivos());
        model.addAttribute("companiasDisponibles", companiaService.listarCompaniasActivas());
        model.addAttribute("cuerposDisponibles", cuerpoService.listarCuerposActivos());
        model.addAttribute("targetAction", "/api/asignacion/reasignar");
        return "Gestion/Asignar/reasignarAsignaciones";
    }
}
