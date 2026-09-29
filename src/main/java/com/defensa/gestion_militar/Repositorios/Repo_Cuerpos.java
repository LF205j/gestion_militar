package com.defensa.gestion_militar.Repositorios;

import com.defensa.gestion_militar.Entity.CuerpoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface Repo_Cuerpos extends JpaRepository<CuerpoEntity, Long> {
    Optional<CuerpoEntity> findById(Long id);
    Page<CuerpoEntity> findByEstado(Boolean estado, Pageable pageable);
}
