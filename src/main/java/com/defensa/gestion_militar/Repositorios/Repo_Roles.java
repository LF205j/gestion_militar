package com.defensa.gestion_militar.Repositorios;

import com.defensa.gestion_militar.Entity.RolEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface Repo_Roles extends JpaRepository<RolEntity, Long> {
    Optional<RolEntity> findByNombre(String nombre);
    Page<RolEntity> findByEstado(Boolean estado, Pageable pageable);
}
