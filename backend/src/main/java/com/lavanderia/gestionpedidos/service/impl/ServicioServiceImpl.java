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
                .orElseThrow(() -> new java.util.NoSuchElementException("Servicio no encontrado con ID: " + id));
    }

    @Override
    public Servicio guardar(Servicio servicio) {
        if (servicio.getNombre()==null || servicio.getNombre().isBlank() || servicio.getNombre().trim().length()>100
                || !("KILO".equals(servicio.getUnidadMedida()) || "UNIDAD".equals(servicio.getUnidadMedida()))
                || servicio.getPrecioUnitario()==null || servicio.getPrecioUnitario().signum()<=0
                || servicio.getPrecioUnitario().scale()>2 || servicio.getPrecioUnitario().compareTo(new java.math.BigDecimal("99999999.99"))>0)
            throw new IllegalArgumentException("Revisa el nombre, la unidad y la tarifa positiva con hasta dos decimales.");
        servicio.setNombre(servicio.getNombre().trim());
        if(servicio.getId()==null) servicio.setActivo(true);
        Servicio existente = servicioRepository.findByNombreIgnoreCaseAndActivoTrue(servicio.getNombre().trim());
        
        // Si ya existe otro servicio activo con ese nombre y no es el mismo que estamos editando
        if (existente != null && !existente.getId().equals(servicio.getId())) {
            throw new com.lavanderia.gestionpedidos.exception.Conflicto("Ya existe un servicio activo llamado: " + existente.getNombre());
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
