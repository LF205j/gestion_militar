package com.defensa.gestion_militar.Repositorios;

import com.defensa.gestion_militar.Entity.CompaniaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface Repo_Companias extends JpaRepository<CompaniaEntity, Long> {
    Optional<CompaniaEntity> findById(Long id);
    Page<CompaniaEntity> findByEstado(Boolean estado, Pageable pageable);
}
