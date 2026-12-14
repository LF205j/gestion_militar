package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Request.AsignacionRequestDTO;
import com.defensa.gestion_militar.DTOs.Request.UsuarioRegistradoRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.*;
import com.defensa.gestion_militar.Entity.*;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Exceptions.AccesoDenegadoException;
import com.defensa.gestion_militar.Exceptions.CredencialInvalidaException;
import com.defensa.gestion_militar.Exceptions.RecursosNoEncontradoException;
import com.defensa.gestion_militar.Exceptions.ReglaNegocioException;
import com.defensa.gestion_militar.Mappers.*;
import com.defensa.gestion_militar.Repositorios.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UsuariosService {

    @Autowired
    private Repo_Cuarteles repoCuarteles;
    @Autowired
    private Repo_Cuerpos repoCuerpos;
    @Autowired
    private Repo_Usuarios repo_user;
    @Autowired
    private Repo_Companias repoCompanias;
    @Autowired
    private Repo_Roles repoRoles;

    @Autowired
    private UsuarioMapper usuarioMapper;
    @Autowired
    private CuartelMapper cuartelMapper;
    @Autowired
    private CompaniaMapper companiaMapper;
    @Autowired
    private CuerpoMapper cuerpoMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private Repo_RealizarServicio repo_realizarServicio;

    public List<UsuarioResponseDTO> obtenerTodoElPersonal() {
        return repo_user.findAll().stream()
                .map(usuarioMapper::toDTO)
                .collect(Collectors.toList());
    }

    public Page<UsuarioResponseDTO> listarUsuariosPaginados(Boolean estado, int page, int size, String sortBy,
            String sortDir) {
        UsuarioEntity ejecutor = null;
        try {
            ejecutor = obtenerUsuarioLogueado();
        } catch (Exception ignored) {
        }

        String campo = switch (sortBy != null ? sortBy.toLowerCase() : "id") {
            case "nombre" -> "nombre";
            case "apellido" -> "apellido";
            case "email" -> "email";
            case "estado" -> "estado";
            default -> "id";
        };
        Sort sort = "desc".equalsIgnoreCase(sortDir) ? Sort.by(campo).descending() : Sort.by(campo).ascending();
        Pageable pageable = PageRequest.of(Math.max(0, page), size > 0 ? size : 10, sort);

        Page<UsuarioEntity> pagina;
        boolean esSuboficial = (ejecutor != null && ejecutor.getRol() != null
                && "ROLE_SUBOFICIAL".equalsIgnoreCase(ejecutor.getRol().getNombre()));
        boolean esSoldado = (ejecutor != null && ejecutor.getRol() != null
                && "ROLE_SOLDADO".equalsIgnoreCase(ejecutor.getRol().getNombre()));

        if (esSoldado) {
            pagina = Page.empty(pageable);
        } else if (esSuboficial) {
            // Regla de Negocio: Los suboficiales solo pueden ver los usuarios de tipo
            // SOLDADO
            if (estado != null) {
                pagina = repo_user.findByRol_NombreAndEstado("ROLE_SOLDADO", estado, pageable);
            } else {
                pagina = repo_user.findByRol_Nombre("ROLE_SOLDADO", pageable);
            }
        } else {
            if (estado != null) {
                pagina = repo_user.findByEstado(estado, pageable);
            } else {
                pagina = repo_user.findAll(pageable);
            }
        }
        return pagina.map(usuarioMapper::toDTO);
    }

    public UsuarioResponseDTO obtenerUserPorId(Long idAdmin, Long idUser) {
        UsuarioEntity ejecutor = repo_user.findById(idAdmin).orElse(null);
        UsuarioEntity objetivo = repo_user.findById(idUser)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado con ID: " + idUser));

        // Todo usuario tiene permitido consultar sus propios datos de perfil
        if (ejecutor != null && ejecutor.getId().equals(objetivo.getId())) {
            return usuarioMapper.toDTO(objetivo);
        }

        if (ejecutor != null && ejecutor.getRol() != null
                && "ROLE_SUBOFICIAL".equalsIgnoreCase(ejecutor.getRol().getNombre())) {
            if (objetivo.getRol() == null || !"ROLE_SOLDADO".equalsIgnoreCase(objetivo.getRol().getNombre())) {
                throw new AccesoDenegadoException(
                        "Acceso restringido: Los suboficiales solo pueden consultar usuarios de tipo SOLDADO.");
            }
        }

        if (ejecutor != null && ejecutor.getRol() != null
                && "ROLE_SOLDADO".equalsIgnoreCase(ejecutor.getRol().getNombre())) {
            throw new AccesoDenegadoException(
                    "Acceso denegado: Un soldado no tiene permisos para consultar otros usuarios.");
        }

        return usuarioMapper.toDTO(objetivo);
    }

    public UsuarioEntity validarLogin(String email, String contrasenia) {
        String cleanEmail = (email != null) ? email.trim() : "";
        UsuarioEntity user = repo_user.findByEmail(cleanEmail)
                .orElseThrow(
                        () -> new CredencialInvalidaException("Usuario no encontrado con el email: " + cleanEmail));

        if (Boolean.FALSE.equals(user.getEstado())) {
            throw new CredencialInvalidaException(
                    "El usuario se encuentra dado de baja (inactivo). Contacte al administrador.");
        }

        boolean coincide = false;
        if (user.getContrasenia() != null) {
            if (user.getContrasenia().startsWith("$2a$") || user.getContrasenia().startsWith("$2b$")) {
                coincide = passwordEncoder.matches(contrasenia, user.getContrasenia());
            } else {
                // Compatibilidad con contraseñas en texto plano de registros previos en la BD
                coincide = user.getContrasenia().equals(contrasenia);
                if (coincide) {
                    // Migración automática a BCrypt
                    user.setContrasenia(passwordEncoder.encode(contrasenia));
                    repo_user.save(user);
                }
            }
        }

        if (!coincide) {
            throw new CredencialInvalidaException("Contraseña incorrecta");
        }
        return user;
    }

    public UsuarioResponseDTO eliminarUsuario(Long idEjecutor, Long idABorrar) {
        UsuarioEntity ejecutor = repo_user.findById(idEjecutor)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario ejecutor no encontrado"));

        // 1. Verificación de permiso
        if (!ejecutor.tienePermiso(Recurso.USUARIO, Accion.BORRAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para dar de baja usuarios.");
        }

        // 2. Regla de Negocio: No auto-eliminarse
        if (ejecutor.getId().equals(idABorrar)) {
            throw new ReglaNegocioException("Acceso Denegado: No puedes darte de baja a ti mismo.");
        }

        UsuarioEntity objetivo = repo_user.findById(idABorrar)
                .orElseThrow(() -> new RecursosNoEncontradoException("El usuario que desea borrar no existe."));

        // 3. Regla de Jerarquía Militar
        if (ejecutor.getRol() != null && objetivo.getRol() != null) {
            if (ejecutor.getRol().getNivelJerarquia() <= objetivo.getRol().getNivelJerarquia()) {
                throw new AccesoDenegadoException(
                        "Jerarquía insuficiente: No puedes dar de baja a un usuario de igual o mayor rango.");
            }
        }

        objetivo.setEstado(false);
        return usuarioMapper.toDTO(repo_user.save(objetivo));
    }

    public UsuarioResponseDTO reactivarUsuario(Long idEjecutor, Long idUsuario) {
        UsuarioEntity ejecutor = repo_user.findById(idEjecutor)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.USUARIO, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para reactivar usuarios.");
        }

        UsuarioEntity objetivo = repo_user.findById(idUsuario)
                .orElseThrow(() -> new RecursosNoEncontradoException("El usuario no existe."));

        if (ejecutor.getRol() != null && objetivo.getRol() != null) {
            if (ejecutor.getRol().getNivelJerarquia() <= objetivo.getRol().getNivelJerarquia()) {
                throw new AccesoDenegadoException(
                        "Jerarquía insuficiente: No puedes reactivar a un usuario de igual o mayor rango.");
            }
        }

        objetivo.setEstado(true);
        return usuarioMapper.toDTO(repo_user.save(objetivo));
    }

    public UsuarioEntity obtenerUsuarioLogueado() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new CredencialInvalidaException("No hay una sesión activa o el usuario no está autenticado.");
        }

        Object principal = authentication.getPrincipal();
        String email = (principal instanceof UserDetails)
                ? ((UserDetails) principal).getUsername()
                : principal.toString();

        return repo_user.findByEmail(email)
                .orElseThrow(() -> new RecursosNoEncontradoException(
                        "No se encontró el usuario logueado en la base de datos."));
    }

    // Mantenemos este método delegando al principal para compatibilidad con tus
    // controllers actuales
    public void eliminarUsuarioSuboficial(Long id) {
        UsuarioEntity ejecutor = obtenerUsuarioLogueado();
        eliminarUsuario(ejecutor.getId(), id);
    }

    public UsuarioResponseDTO guardarUsuario(Long idAdmin, UsuarioRegistradoRequestDTO dto) {
        UsuarioEntity ejecutor = repo_user.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario ejecutor no encontrado"));

        // 1. Verificación de permiso
        if (!ejecutor.tienePermiso(Recurso.USUARIO, Accion.CREAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: Su rango no permite registrar usuarios.");
        }

        String tipoSolicitado = (dto.tipoUsuario() != null) ? dto.tipoUsuario().toUpperCase() : "SOLDADO";
        String nombreRol = tipoSolicitado.startsWith("ROLE_") ? tipoSolicitado : "ROLE_" + tipoSolicitado;

        RolEntity rolAAsignar = repoRoles.findByNombre(nombreRol)
                .orElseThrow(() -> new RecursosNoEncontradoException("Rol no encontrado: " + nombreRol));

        // 2. Regla de Jerarquía: No se puede crear un usuario de igual o mayor rango
        if (ejecutor.getRol() != null && ejecutor.getRol().getNivelJerarquia() <= rolAAsignar.getNivelJerarquia()) {
            throw new AccesoDenegadoException(
                    "Jerarquía insuficiente: No puedes registrar un usuario de igual o mayor rango al tuyo.");
        }

        String rawPassword = (dto.contrasenia() != null && !dto.contrasenia().isBlank()) ? dto.contrasenia() : "12345";

        UsuarioEntity entidad = new UsuarioEntity();
        entidad.setNombre(dto.nombre());
        entidad.setApellido(dto.apellido());
        entidad.setEmail(dto.email());
        entidad.setContrasenia(passwordEncoder.encode(rawPassword));
        entidad.setRol(rolAAsignar);

        if (dto.idCuartel() != null) {
            repoCuarteles.findById(dto.idCuartel()).ifPresent(entidad::setCuartel);
        }
        if (dto.idCuerpo() != null) {
            repoCuerpos.findById(dto.idCuerpo()).ifPresent(entidad::setCuerpo);
        }
        if (dto.idCompania() != null) {
            repoCompanias.findById(dto.idCompania()).ifPresent(entidad::setCompania);
        }

        return usuarioMapper.toDTO(repo_user.save(entidad));
    }

    public UsuarioResponseDTO editarUsuario(Long idAdmin, Long idUsuarioAEditar, UsuarioRegistradoRequestDTO dto, String nuevaPass) {
        UsuarioEntity ejecutor = repo_user.findById(idAdmin)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.USUARIO, Accion.MODIFICAR)) {
            throw new AccesoDenegadoException("Acceso Denegado: No tiene permisos para editar usuarios.");
        }

        UsuarioEntity usuarioExistente = repo_user.findById(idUsuarioAEditar)
                .orElseThrow(() -> new RecursosNoEncontradoException("Usuario no encontrado"));

        // Regla de Jerarquía: Solo se puede editar personal de rango inferior (o a uno
        // mismo)
        if (!ejecutor.getId().equals(idUsuarioAEditar)) {
            if (ejecutor.getRol() != null && usuarioExistente.getRol() != null) {
                if (ejecutor.getRol().getNivelJerarquia() <= usuarioExistente.getRol().getNivelJerarquia()) {
                    throw new AccesoDenegadoException(
                            "Jerarquía insuficiente: No puedes editar a un usuario de igual o mayor rango.");
                }
            }
        }

        usuarioExistente.setNombre(dto.nombre());
        usuarioExistente.setApellido(dto.apellido());
        usuarioExistente.setEmail(dto.email());

        if (dto.tipoUsuario() != null && !dto.tipoUsuario().isBlank()) {
            String tipoSolicitado = dto.tipoUsuario().trim().toUpperCase();
            String nombreRol = tipoSolicitado.startsWith("ROLE_") ? tipoSolicitado : "ROLE_" + tipoSolicitado;
            RolEntity nuevoRol = repoRoles.findByNombre(nombreRol)
                    .orElseThrow(() -> new RecursosNoEncontradoException("Rol no encontrado: " + nombreRol));
            if (!ejecutor.getId().equals(idUsuarioAEditar) && ejecutor.getRol() != null
                    && ejecutor.getRol().getNivelJerarquia() <= nuevoRol.getNivelJerarquia()) {
                throw new AccesoDenegadoException(
                        "Jerarquía insuficiente: No puedes asignar un rol de igual o mayor rango al tuyo.");
            }
            usuarioExistente.setRol(nuevoRol);
        }

        String passFinal = (nuevaPass != null && !nuevaPass.isBlank()) ? nuevaPass : dto.contrasenia();
        if (passFinal != null && !passFinal.isBlank()) {
            usuarioExistente.setContrasenia(passwordEncoder.encode(passFinal));
        }

        return usuarioMapper.toDTO(repo_user.save(usuarioExistente));
    }

    public UsuarioResponseDTO asignarDestinos(AsignacionRequestDTO dto) {
        UsuarioEntity ejecutor = null;
        try {
            ejecutor = obtenerUsuarioLogueado();
        } catch (Exception ignored) {
        }

        UsuarioEntity usuario = repo_user.findById(dto.idUsuario())
                .orElseThrow(
                        () -> new RecursosNoEncontradoException("Usuario no encontrado con ID: " + dto.idUsuario()));

        if (ejecutor != null) {
            if (ejecutor.getId().equals(usuario.getId())) {
                throw new ReglaNegocioException("Denegado: No puedes autoasignarte recursos o destinos.");
            }
            if (ejecutor.getRol() != null && usuario.getRol() != null) {
                boolean esSuboficial = "ROLE_SUBOFICIAL".equalsIgnoreCase(ejecutor.getRol().getNombre())
                        || (ejecutor.getRol().getNivelJerarquia() != null
                                && ejecutor.getRol().getNivelJerarquia() == 2);
                boolean esOficialDestino = "ROLE_OFICIAL".equalsIgnoreCase(usuario.getRol().getNombre())
                        || (usuario.getRol().getNivelJerarquia() != null && usuario.getRol().getNivelJerarquia() >= 3);
                if (esSuboficial && esOficialDestino) {
                    throw new AccesoDenegadoException(
                            "Jerarquía insuficiente: Un suboficial no puede asignar ningún tipo de recurso a un Oficial.");
                }
                int nivelEjecutor = ejecutor.getRol().getNivelJerarquia() != null
                        ? ejecutor.getRol().getNivelJerarquia()
                        : 1;
                int nivelDestino = usuario.getRol().getNivelJerarquia() != null ? usuario.getRol().getNivelJerarquia()
                        : 1;
                if (nivelEjecutor <= nivelDestino) {
                    throw new AccesoDenegadoException(
                            "Jerarquía insuficiente: No puedes asignar recursos a personal de igual o mayor rango ("
                                    + usuario.getRol().getNombre() + ").");
                }
            }
        }

        if (dto.idCuartel() != null) {
            CuartelEntity cuartel = repoCuarteles.findById(dto.idCuartel())
                    .orElseThrow(() -> new RecursosNoEncontradoException("Cuartel no encontrado"));
            usuario.setCuartel(cuartel);
        }

        if (dto.idCuerpo() != null) {
            CuerpoEntity cuerpo = repoCuerpos.findById(dto.idCuerpo())
                    .orElseThrow(() -> new RecursosNoEncontradoException("Cuerpo no encontrado"));
            usuario.setCuerpo(cuerpo);
        }

        if (dto.idCompania() != null) {
            CompaniaEntity compania = repoCompanias.findById(dto.idCompania())
                    .orElseThrow(() -> new RecursosNoEncontradoException("Compañía no encontrada"));
            usuario.setCompania(compania);
        }

        return usuarioMapper.toDTO(repo_user.save(usuario));
    }

    public CuartelResponseDTO obtenerCuartelUsuarioIdentificado() {
        UsuarioEntity usuario = obtenerUsuarioLogueado();
        return cuartelMapper.toDTO(usuario.getCuartel());
    }

    public CompaniaResponseDTO obtenerCompaniaUsuarioIdentificado() {
        UsuarioEntity usuario = obtenerUsuarioLogueado();
        return companiaMapper.toDTO(usuario.getCompania());
    }

    public CuerpoResponseDTO obtenerCuerpoUsuarioIdentificado() {
        UsuarioEntity usuario = obtenerUsuarioLogueado();
        return cuerpoMapper.toDTO(usuario.getCuerpo());
    }

    public List<UsuarioResponseDTO> obtenerUsuariosPorCuartel(Long idCuartel) {
        UsuarioEntity ejecutor = null;
        try {
            ejecutor = obtenerUsuarioLogueado();
        } catch (Exception ignored) {
        }
        boolean esSuboficial = (ejecutor != null && ejecutor.getRol() != null
                && "ROLE_SUBOFICIAL".equalsIgnoreCase(ejecutor.getRol().getNombre()));

        return repo_user.findByCuartelId(idCuartel).stream()
                .filter(u -> !esSuboficial
                        || (u.getRol() != null && "ROLE_SOLDADO".equalsIgnoreCase(u.getRol().getNombre())))
                .map(usuarioMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<UsuarioResponseDTO> obtenerUsuariosPorCompania(Long idCompania) {
        UsuarioEntity ejecutor = null;
        try {
            ejecutor = obtenerUsuarioLogueado();
        } catch (Exception ignored) {
        }
        boolean esSuboficial = (ejecutor != null && ejecutor.getRol() != null
                && "ROLE_SUBOFICIAL".equalsIgnoreCase(ejecutor.getRol().getNombre()));

        return repo_user.findByCompaniaId(idCompania).stream()
                .filter(u -> !esSuboficial
                        || (u.getRol() != null && "ROLE_SOLDADO".equalsIgnoreCase(u.getRol().getNombre())))
                .map(usuarioMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<UsuarioResponseDTO> obtenerUsuariosPorCuerpo(Long idCuerpo) {
        UsuarioEntity ejecutor = null;
        try {
            ejecutor = obtenerUsuarioLogueado();
        } catch (Exception ignored) {
        }
        boolean esSuboficial = (ejecutor != null && ejecutor.getRol() != null
                && "ROLE_SUBOFICIAL".equalsIgnoreCase(ejecutor.getRol().getNombre()));

        return repo_user.findByCuerpoId(idCuerpo).stream()
                .filter(u -> !esSuboficial
                        || (u.getRol() != null && "ROLE_SOLDADO".equalsIgnoreCase(u.getRol().getNombre())))
                .map(usuarioMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<UsuarioResponseDTO> obtenerUsuariosPorServicio(Long idServicio) {
        UsuarioEntity ejecutor = null;
        try {
            ejecutor = obtenerUsuarioLogueado();
        } catch (Exception ignored) {
        }
        boolean esSuboficial = (ejecutor != null && ejecutor.getRol() != null
                && "ROLE_SUBOFICIAL".equalsIgnoreCase(ejecutor.getRol().getNombre()));

        return repo_user.findByServiciosRealizados_Servicio_Id(idServicio).stream()
                .filter(u -> !esSuboficial
                        || (u.getRol() != null && "ROLE_SOLDADO".equalsIgnoreCase(u.getRol().getNombre())))
                .map(usuarioMapper::toDTO)
                .collect(Collectors.toList());
    }
}
