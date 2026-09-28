package com.defensa.gestion_militar.Security;

import com.defensa.gestion_militar.Entity.PermisoEntity;
import com.defensa.gestion_militar.Entity.RolEntity;
import com.defensa.gestion_militar.Entity.UsuarioEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;
import com.defensa.gestion_militar.Repositorios.Repo_Permisos;
import com.defensa.gestion_militar.Repositorios.Repo_Roles;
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
        repoRoles.save(rolOficial);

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
            // Gestión de usuarios (la regla de jerarquía en el servicio impedirá tocar
            // oficiales)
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

        // 3. Asegurar Usuario Administrador/Oficial inicial
        UsuarioEntity admin = repoUsuarios.findByEmail("admin@defensa.gob.ar").orElseGet(() -> {
            UsuarioEntity nuevo = new UsuarioEntity();
            nuevo.setNombre("Administrador");
            nuevo.setApellido("General");
            nuevo.setEmail("admin@defensa.gob.ar");
            return nuevo;
        });
        admin.setContrasenia(passwordEncoder.encode("12345"));
        admin.setRol(rolOficial);
        repoUsuarios.save(admin);
        System.out.println(">>> [DataInitializer] Usuario admin listo: admin@defensa.gob.ar / 12345");

        // 4. Asignar rol por defecto a usuarios existentes huérfanos (id_rol == null)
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
