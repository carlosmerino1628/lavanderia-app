package com.lavanderia.gestionpedidos.service.impl;

import com.lavanderia.gestionpedidos.model.Cliente;
import com.lavanderia.gestionpedidos.model.DetallePedido;
import com.lavanderia.gestionpedidos.model.Pedido;
import com.lavanderia.gestionpedidos.model.Servicio;
import com.lavanderia.gestionpedidos.repository.ClienteRepository;
import com.lavanderia.gestionpedidos.repository.PedidoRepository;
import com.lavanderia.gestionpedidos.repository.ServicioRepository;
import com.lavanderia.gestionpedidos.service.PedidoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PedidoServiceImpl implements PedidoService {

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private ServicioRepository servicioRepository;

    @Override
    public List<Pedido> listarTodos() {
        return pedidoRepository.findAll();
    }

    @Override
    public Pedido buscarPorId(Long id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Pedido no encontrado con ID: " + id));
    }

    @Override
    @Transactional
    public Pedido registrarPedido(Pedido pedido) {
        // 1. Verificar que el cliente exista
        Cliente cliente = clienteRepository.findById(pedido.getCliente().getId())
                .orElseThrow(() -> new RuntimeException("Cliente no válido"));
        pedido.setCliente(cliente);

        // 2. Valores por defecto si vienen vacíos
        if (pedido.getEstado() == null || pedido.getEstado().isEmpty()) {
            pedido.setEstado("RECIBIDO");
        }
        if (pedido.getEstadoPago() == null || pedido.getEstadoPago().isEmpty()) {
            pedido.setEstadoPago("PENDIENTE");
        }
        if (pedido.getFechaRecepcion() == null) {
            pedido.setFechaRecepcion(LocalDateTime.now());
        }

        // 3. Calcular subtotales y total general
        BigDecimal totalGeneral = BigDecimal.ZERO;

        for (DetallePedido detalle : pedido.getDetalles()) {
            Servicio servicio = servicioRepository.findById(detalle.getServicio().getId())
                    .orElseThrow(() -> new RuntimeException("Servicio no encontrado"));

            detalle.setServicio(servicio);
            detalle.setPrecioUnitario(servicio.getPrecioUnitario());

            // subtotal = precioUnitario * cantidad
            BigDecimal cantidadBD = BigDecimal.valueOf(detalle.getCantidad());
            BigDecimal subtotal = servicio.getPrecioUnitario().multiply(cantidadBD);
            detalle.setSubtotal(subtotal);

            totalGeneral = totalGeneral.add(subtotal);
        }

        pedido.setTotalPagar(totalGeneral);

        // 4. Guardar pedido y sus detalles en cascada
        return pedidoRepository.save(pedido);
    }

    @Override
    public Pedido actualizarEstado(Long id, String nuevoEstado) {
        Pedido pedido = buscarPorId(id);
        pedido.setEstado(nuevoEstado);
        return pedidoRepository.save(pedido);
    }

    @Override
    public Pedido actualizarEstadoPago(Long id, String nuevoEstadoPago) {
        Pedido pedido = buscarPorId(id);
        pedido.setEstadoPago(nuevoEstadoPago);
        return pedidoRepository.save(pedido);
    }

    @Override
    public List<Pedido> listarPorEstado(String estado) {
        return pedidoRepository.findByEstado(estado);
    }
}
