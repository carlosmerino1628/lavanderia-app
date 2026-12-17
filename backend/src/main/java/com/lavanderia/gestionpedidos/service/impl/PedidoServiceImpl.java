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
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager em;

    @Autowired private com.lavanderia.gestionpedidos.service.CajaService caja;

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
                .orElseThrow(() -> new java.util.NoSuchElementException("Pedido no encontrado con ID: " + id));
    }

    @Override
    @Transactional
    public Pedido registrarPedido(Pedido pedido) {
        if (pedido.getId()!=null || pedido.getDetalles()==null || pedido.getDetalles().isEmpty())
            throw new IllegalArgumentException("Agrega servicios al pedido.");
        if(pedido.getCliente()==null || pedido.getCliente().getId()==null)
            throw new IllegalArgumentException("Selecciona un cliente.");
        var estadoInicial=pedido.getEstadoPago()==null ? "PENDIENTE" : pedido.getEstadoPago();
        if(!List.of("PENDIENTE","PAGADO","ADELANTO").contains(estadoInicial))
            throw new IllegalArgumentException("Estado de pago inválido.");
        if(pedido.getOperacion()!=null && em.find(com.lavanderia.gestionpedidos.model.Operacion.class,pedido.getOperacion())!=null)
            throw new com.lavanderia.gestionpedidos.exception.Conflicto("Este pedido ya fue registrado. Revisa la lista antes de crear otro.");
        em.persist(new com.lavanderia.gestionpedidos.model.Operacion(pedido.getOperacion()));
        em.flush();
        pedido.setTrabajador(org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName());
        pedido.setFechaRecepcion(LocalDateTime.now());
        pedido.setEstado("RECIBIDO");
        pedido.setEstadoPago("PENDIENTE");
        pedido.setAbonado(BigDecimal.ZERO);
        // 1. Verificar que el cliente exista
        Cliente cliente = clienteRepository.findById(pedido.getCliente().getId())
                .orElseThrow(() -> new IllegalArgumentException("Cliente no válido"));
        pedido.setCliente(cliente);

        // 3. Calcular subtotales y total general
        BigDecimal totalGeneral = BigDecimal.ZERO;

        for (DetallePedido detalle : pedido.getDetalles()) {
            if(detalle==null || detalle.getServicio()==null || detalle.getServicio().getId()==null)
                throw new IllegalArgumentException("Servicio inválido.");
            Servicio servicio = servicioRepository.findById(detalle.getServicio().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Servicio no encontrado"));

            if(detalle.getId()!=null || detalle.getCantidad()==null || detalle.getCantidad()<=0 || !Boolean.TRUE.equals(servicio.getActivo()))
                throw new IllegalArgumentException("Detalle inválido.");
            if(!Double.isFinite(detalle.getCantidad()) || detalle.getCantidad()>99999999
                    || ("UNIDAD".equals(servicio.getUnidadMedida()) && detalle.getCantidad()!=Math.floor(detalle.getCantidad()))
                    || servicio.getPrecioUnitario()==null || servicio.getPrecioUnitario().signum()<=0)
                throw new IllegalArgumentException("Revisa la cantidad y el precio. Las unidades deben ser enteras.");
            detalle.setServicio(servicio);
            detalle.setPrecioUnitario(servicio.getPrecioUnitario());

            // subtotal = precioUnitario * cantidad
            BigDecimal cantidadBD = BigDecimal.valueOf(detalle.getCantidad());
            BigDecimal subtotal = servicio.getPrecioUnitario().multiply(cantidadBD).setScale(2,java.math.RoundingMode.HALF_UP);
            if(subtotal.signum()<=0 || totalGeneral.add(subtotal).compareTo(new BigDecimal("99999999.99"))>0)
                throw new IllegalArgumentException("Importe fuera de rango.");
            detalle.setSubtotal(subtotal);

            totalGeneral = totalGeneral.add(subtotal);
        }

        pedido.setTotalPagar(totalGeneral);

        // 4. Guardar pedido y sus detalles en cascada
        var guardado=pedidoRepository.save(pedido);
        if ("PAGADO".equals(estadoInicial)) caja.registrar(guardado,totalGeneral,pedido.getMetodo());
        if ("ADELANTO".equals(estadoInicial)) {
            if(pedido.getImporte()==null || pedido.getImporte().compareTo(totalGeneral)>=0)
                throw new IllegalArgumentException("El adelanto debe ser menor al total.");
            caja.registrar(guardado,pedido.getImporte(),pedido.getMetodo());
        }
        return guardado;
    }

    @Override
    @Transactional
    public Pedido actualizarEstado(Long id, String nuevoEstado) {
        Pedido pedido = em.find(Pedido.class,id,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        if(pedido==null) throw new java.util.NoSuchElementException("Pedido inexistente.");
        if("CANCELADO".equals(nuevoEstado)) {
            var auth=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if(auth.getAuthorities().stream().noneMatch(a->a.getAuthority().equals("ROLE_ADMIN")))
                throw new org.springframework.security.access.AccessDeniedException("Solo administración puede cancelar.");
            if(!List.of("RECIBIDO","EN_PROCESO","LISTO").contains(pedido.getEstado()) || pedido.getAbonado().signum()!=0)
                throw new com.lavanderia.gestionpedidos.exception.Conflicto("Solo se cancelan pedidos activos sin pagos.");
            pedido.setEstado(nuevoEstado);
            return pedido;
        }
        var flujo=List.of("RECIBIDO","EN_PROCESO","LISTO","ENTREGADO");
        if(!flujo.contains(nuevoEstado)) throw new IllegalArgumentException("Estado desconocido.");
        if(!flujo.contains(pedido.getEstado()) || flujo.indexOf(nuevoEstado)!=flujo.indexOf(pedido.getEstado())+1)
            throw new com.lavanderia.gestionpedidos.exception.Conflicto("Avanza al siguiente estado sin omitir etapas.");
        if("ENTREGADO".equals(nuevoEstado) && (!"PAGADO".equals(pedido.getEstadoPago())
                || pedido.getAbonado()==null || pedido.getAbonado().compareTo(pedido.getTotalPagar())!=0))
            throw new com.lavanderia.gestionpedidos.exception.Conflicto("Cobra el saldo antes de entregar el pedido.");
        pedido.setEstado(nuevoEstado);
        return pedidoRepository.save(pedido);
    }


    @Override
    public List<Pedido> listarPorEstado(String estado) {
        return pedidoRepository.findByEstado(estado);
    }
}
