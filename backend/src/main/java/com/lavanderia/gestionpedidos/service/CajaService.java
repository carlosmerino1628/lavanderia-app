package com.lavanderia.gestionpedidos.service;

import com.lavanderia.gestionpedidos.model.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.context.SecurityContextHolder;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class CajaService {
    private final EntityManager em;
    public record Abono(BigDecimal monto, String metodo, UUID operacion, BigDecimal abonadoPrevio) {}


    @Transactional
    public Pedido cobrar(@PathVariable Long id, @RequestBody Abono pago) {
        var pedido=em.find(Pedido.class,id,LockModeType.PESSIMISTIC_WRITE);
        if (pedido==null) throw new NoSuchElementException("Pedido inexistente");
        if (pago.abonadoPrevio()==null || pedido.getAbonado()==null || pago.abonadoPrevio().compareTo(pedido.getAbonado())!=0)
            throw new com.lavanderia.gestionpedidos.exception.Conflicto("El saldo cambió. Actualiza el pedido antes de cobrar.");
        em.persist(new Operacion(pago.operacion()));
        em.flush();
        registrar(pedido,pago.monto(),pago.metodo());
        return pedido;
    }

    private String actor() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private LocalDateTime bloquearCaja() {
        em.createNativeQuery("select count(*) from cierre_caja with (tablockx,holdlock)").getSingleResult();
        var ahora=LocalDateTime.now();
        if(em.find(Cierre.class,ahora.toLocalDate())!=null)
            throw new com.lavanderia.gestionpedidos.exception.Conflicto("La caja de hoy ya está cerrada.");
        return ahora;
    }

    public void registrar(Pedido pedido, BigDecimal monto, String metodo) {
        var fecha=bloquearCaja();
        if(monto==null || monto.signum()<=0 || monto.scale()>2 || metodo==null ||
                !List.of("EFECTIVO","YAPE","PLIN","TARJETA").contains(metodo))
            throw new IllegalArgumentException("Revisa el importe y método de pago.");
        var abonado=pedido.getAbonado().add(monto);
        if(abonado.compareTo(pedido.getTotalPagar())>0)
            throw new IllegalArgumentException("El importe supera el saldo pendiente.");
        pedido.setAbonado(abonado);
        pedido.setEstadoPago(abonado.compareTo(pedido.getTotalPagar())==0?"PAGADO":"ADELANTO");
        em.persist(new Pago(null,pedido,monto,metodo,actor(),fecha));
    }

    private BigDecimal ingresos(LocalDate dia) {
        return em.createQuery("select sum(p.monto) from Pago p where p.fecha>=:inicio and p.fecha<:fin",BigDecimal.class)
            .setParameter("inicio",dia.atStartOfDay()).setParameter("fin",dia.plusDays(1).atStartOfDay())
            .getResultStream().filter(Objects::nonNull).findFirst().orElse(BigDecimal.ZERO);
    }


    @Transactional
    public Cierre cerrar() {
        var ahora=bloquearCaja();
        var dia=ahora.toLocalDate();
        var cierre=new Cierre(dia,ahora,actor(),ingresos(dia));
        em.persist(cierre);
        return cierre;
    }


    @Transactional(readOnly=true)
    public Map<String,Object> resumen() {
        var dia=LocalDate.now();
        var datos=new HashMap<String,Object>();
        var semana=new LinkedHashMap<String,BigDecimal>();
        for(int i=6;i>=0;i--) semana.put(dia.minusDays(i).toString(),ingresos(dia.minusDays(i)));
        datos.put("semana",semana);
        datos.put("cierre",em.find(Cierre.class,dia));
        datos.put("movimientos",em.createQuery("select p.fecha,p.pedido.id,p.metodo,p.monto,p.trabajador from Pago p where p.fecha>=:inicio order by p.fecha desc")
            .setParameter("inicio",dia.atStartOfDay()).getResultList());
        datos.put("cierres",em.createQuery("from Cierre order by dia desc",Cierre.class).setMaxResults(10).getResultList());
        datos.put("servicios",em.createQuery("select d.servicio.nombre,count(d) from DetallePedido d group by d.servicio.nombre order by count(d) desc").setMaxResults(5).getResultList());
        datos.put("clientes",em.createQuery("select count(c) from Cliente c").getSingleResult());
        return datos;
    }
}
