package com.lavanderia.gestionpedidos.repository;

import com.lavanderia.gestionpedidos.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDateTime;

@Repository
public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    
    @Query("""
        select p from Pedido p join p.cliente c
        where p.fechaRecepcion >= :desde and p.fechaRecepcion < :hasta
        and (:estado='TODOS' or p.estado=:estado)
        and (:pendientes=false or p.estado not in ('ENTREGADO','CANCELADO'))
        and (:texto='' or lower(c.nombre) like lower(concat('%',:texto,'%'))
             or c.telefono like concat('%',:texto,'%') or p.id=:ticket)
        order by p.fechaRecepcion desc,p.id desc
        """)
    Page<Pedido> pagina(LocalDateTime desde, LocalDateTime hasta, String estado,
                        boolean pendientes, String texto, Long ticket, Pageable pageable);

    // Filtrar pedidos por estado (ej. RECIBIDO, EN_PROCESO, LISTO, ENTREGADO)
    List<Pedido> findByEstado(String estado);

    // Filtrar pedidos por estado de pago (ej. PENDIENTE, PAGADO)
    List<Pedido> findByEstadoPago(String estadoPago);

    // Ver el historial de pedidos de un cliente específico
    List<Pedido> findByClienteId(Long clienteId);
    boolean existsByClienteId(Long clienteId);
}
