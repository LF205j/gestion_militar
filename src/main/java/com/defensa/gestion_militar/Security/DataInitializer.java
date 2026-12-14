package com.defensa.gestion_militar.Security;

import com.defensa.gestion_militar.Entity.PermisoEntity;
import com.defensa.gestion_militar.Entity.RolEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Entity.RealizaServicioEntity;
import com.defensa.gestion_militar.Entity.CuartelEntity;
import com.defensa.gestion_militar.Entity.CompaniaEntity;
import com.defensa.gestion_militar.Entity.CuerpoEntity;
import com.defensa.gestion_militar.Entity.ServiciosEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Repositorios.Repo_Companias;
import com.defensa.gestion_militar.Repositorios.Repo_Cuerpos;
import com.defensa.gestion_militar.Repositorios.Repo_Cuarteles;
import com.defensa.gestion_militar.Repositorios.Repo_Permisos;
import com.defensa.gestion_militar.Repositorios.Repo_RealizarServicio;
import com.defensa.gestion_militar.Repositorios.Repo_Roles;
import com.defensa.gestion_militar.Repositorios.Repo_Servicios;
import com.defensa.gestion_militar.Repositorios.Repo_Usuarios;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Component
public class DataInitializer implements CommandLineRunner {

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

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // 1. Crear los 20 permisos atómicos si no existen (Recurso x Accion)
        Map<String, PermisoEntity> mapaPermisos = new HashMap<>();

