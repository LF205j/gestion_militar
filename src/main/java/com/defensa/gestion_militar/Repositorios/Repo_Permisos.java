package com.defensa.gestion_militar.Repositorios;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.defensa.gestion_militar.Entity.PermisoEntity;
import com.defensa.gestion_militar.Enum.Accion;
import com.defensa.gestion_militar.Enum.Recurso;

@Repository
public interface Repo_Permisos extends JpaRepository<PermisoEntity, Long> {
    Optional<PermisoEntity> findByRecursoAndAccion(Recurso recurso, Accion accion);

    Optional<PermisoEntity> findByNombre(String nombre);
}
