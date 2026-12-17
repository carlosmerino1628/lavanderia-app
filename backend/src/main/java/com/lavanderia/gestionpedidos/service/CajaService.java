package com.lavanderia.gestionpedidos.service;

import com.lavanderia.gestionpedidos.model.*;
import jakarta.persistence.*;
import com.lavanderia.gestionpedidos.exception.Conflicto;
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
        return LocalDateTime.now();
    }

    public void registrar(Pedido pedido, BigDecimal monto, String metodo) {
        var fecha=bloquearCaja();
        var turno=ultimo();
        if(turno==null || turno.getCierre()!=null || !turno.getDia().equals(fecha.toLocalDate()))
            throw new Conflicto("Abre la caja de hoy antes de cobrar.");
        if("CANCELADO".equals(pedido.getEstado())) throw new Conflicto("Pedido cancelado.");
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



    public record Arqueo(BigDecimal importe, String nota, Long turno, BigDecimal esperado) {}

    private Turno ultimo() {
        return em.createQuery("from Turno order by id desc",Turno.class)
            .setMaxResults(1).getResultList().stream().findFirst().orElse(null);
    }

    @Transactional(readOnly=true)
    public boolean abiertaHoy() {
        var turno=ultimo();
        return turno!=null && turno.getCierre()==null && turno.getDia().equals(LocalDate.now());
    }

    private String validar(Arqueo datos) {
        var monto=datos.importe();
        var nota=Objects.toString(datos.nota(),"").strip();
        if(monto==null || monto.signum()<0 || monto.scale()>2 ||
                monto.compareTo(new BigDecimal("999999999999.99"))>0 || nota.length()>250)
            throw new IllegalArgumentException("Revisa el importe y la observación.");
        return nota;
    }

    @Transactional
    public Turno abrir(Arqueo datos, boolean reabrir) {
        var ahora=bloquearCaja();
        var dia=ahora.toLocalDate();
        var previo=ultimo();
        if(previo!=null && previo.getCierre()==null) throw new Conflicto("Ya hay una caja abierta.");
        boolean mismoDia=previo!=null && previo.getDia().equals(dia);
        boolean cerrada=mismoDia || em.find(Cierre.class,dia)!=null;
        if(cerrada!=reabrir || (mismoDia && !Objects.equals(datos.turno(),previo.getId())))
            throw new Conflicto("El estado de caja cambió. Actualiza la pantalla.");
        var motivo=validar(datos);
        if(reabrir && motivo.isBlank()) throw new IllegalArgumentException("Indica el motivo de reapertura.");
        var turno=new Turno();
        turno.setDia(dia);
        turno.setApertura(ahora);
        turno.setAbiertoPor(actor());
        turno.setMotivo(motivo);
        // La reapertura continúa el día con la misma base y todos sus cobros.
        turno.setInicial(mismoDia?previo.getInicial():datos.importe());
        em.persist(turno);
        return turno;
    }

    private Map<String,BigDecimal> importes(LocalDate dia) {
        var montos=new LinkedHashMap<String,BigDecimal>();
        for(var metodo:List.of("EFECTIVO","YAPE","PLIN","TARJETA")) montos.put(metodo,BigDecimal.ZERO);
        em.createQuery("select p.metodo,sum(p.monto) from Pago p where p.fecha>=:inicio and p.fecha<:fin group by p.metodo",Object[].class)
            .setParameter("inicio",dia.atStartOfDay()).setParameter("fin",dia.plusDays(1).atStartOfDay())
            .getResultList().forEach(r->montos.put((String)r[0],(BigDecimal)r[1]));
        return montos;
    }

    @Transactional
    public Turno cerrar(Arqueo datos) {
        var ahora=bloquearCaja();
        var turno=ultimo();
        if(turno==null || turno.getCierre()!=null || !turno.getId().equals(datos.turno()))
            throw new Conflicto("Actualiza el estado de caja.");
        var nota=validar(datos);
        var montos=importes(turno.getDia());
        var esperado=turno.getInicial().add(montos.get("EFECTIVO"));
        if(datos.esperado()==null || esperado.compareTo(datos.esperado())!=0)
            throw new Conflicto("Cambió el efectivo. Actualiza y vuelve a contar.");
        var diferencia=datos.importe().subtract(esperado);
        if(diferencia.signum()!=0 && nota.isBlank()) throw new IllegalArgumentException("Explica la diferencia.");
        turno.setCierre(ahora);
        turno.setCerradoPor(actor());
        turno.setObservacion(nota);
        turno.setContado(datos.importe());
        turno.setEsperado(esperado);
        turno.setDiferencia(diferencia);
        turno.setTotal(montos.values().stream().reduce(BigDecimal.ZERO,BigDecimal::add));
        return turno;
    }

    @Transactional(readOnly=true)
    public Map<String,Object> actual() {
        var hoy=LocalDate.now();
        var turno=ultimo();
        boolean abierta=turno!=null && turno.getCierre()==null;
        var dia=abierta?turno.getDia():hoy;
        if(turno!=null && !turno.getDia().equals(dia)) turno=null;
        var datos=new HashMap<String,Object>();
        datos.put("dia",dia);
        datos.put("anterior",!dia.equals(hoy));
        datos.put("turno",turno);
        datos.put("estado",abierta?"ABIERTA":(turno!=null || em.find(Cierre.class,dia)!=null?"CERRADA":"SIN APERTURA"));
        datos.put("montos",importes(dia));
        datos.put("movimientos",movimientos(dia));
        return datos;
    }

    private List<Object[]> movimientos(LocalDate dia) {
        return em.createQuery("select p.fecha,p.pedido.id,p.metodo,p.monto,p.trabajador from Pago p where p.fecha>=:inicio and p.fecha<:fin order by p.fecha desc,p.id desc",Object[].class)
            .setParameter("inicio",dia.atStartOfDay()).setParameter("fin",dia.plusDays(1).atStartOfDay()).getResultList();
    }

    @Transactional(readOnly=true)
    public Map<String,Object> historial() {
        return Map.of("turnos",em.createQuery("from Turno where cierre is not null order by id desc",Turno.class).getResultList(),
            "anteriores",em.createQuery("from Cierre order by dia desc",Cierre.class).getResultList());
    }

    @Transactional(readOnly=true)
    public Map<String,Object> resumen() {
        var dia=LocalDate.now();
        var datos=new HashMap<String,Object>();
        var semana=new LinkedHashMap<String,BigDecimal>();
        for(int i=6;i>=0;i--) semana.put(dia.minusDays(i).toString(),ingresos(dia.minusDays(i)));
        datos.put("semana",semana);
        datos.put("movimientos",movimientos(dia));
        datos.put("servicios",em.createQuery("select d.servicio.nombre,count(d) from Pedido p join p.detalles d where p.estado <> 'CANCELADO' group by d.servicio.nombre order by count(d) desc").setMaxResults(5).getResultList());
        datos.put("clientes",em.createQuery("select count(c) from Cliente c").getSingleResult());
        return datos;
    }
}