        for (Recurso recurso : Recurso.values()) {
            for (Accion accion : Accion.values()) {
                String nombrePermiso = recurso.name() + "_" + accion.name();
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

        // 2. Crear los 3 Roles con sus jerarquías y permisos asociados
        // ------------------------------------------------------------------
        // ROLE_OFICIAL (Jerarquía 3): Acceso Total a todos los recursos
        RolEntity rolOficial = repoRoles.findByNombre("ROLE_OFICIAL").orElseGet(() -> {
            RolEntity nuevo = RolEntity.builder()
                    .nombre("ROLE_OFICIAL")
                    .nivelJerarquia(3)
                    .permisos(new HashSet<>(mapaPermisos.values()))
                    .build();
            return repoRoles.save(nuevo);
        });
        // Garantizar que ROLE_OFICIAL siempre tenga todos los permisos (incluyendo nuevos)
        rolOficial.setPermisos(new HashSet<>(mapaPermisos.values()));
        rolOficial.setNivelJerarquia(3);
        rolOficial.setEstado(true);
        rolOficial = repoRoles.save(rolOficial);

        // ROLE_SUBOFICIAL (Jerarquía 2): Gestión operativa y consultas
        RolEntity rolSuboficial = repoRoles.findByNombre("ROLE_SUBOFICIAL").orElseGet(() -> {
            Set<PermisoEntity> permisosSub = new HashSet<>();
            // Consultas en todos los recursos
            for (Recurso r : Recurso.values()) {
                permisosSub.add(mapaPermisos.get(r.name() + "_CONSULTAR"));
            }
            // Gestión de servicios y asignaciones
            permisosSub.add(mapaPermisos.get("SERVICIO_CREAR"));
            permisosSub.add(mapaPermisos.get("SERVICIO_MODIFICAR"));
            permisosSub.add(mapaPermisos.get("SERVICIO_BORRAR"));
            permisosSub.add(mapaPermisos.get("CUARTEL_MODIFICAR"));
            permisosSub.add(mapaPermisos.get("COMPANIA_MODIFICAR"));
            permisosSub.add(mapaPermisos.get("CUERPO_MODIFICAR"));
            // Gestión de usuarios (la regla de jerarquía en el servicio impedirá tocar oficiales)
            permisosSub.add(mapaPermisos.get("USUARIO_CREAR"));
            permisosSub.add(mapaPermisos.get("USUARIO_MODIFICAR"));
            permisosSub.add(mapaPermisos.get("USUARIO_BORRAR"));

            RolEntity nuevo = RolEntity.builder()
                    .nombre("ROLE_SUBOFICIAL")
                    .nivelJerarquia(2)
                    .permisos(permisosSub)
                    .build();
            return repoRoles.save(nuevo);
        });

        // ROLE_SOLDADO (Jerarquía 1): Consultas básicas
        RolEntity rolSoldado = repoRoles.findByNombre("ROLE_SOLDADO").orElseGet(() -> {
            Set<PermisoEntity> permisosSoldado = new HashSet<>();
            permisosSoldado.add(mapaPermisos.get("CUARTEL_CONSULTAR"));
            permisosSoldado.add(mapaPermisos.get("CUERPO_CONSULTAR"));
            permisosSoldado.add(mapaPermisos.get("COMPANIA_CONSULTAR"));
            permisosSoldado.add(mapaPermisos.get("SERVICIO_CONSULTAR"));

            RolEntity nuevo = RolEntity.builder()
                    .nombre("ROLE_SOLDADO")
                    .nivelJerarquia(1)
                    .permisos(permisosSoldado)
                    .build();
            return repoRoles.save(nuevo);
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
                .filter(s -> s.getRango() != null && s.getRango().equals(3))
                .findFirst()
                .orElseGet(() -> {
                    ServiciosEntity serv = new ServiciosEntity();
                    serv.setNombre_servicio("Comando y Dirección Operativa");
                    serv.setDescripcion_servicio("Planificación estratégica de misiones y mando táctico");
                    serv.setRango(3);
                    serv.setEstado(true);
                    return repoServicios.save(serv);
                });

        ServiciosEntity servicioSuboficial = repoServicios.findAll().stream()
                .filter(s -> s.getRango() != null && s.getRango().equals(2))
                .findFirst()
                .orElseGet(() -> {
                    ServiciosEntity serv = new ServiciosEntity();
                    serv.setNombre_servicio("Supervisión y Logística");
                    serv.setDescripcion_servicio("Mantenimiento operativo y control de destacamento");
                    serv.setRango(2);
                    serv.setEstado(true);
                    return repoServicios.save(serv);
                });

        ServiciosEntity servicioSoldado = repoServicios.findAll().stream()
                .filter(s -> s.getRango() == null || s.getRango().equals(1))
                .findFirst()
                .orElseGet(() -> {
                    ServiciosEntity serv = new ServiciosEntity();
                    serv.setNombre_servicio("Guardia de Prevención");
                    serv.setDescripcion_servicio("Vigilancia perimetral y seguridad de instalaciones");
                    serv.setRango(1);
                    serv.setEstado(true);
                    return repoServicios.save(serv);
                });

        // 3. Asegurar Usuario Administrador/Oficial inicial con recursos y permisos
        UsuarioEntity admin = repoUsuarios.findByEmail("admin@defensa.gob.ar").orElseGet(() -> {
            UsuarioEntity nuevo = new UsuarioEntity();
            nuevo.setNombre("Administrador");
            nuevo.setApellido("General");
            nuevo.setEmail("admin@defensa.gob.ar");
            return nuevo;
        });
        admin.setContrasenia(passwordEncoder.encode("12345"));
        admin.setRol(rolOficial);
        admin.setEstado(true);
        if (admin.getCuartel() == null) {
            admin.setCuartel(cuartelBase);
        }
        if (admin.getCompania() == null) {
            admin.setCompania(companiaBase);
        }
        if (admin.getCuerpo() == null) {
            admin.setCuerpo(cuerpoBase);
        }
        admin = repoUsuarios.save(admin);

        if (repoRealizarServicio.findByUsuarioId(admin.getId()).isEmpty()) {
            RealizaServicioEntity rs = new RealizaServicioEntity();
            rs.setUsuario(admin);
            rs.setServicio(servicioOficial);
            rs.setFechaRealizacion(java.time.LocalDate.now());
            rs.setObservaciones("Comando General y Supervisión Estratégica");
            rs.setRealizado(true);
            repoRealizarServicio.save(rs);
        }
        System.out.println(">>> [DataInitializer] Usuario admin listo y con recursos: admin@defensa.gob.ar / 12345");

        // 3.1 Asignar recursos y permisos a todos los usuarios con rol Oficial existentes
        List<UsuarioEntity> oficiales = repoUsuarios.findAll().stream()
                .filter(u -> u.getRol() != null && ("ROLE_OFICIAL".equals(u.getRol().getNombre())
                        || (u.getRol().getNivelJerarquia() != null && u.getRol().getNivelJerarquia() >= 3)))
                .toList();

        for (UsuarioEntity ofi : oficiales) {
            boolean modificado = false;
            if (ofi.getRol() == null || ofi.getRol().getPermisos() == null || ofi.getRol().getPermisos().size() < mapaPermisos.size()) {
                ofi.setRol(rolOficial);
                modificado = true;
            }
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
            if (repoRealizarServicio.findByUsuarioId(ofi.getId()).isEmpty()) {
                RealizaServicioEntity rs = new RealizaServicioEntity();
                rs.setUsuario(ofi);
                rs.setServicio(servicioOficial);
                rs.setFechaRealizacion(java.time.LocalDate.now());
                rs.setObservaciones("Comando General y Supervisión Estratégica");
                rs.setRealizado(true);
                repoRealizarServicio.save(rs);
            }
        }

        // 4. Asegurar Usuario Suboficial de prueba (Nivel 2)
        UsuarioEntity suboficial = repoUsuarios.findByEmail("suboficial@defensa.gob.ar").orElseGet(() -> {
            UsuarioEntity nuevo = new UsuarioEntity();
            nuevo.setNombre("Sargento");
            nuevo.setApellido("Ramírez");
            nuevo.setEmail("suboficial@defensa.gob.ar");
            return nuevo;
        });
        suboficial.setContrasenia(passwordEncoder.encode("12345"));
        suboficial.setRol(rolSuboficial);
        suboficial.setEstado(true);
        if (suboficial.getCuartel() == null) {
            suboficial.setCuartel(cuartelBase);
        }
        if (suboficial.getCompania() == null) {
            suboficial.setCompania(companiaBase);
        }
        if (suboficial.getCuerpo() == null) {
            suboficial.setCuerpo(cuerpoBase);
        }
        suboficial = repoUsuarios.save(suboficial);

        if (repoRealizarServicio.findByUsuarioId(suboficial.getId()).isEmpty()) {
            RealizaServicioEntity rs = new RealizaServicioEntity();
            rs.setUsuario(suboficial);
            rs.setServicio(servicioSuboficial);
            rs.setFechaRealizacion(java.time.LocalDate.now());
            rs.setObservaciones("Supervisión técnica y mantenimiento operativo");
            rs.setRealizado(true);
            repoRealizarServicio.save(rs);
        }
        System.out.println(">>> [DataInitializer] Usuario Suboficial listo: suboficial@defensa.gob.ar / 12345");

        // 5. Asegurar Usuario Soldado de prueba (Nivel 1)
        UsuarioEntity soldado = repoUsuarios.findByEmail("soldado@defensa.gob.ar").orElseGet(() -> {
            UsuarioEntity nuevo = new UsuarioEntity();
            nuevo.setNombre("Soldado");
            nuevo.setApellido("López");
            nuevo.setEmail("soldado@defensa.gob.ar");
            return nuevo;
        });
        soldado.setContrasenia(passwordEncoder.encode("12345"));
        soldado.setRol(rolSoldado);
        soldado.setEstado(true);
        if (soldado.getCuartel() == null) {
            soldado.setCuartel(cuartelBase);
        }
        if (soldado.getCompania() == null) {
            soldado.setCompania(companiaBase);
        }
        if (soldado.getCuerpo() == null) {
            soldado.setCuerpo(cuerpoBase);
        }
        soldado = repoUsuarios.save(soldado);

        // Asegurar asignación de servicio al soldado de prueba si aún no tiene
        if (repoRealizarServicio.findByUsuarioId(soldado.getId()).isEmpty()) {
            RealizaServicioEntity rs = new RealizaServicioEntity();
            rs.setUsuario(soldado);
            rs.setServicio(servicioSoldado);
            rs.setFechaRealizacion(java.time.LocalDate.now());
            rs.setObservaciones("Servicio regular asignado para soldado de prueba");
            rs.setRealizado(true);
            repoRealizarServicio.save(rs);
        }
        System.out.println(">>> [DataInitializer] Usuario Soldado listo: soldado@defensa.gob.ar / 12345");

        // 6. Asignar rol por defecto a usuarios existentes huérfanos (id_rol == null)
        List<UsuarioEntity> usuariosSinRol = repoUsuarios.findAll().stream()
                .filter(u -> u.getRol() == null)
                .toList();

        for (UsuarioEntity u : usuariosSinRol) {
            u.setRol(rolSoldado);
            repoUsuarios.save(u);
        }

        System.out.println(">>> [DataInitializer] Inicialización de Permisos, Roles y Usuarios completada.");
    }
}
