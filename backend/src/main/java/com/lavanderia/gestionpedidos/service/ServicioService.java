package com.lavanderia.gestionpedidos.service;

import com.lavanderia.gestionpedidos.model.Servicio;
import java.util.List;

public interface ServicioService {
    List<Servicio> listarActivos();
    Servicio buscarPorId(Long id);
    Servicio guardar(Servicio servicio);
    void desactivar(Long id);
}
