package com.defensa.gestion_militar.Services;

import com.defensa.gestion_militar.DTOs.Response.ServicioHistorialDTO;
import com.defensa.gestion_militar.Entity.RealizaServicioEntity;
import com.defensa.gestion_militar.Exceptions.RecursosNoEncontradoException;
import com.defensa.gestion_militar.Repositorios.Repo_RealizarServicio;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RealizarServicioService {

    @Autowired
    private Repo_RealizarServicio repo_realizarServicio;

    public List<RealizaServicioEntity> obtenerTodosLosServiciosPorId(Long id) {
        return repo_realizarServicio.findByUsuarioId(id);
    }

    public ServicioHistorialDTO marcarComoRealizado(Long id) {
        RealizaServicioEntity registro = repo_realizarServicio.findById(id)
                .orElseThrow(() -> new RecursosNoEncontradoException(
                        "No se encontró el registro de servicio con ID: " + id));

        registro.setRealizado(true);
        RealizaServicioEntity guardado = repo_realizarServicio.save(registro);
        return new ServicioHistorialDTO(
                guardado.getId(),
                guardado.getServicio() != null ? guardado.getServicio().getNombre_servicio() : "Servicio general",
                guardado.isRealizado(),
                guardado.getFechaRealizacion());
    }
}
