package com.defensa.gestion_militar.Repositorios;

import com.defensa.gestion_militar.Entity.ServiciosEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface Repo_Servicios extends JpaRepository<ServiciosEntity, Long> {
    List<ServiciosEntity> findByRango(Integer rango);

    // Para mostrar servicios de un rango o menores (más jerarquía)
    List<ServiciosEntity> findByRangoGreaterThanEqual(Integer rango);

    Page<ServiciosEntity> findByEstado(Boolean estado, Pageable pageable);
}
