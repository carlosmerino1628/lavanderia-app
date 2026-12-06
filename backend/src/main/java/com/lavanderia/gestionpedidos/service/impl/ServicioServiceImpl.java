package com.lavanderia.gestionpedidos.service.impl;

import com.lavanderia.gestionpedidos.model.Servicio;
import com.lavanderia.gestionpedidos.repository.ServicioRepository;
import com.lavanderia.gestionpedidos.service.ServicioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ServicioServiceImpl implements ServicioService {

    @Autowired
    private ServicioRepository servicioRepository;

    @Override
    public List<Servicio> listarActivos() {
        return servicioRepository.findByActivoTrue();
    }

    @Override
    public Servicio buscarPorId(Long id) {
        return servicioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Servicio no encontrado con ID: " + id));
    }

    @Override
    public Servicio guardar(Servicio servicio) {
        Servicio existente = servicioRepository.findByNombreIgnoreCaseAndActivoTrue(servicio.getNombre().trim());
        
        // Si ya existe otro servicio activo con ese nombre y no es el mismo que estamos editando
        if (existente != null && !existente.getId().equals(servicio.getId())) {
            throw new RuntimeException("Ya existe un servicio activo llamado: " + existente.getNombre());
        }
        
        return servicioRepository.save(servicio);
    }


    @Override
    public void desactivar(Long id) {
        Servicio servicio = buscarPorId(id);
        servicio.setActivo(false);
        servicioRepository.save(servicio);
    }
}
