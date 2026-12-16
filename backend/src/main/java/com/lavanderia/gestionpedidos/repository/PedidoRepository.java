package com.lavanderia.gestionpedidos.repository;

import com.lavanderia.gestionpedidos.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    
    // Filtrar pedidos por estado (ej. RECIBIDO, EN_PROCESO, LISTO, ENTREGADO)
    List<Pedido> findByEstado(String estado);

    // Filtrar pedidos por estado de pago (ej. PENDIENTE, PAGADO)
    List<Pedido> findByEstadoPago(String estadoPago);

    // Ver el historial de pedidos de un cliente específico
    List<Pedido> findByClienteId(Long clienteId);
    boolean existsByClienteId(Long clienteId);
}
