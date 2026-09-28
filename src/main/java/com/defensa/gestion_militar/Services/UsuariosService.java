package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Request.AsignacionRequestDTO;
import com.defensa.gestion_militar.DTOs.Request.UsuarioRegistradoRequestDTO;
import com.defensa.gestion_militar.DTOs.Response.*;
import com.defensa.gestion_militar.Entity.*;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Mappers.*;
import com.defensa.gestion_militar.Repositorios.*;
import org.springframework.beans.factory.annotation.Autowired;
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

    public UsuarioResponseDTO obtenerUserPorId(Long idAdmin, Long idUser) {
        return repo_user.findById(idUser)
                .map(usuarioMapper::toDTO)
                .orElse(null);
    }

    public UsuarioEntity validarLogin(String email, String contrasenia) {
        String cleanEmail = (email != null) ? email.trim() : "";
        UsuarioEntity user = repo_user.findByEmail(cleanEmail)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con el email: " + cleanEmail));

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
            throw new RuntimeException("Contraseña incorrecta");
        }
        return user;
    }

    public void eliminarUsuario(Long idEjecutor, Long idABorrar) {
        UsuarioEntity ejecutor = repo_user.findById(idEjecutor)
                .orElseThrow(() -> new RuntimeException("Usuario ejecutor no encontrado"));

        // 1. Verificación de permiso
        if (!ejecutor.tienePermiso(Recurso.USUARIO, Accion.BORRAR)) {
            throw new RuntimeException("Acceso Denegado: No tiene permisos para dar de baja usuarios.");
        }

        // 2. Regla de Negocio: No auto-eliminarse
        if (ejecutor.getId().equals(idABorrar)) {
            throw new RuntimeException("Acceso Denegado: No puedes darte de baja a ti mismo.");
        }

        UsuarioEntity objetivo = repo_user.findById(idABorrar)
                .orElseThrow(() -> new RuntimeException("El usuario que desea borrar no existe."));

        // 3. Regla de Jerarquía Militar
        if (ejecutor.getRol() != null && objetivo.getRol() != null) {
            if (ejecutor.getRol().getNivelJerarquia() <= objetivo.getRol().getNivelJerarquia()) {
                throw new RuntimeException(
                        "Jerarquía insuficiente: No puedes dar de baja a un usuario de igual o mayor rango.");
            }
        }

        repo_user.deleteById(idABorrar);
    }

    public UsuarioEntity obtenerUsuarioLogueado() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new RuntimeException("No hay una sesión activa o el usuario no está autenticado.");
        }

        Object principal = authentication.getPrincipal();
        String email = (principal instanceof UserDetails)
                ? ((UserDetails) principal).getUsername()
                : principal.toString();

        return repo_user.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("No se encontró el usuario logueado en la base de datos."));
    }

    // Mantenemos este método delegando al principal para compatibilidad con tus
    // controllers actuales
    public void eliminarUsuarioSuboficial(Long id) {
        UsuarioEntity ejecutor = obtenerUsuarioLogueado();
        eliminarUsuario(ejecutor.getId(), id);
    }

    public void guardarUsuario(Long idAdmin, UsuarioRegistradoRequestDTO dto) {
        UsuarioEntity ejecutor = repo_user.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario ejecutor no encontrado"));

        // 1. Verificación de permiso
        if (!ejecutor.tienePermiso(Recurso.USUARIO, Accion.CREAR)) {
            throw new RuntimeException("Acceso Denegado: Su rango no permite registrar usuarios.");
        }

        String tipoSolicitado = (dto.tipoUsuario() != null) ? dto.tipoUsuario().toUpperCase() : "SOLDADO";
        String nombreRol = tipoSolicitado.startsWith("ROLE_") ? tipoSolicitado : "ROLE_" + tipoSolicitado;

        RolEntity rolAAsignar = repoRoles.findByNombre(nombreRol)
                .orElseThrow(() -> new RuntimeException("Rol no encontrado: " + nombreRol));

        // 2. Regla de Jerarquía: No se puede crear un usuario de igual o mayor rango
        if (ejecutor.getRol() != null && ejecutor.getRol().getNivelJerarquia() <= rolAAsignar.getNivelJerarquia()) {
            throw new RuntimeException(
                    "Jerarquía insuficiente: No puedes registrar un usuario de igual o mayor rango al tuyo.");
        }

        UsuarioEntity entidad = new UsuarioEntity();
        entidad.setNombre(dto.nombre());
        entidad.setApellido(dto.apellido());
        entidad.setEmail(dto.email());
        entidad.setContrasenia(passwordEncoder.encode(dto.contrasenia()));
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

        repo_user.save(entidad);
    }

    public void editarUsuario(Long idAdmin, Long idUsuarioAEditar, UsuarioRegistradoRequestDTO dto, String nuevaPass) {
        UsuarioEntity ejecutor = repo_user.findById(idAdmin)
                .orElseThrow(() -> new RuntimeException("Usuario ejecutor no encontrado"));

        if (!ejecutor.tienePermiso(Recurso.USUARIO, Accion.MODIFICAR)) {
            throw new RuntimeException("Acceso Denegado: No tiene permisos para editar usuarios.");
        }

        UsuarioEntity usuarioExistente = repo_user.findById(idUsuarioAEditar)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        // Regla de Jerarquía: Solo se puede editar personal de rango inferior (o a uno
        // mismo)
        if (!ejecutor.getId().equals(idUsuarioAEditar)) {
            if (ejecutor.getRol() != null && usuarioExistente.getRol() != null) {
                if (ejecutor.getRol().getNivelJerarquia() <= usuarioExistente.getRol().getNivelJerarquia()) {
                    throw new RuntimeException(
                            "Jerarquía insuficiente: No puedes editar a un usuario de igual o mayor rango.");
                }
            }
        }

        usuarioExistente.setNombre(dto.nombre());
        usuarioExistente.setApellido(dto.apellido());
        usuarioExistente.setEmail(dto.email());

        if (nuevaPass != null && !nuevaPass.isBlank()) {
            usuarioExistente.setContrasenia(passwordEncoder.encode(nuevaPass));
        }

        repo_user.save(usuarioExistente);
    }

    public void asignarDestinos(AsignacionRequestDTO dto) {
        UsuarioEntity usuario = repo_user.findById(dto.idUsuario())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con ID: " + dto.idUsuario()));

        if (dto.idCuartel() != null) {
            CuartelEntity cuartel = repoCuarteles.findById(dto.idCuartel())
                    .orElseThrow(() -> new RuntimeException("Cuartel no encontrado"));
            usuario.setCuartel(cuartel);
        }

        if (dto.idCuerpo() != null) {
            CuerpoEntity cuerpo = repoCuerpos.findById(dto.idCuerpo())
                    .orElseThrow(() -> new RuntimeException("Cuerpo no encontrado"));
            usuario.setCuerpo(cuerpo);
        }

        if (dto.idCompania() != null) {
            CompaniaEntity compania = repoCompanias.findById(dto.idCompania())
                    .orElseThrow(() -> new RuntimeException("Compañía no encontrada"));
            usuario.setCompania(compania);
        }

        repo_user.save(usuario);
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
        return repo_user.findByCuartelId(idCuartel).stream()
                .map(usuarioMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<UsuarioResponseDTO> obtenerUsuariosPorCompania(Long idCompania) {
        return repo_user.findByCompaniaId(idCompania).stream()
                .map(usuarioMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<UsuarioResponseDTO> obtenerUsuariosPorCuerpo(Long idCuerpo) {
        return repo_user.findByCuerpoId(idCuerpo).stream()
                .map(usuarioMapper::toDTO)
                .collect(Collectors.toList());
    }

    public List<UsuarioResponseDTO> obtenerUsuariosPorServicio(Long idServicio) {
        return repo_user.findByServiciosRealizados_Servicio_Id(idServicio).stream()
                .map(usuarioMapper::toDTO)
                .collect(Collectors.toList());
    }
}
