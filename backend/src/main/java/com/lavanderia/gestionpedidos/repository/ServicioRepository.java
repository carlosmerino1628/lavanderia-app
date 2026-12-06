package com.lavanderia.gestionpedidos.repository;

import com.lavanderia.gestionpedidos.model.Servicio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ServicioRepository extends JpaRepository<Servicio, Long> {
    
    // Listar solo los servicios que estén activos en el catálogo
    List<Servicio> findByActivoTrue();
    Servicio findByNombreIgnoreCaseAndActivoTrue(String nombre);

}
