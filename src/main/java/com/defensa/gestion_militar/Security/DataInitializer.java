package com.defensa.gestion_militar.Security;

import com.defensa.gestion_militar.Entity.*;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.NivelJerarquia;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Repositorios.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    @Autowired
    private Repo_Permisos repoPermisos;

    @Autowired
    private Repo_Roles repoRoles;

    @Autowired
    private Repo_Usuarios repoUsuarios;

    @Autowired
    private Repo_Cuarteles repoCuarteles;

    @Autowired
    private Repo_Companias repoCompanias;

    @Autowired
    private Repo_Cuerpos repoCuerpos;

    @Autowired
    private Repo_Servicios repoServicios;

    @Autowired
    private Repo_RealizarServicio repoRealizarServicio;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.security.default-user-password:12345}")
    private String defaultUserPassword;

    private String clavePermiso(Recurso recurso, Accion accion) {
        return recurso.name() + "_" + accion.name();
    }

    @Override
    @Transactional
    public void run(String... args) {
        // 1. Crear los permisos atómicos (Recurso x Accion) si no existen
        Map<String, PermisoEntity> mapaPermisos = new HashMap<>();

        for (Recurso recurso : Recurso.values()) {
            for (Accion accion : Accion.values()) {
                String nombrePermiso = clavePermiso(recurso, accion);
                PermisoEntity permiso = repoPermisos.findByRecursoAndAccion(recurso, accion)
                        .orElseGet(() -> {
                            PermisoEntity nuevo = PermisoEntity.builder()
                                    .nombre(nombrePermiso)
                                    .recurso(recurso)
                                    .accion(accion)
                                    .build();
                            return repoPermisos.save(nuevo);
                        });
                mapaPermisos.put(nombrePermiso, permiso);
            }
        }

        // 2. Crear los roles protegidos del sistema con sus jerarquías y permisos
        RolEntity rolOficial = repoRoles.findByNombre("ROLE_OFICIAL").orElseGet(() -> {
            RolEntity nuevo = RolEntity.builder()
                    .nombre("ROLE_OFICIAL")
                    .nivelJerarquia(NivelJerarquia.COMANDO.getNivel())
                    .esSistema(true)
                    .permisos(new HashSet<>(mapaPermisos.values()))
                    .build();
            return repoRoles.save(nuevo);
        });
        rolOficial.setPermisos(new HashSet<>(mapaPermisos.values()));
        rolOficial.setNivelJerarquia(NivelJerarquia.COMANDO.getNivel());
        rolOficial.setEsSistema(true);
        rolOficial.setEstado(true);
        rolOficial = repoRoles.save(rolOficial);

        RolEntity rolSuboficial = repoRoles.findByNombre("ROLE_SUBOFICIAL").orElseGet(() -> {
            Set<PermisoEntity> permisosSub = new HashSet<>();
            for (Recurso r : Recurso.values()) {
                permisosSub.add(mapaPermisos.get(clavePermiso(r, Accion.CONSULTAR)));
            }
            permisosSub.add(mapaPermisos.get(clavePermiso(Recurso.SERVICIO, Accion.CREAR)));
            permisosSub.add(mapaPermisos.get(clavePermiso(Recurso.SERVICIO, Accion.MODIFICAR)));
            permisosSub.add(mapaPermisos.get(clavePermiso(Recurso.SERVICIO, Accion.BORRAR)));
            permisosSub.add(mapaPermisos.get(clavePermiso(Recurso.CUARTEL, Accion.MODIFICAR)));
            permisosSub.add(mapaPermisos.get(clavePermiso(Recurso.COMPANIA, Accion.MODIFICAR)));
            permisosSub.add(mapaPermisos.get(clavePermiso(Recurso.CUERPO, Accion.MODIFICAR)));
            permisosSub.add(mapaPermisos.get(clavePermiso(Recurso.USUARIO, Accion.CREAR)));
            permisosSub.add(mapaPermisos.get(clavePermiso(Recurso.USUARIO, Accion.MODIFICAR)));
            permisosSub.add(mapaPermisos.get(clavePermiso(Recurso.USUARIO, Accion.BORRAR)));

            RolEntity nuevo = RolEntity.builder()
                    .nombre("ROLE_SUBOFICIAL")
                    .nivelJerarquia(NivelJerarquia.OPERATIVO.getNivel())
                    .esSistema(true)
                    .permisos(permisosSub)
                    .build();
            return repoRoles.save(nuevo);
        });
        if (!rolSuboficial.esRolSistema()) {
            rolSuboficial.setEsSistema(true);
            rolSuboficial = repoRoles.save(rolSuboficial);
        }

        RolEntity rolSoldado = repoRoles.findByNombre("ROLE_SOLDADO").orElseGet(() -> {
            Set<PermisoEntity> permisosSoldado = new HashSet<>();
            permisosSoldado.add(mapaPermisos.get(clavePermiso(Recurso.CUARTEL, Accion.CONSULTAR)));
            permisosSoldado.add(mapaPermisos.get(clavePermiso(Recurso.CUERPO, Accion.CONSULTAR)));
            permisosSoldado.add(mapaPermisos.get(clavePermiso(Recurso.COMPANIA, Accion.CONSULTAR)));
            permisosSoldado.add(mapaPermisos.get(clavePermiso(Recurso.SERVICIO, Accion.CONSULTAR)));

            RolEntity nuevo = RolEntity.builder()
                    .nombre("ROLE_SOLDADO")
                    .nivelJerarquia(NivelJerarquia.BASICO.getNivel())
                    .esSistema(true)
                    .permisos(permisosSoldado)
                    .build();
            return repoRoles.save(nuevo);
        });
        if (!rolSoldado.esRolSistema()) {
            rolSoldado.setEsSistema(true);
            rolSoldado = repoRoles.save(rolSoldado);
        }

        // Normalizar roles personalizados existentes cuyo campo esSistema sea null
        repoRoles.findAll().stream()
                .filter(r -> r.getEsSistema() == null)
                .forEach(r -> {
                    r.setEsSistema(false);
                    repoRoles.save(r);
                });

        // 2.1 Garantizar existencia de recursos base en la BD para asignación
        CuartelEntity cuartelBase = repoCuarteles.findAll().stream().findFirst().orElseGet(() -> {
            CuartelEntity c = new CuartelEntity();
            c.setNombre_cuartel("Cuartel General Libertador");
            c.setUbicacion("Buenos Aires - Sede Central");
            c.setEstado(true);
            return repoCuarteles.save(c);
        });

        CuerpoEntity cuerpoBase = repoCuerpos.findAll().stream().findFirst().orElseGet(() -> {
            CuerpoEntity c = new CuerpoEntity();
            c.setDenominacion_cuerpo("Comando de Estado Mayor");
            c.setEstado(true);
            return repoCuerpos.save(c);
        });

        CompaniaEntity companiaBase = repoCompanias.findAll().stream().findFirst().orElseGet(() -> {
            CompaniaEntity comp = new CompaniaEntity();
            comp.setActividad_principal("Comando y Operaciones Estratégicas");
            comp.setEstado(true);
            return repoCompanias.save(comp);
        });

        ServiciosEntity servicioOficial = repoServicios.findAll().stream()
                .filter(s -> s.getRango() != null && s.getRango().equals(NivelJerarquia.COMANDO.getNivel()))
                .findFirst()
                .orElseGet(() -> {
                    ServiciosEntity serv = new ServiciosEntity();
                    serv.setNombre_servicio("Comando y Dirección Operativa");
                    serv.setDescripcion_servicio("Planificación estratégica de misiones y mando táctico");
                    serv.setRango(NivelJerarquia.COMANDO.getNivel());
                    serv.setEstado(true);
                    return repoServicios.save(serv);
                });

        ServiciosEntity servicioSuboficial = repoServicios.findAll().stream()
                .filter(s -> s.getRango() != null && s.getRango().equals(NivelJerarquia.OPERATIVO.getNivel()))
                .findFirst()
                .orElseGet(() -> {
                    ServiciosEntity serv = new ServiciosEntity();
                    serv.setNombre_servicio("Supervisión y Logística");
                    serv.setDescripcion_servicio("Mantenimiento operativo y control de destacamento");
                    serv.setRango(NivelJerarquia.OPERATIVO.getNivel());
                    serv.setEstado(true);
                    return repoServicios.save(serv);
                });

        ServiciosEntity servicioSoldado = repoServicios.findAll().stream()
                .filter(s -> s.getRango() == null || s.getRango().equals(NivelJerarquia.BASICO.getNivel()))
                .findFirst()
                .orElseGet(() -> {
                    ServiciosEntity serv = new ServiciosEntity();
                    serv.setNombre_servicio("Guardia de Prevención");
                    serv.setDescripcion_servicio("Vigilancia perimetral y seguridad de instalaciones");
                    serv.setRango(NivelJerarquia.BASICO.getNivel());
                    serv.setEstado(true);
                    return repoServicios.save(serv);
                });

        // 3. Asegurar usuarios semilla iniciales sin sobrescribir contraseñas ya modificadas
        UsuarioEntity admin = asegurarUsuarioInicial(
                "admin@defensa.gob.ar", "Administrador", "General",
                rolOficial, cuartelBase, companiaBase, cuerpoBase);
        asegurarServicioInicial(admin, servicioOficial, "Comando General y Supervisión Estratégica");

        // 3.1 Garantizar recursos base a usuarios de nivel Comando sin destino
        List<UsuarioEntity> oficiales = repoUsuarios.findAll().stream()
                .filter(u -> u.getNivelJerarquia() >= NivelJerarquia.COMANDO.getNivel())
                .toList();

        for (UsuarioEntity ofi : oficiales) {
            boolean modificado = false;
            if (ofi.getCuartel() == null) {
                ofi.setCuartel(cuartelBase);
                modificado = true;
            }
            if (ofi.getCompania() == null) {
                ofi.setCompania(companiaBase);
                modificado = true;
            }
            if (ofi.getCuerpo() == null) {
                ofi.setCuerpo(cuerpoBase);
                modificado = true;
            }
            if (modificado) {
                repoUsuarios.save(ofi);
            }
            asegurarServicioInicial(ofi, servicioOficial, "Comando General y Supervisión Estratégica");
        }

        // 4. Asegurar Usuario Suboficial inicial (Nivel 2)
        UsuarioEntity suboficial = asegurarUsuarioInicial(
                "suboficial@defensa.gob.ar", "Sargento", "Ramírez",
                rolSuboficial, cuartelBase, companiaBase, cuerpoBase);
        asegurarServicioInicial(suboficial, servicioSuboficial, "Supervisión técnica y mantenimiento operativo");

        // 5. Asegurar Usuario Soldado inicial (Nivel 1)
        UsuarioEntity soldado = asegurarUsuarioInicial(
                "soldado@defensa.gob.ar", "Soldado", "López",
                rolSoldado, cuartelBase, companiaBase, cuerpoBase);
        asegurarServicioInicial(soldado, servicioSoldado, "Servicio regular asignado");

        // 6. Asignar rol base a usuarios huérfanos sin rol (id_rol == null)
        final RolEntity rolPorDefecto = rolSoldado;
        repoUsuarios.findAll().stream()
                .filter(u -> u.getRol() == null)
                .forEach(u -> {
                    u.setRol(rolPorDefecto);
                    repoUsuarios.save(u);
                });

        logger.info("Inicialización de permisos ({}), roles del sistema y datos semilla completada.", mapaPermisos.size());

    }

    private UsuarioEntity asegurarUsuarioInicial(
            String email,
            String nombre,
            String apellido,
            RolEntity rol,
            CuartelEntity cuartel,
            CompaniaEntity compania,
            CuerpoEntity cuerpo) {
        UsuarioEntity usuario = repoUsuarios.findByEmail(email).orElseGet(() -> {
            UsuarioEntity nuevo = new UsuarioEntity();
            nuevo.setNombre(nombre);
            nuevo.setApellido(apellido);
            nuevo.setEmail(email);
            nuevo.setContrasenia(passwordEncoder.encode(defaultUserPassword));
            return nuevo;
        });

        if (usuario.getContrasenia() == null || usuario.getContrasenia().isBlank()) {
            usuario.setContrasenia(passwordEncoder.encode(defaultUserPassword));
        }
        if (usuario.getRol() == null) {
            usuario.setRol(rol);
        }
        if (usuario.getEstado() == null) {
            usuario.setEstado(true);
        }
        if (usuario.getCuartel() == null) {
            usuario.setCuartel(cuartel);
        }
        if (usuario.getCompania() == null) {
            usuario.setCompania(compania);
        }
        if (usuario.getCuerpo() == null) {
            usuario.setCuerpo(cuerpo);
        }
        return repoUsuarios.save(usuario);
    }

    private void asegurarServicioInicial(UsuarioEntity usuario, ServiciosEntity servicio, String observaciones) {
        if (repoRealizarServicio.findByUsuarioId(usuario.getId()).isEmpty()) {
            RealizaServicioEntity rs = new RealizaServicioEntity();
            rs.setUsuario(usuario);
            rs.setServicio(servicio);
            rs.setFechaRealizacion(LocalDate.now());
            rs.setObservaciones(observaciones);
            rs.setRealizado(true);
            repoRealizarServicio.save(rs);
        }
    }
}
