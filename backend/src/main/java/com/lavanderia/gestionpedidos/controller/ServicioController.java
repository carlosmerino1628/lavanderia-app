package com.lavanderia.gestionpedidos.controller;

import com.lavanderia.gestionpedidos.model.Servicio;
import com.lavanderia.gestionpedidos.service.ServicioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/servicios")
@CrossOrigin(origins = "http://localhost:4200")
public class ServicioController {

    @Autowired
    private ServicioService servicioService;

    @GetMapping
    public List<Servicio> listarServiciosActivos() {
        return servicioService.listarActivos();
    }

    @PostMapping
    public ResponseEntity<Servicio> registrarServicio(@RequestBody Servicio servicio) {
        if(servicio.getId()!=null) throw new IllegalArgumentException("El servicio debe ser nuevo.");
        return ResponseEntity.ok(servicioService.guardar(servicio));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Servicio> actualizarServicio(@PathVariable Long id, @RequestBody Servicio servicio) {
        Servicio existente = servicioService.buscarPorId(id);
        existente.setNombre(servicio.getNombre());
        existente.setUnidadMedida(servicio.getUnidadMedida());
        existente.setPrecioUnitario(servicio.getPrecioUnitario());
        return ResponseEntity.ok(servicioService.guardar(existente));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivarServicio(@PathVariable Long id) {
        servicioService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}
