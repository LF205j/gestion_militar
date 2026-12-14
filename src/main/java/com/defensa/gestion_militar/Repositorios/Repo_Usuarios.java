package com.defensa.gestion_militar.Repositorios;

import com.defensa.gestion_militar.Entity.UsuarioEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface Repo_Usuarios extends JpaRepository<UsuarioEntity, Long> {
    Page<UsuarioEntity> findByEstado(Boolean estado, Pageable pageable);

    Page<UsuarioEntity> findByRol_NivelJerarquiaLessThan(Integer nivelJerarquia, Pageable pageable);

    Page<UsuarioEntity> findByRol_NivelJerarquiaLessThanAndEstado(Integer nivelJerarquia, Boolean estado, Pageable pageable);

    List<UsuarioEntity> findByEstadoTrueAndRol_NivelJerarquiaLessThan(Integer nivelJerarquia);

    List<UsuarioEntity> findByEstadoTrue();

    Optional<UsuarioEntity> findById(Long id);

    Optional<UsuarioEntity> findByNombre(String nombre);

    Optional<UsuarioEntity> findByEmailAndContrasenia(String email, String contrasenia);

    Optional<UsuarioEntity> findByEmail(String email);

    boolean existsByEmail(String email);

    List<UsuarioEntity> findByCuartelId(Long cuartelId);

    List<UsuarioEntity> findByCuerpoId(Long cuerpoId);

    List<UsuarioEntity> findByCompaniaId(Long companiaId);

    List<UsuarioEntity> findByServiciosRealizados_Servicio_Id(Long servicioId);

    boolean existsByRol_Id(Long rolId);

}

