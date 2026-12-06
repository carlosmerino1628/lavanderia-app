package com.lavanderia.gestionpedidos.repository;

import com.lavanderia.gestionpedidos.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    
    // Buscar clientes por nombre (ignorando mayúsculas/minúsculas)
    List<Cliente> findByNombreContainingIgnoreCase(String nombre);

    // Buscar cliente por número de teléfono
    Cliente findByTelefono(String telefono);
}
