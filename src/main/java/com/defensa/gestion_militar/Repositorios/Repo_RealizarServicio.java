package com.defensa.gestion_militar.Repositorios;

import com.defensa.gestion_militar.Entity.RealizaServicioEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface Repo_RealizarServicio extends JpaRepository<RealizaServicioEntity,Long> {
    List<RealizaServicioEntity> findByUsuarioId(Long usuarioId);
    List<RealizaServicioEntity> findByUsuario_Id(Long usuarioId);

    // Obtener todos los servicios realizados en una fecha puntual
    List<RealizaServicioEntity> findByFechaRealizacion(LocalDate fecha);
}
