package com.defensa.gestion_militar.Repositorios;

import com.defensa.gestion_militar.Entity.CuartelEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface Repo_Cuarteles extends JpaRepository<CuartelEntity, Long> {
    Optional<CuartelEntity> findById(Long id);
    Page<CuartelEntity> findByEstado(Boolean estado, Pageable pageable);
}
