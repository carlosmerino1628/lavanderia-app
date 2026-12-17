package com.lavanderia.gestionpedidos;

import com.lavanderia.gestionpedidos.service.CajaService;
import com.lavanderia.gestionpedidos.service.CajaService.Arqueo;
import com.lavanderia.gestionpedidos.repository.PedidoRepository;
import com.lavanderia.gestionpedidos.exception.Conflicto;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class CajaTest {
    @Autowired CajaService caja;
    @Autowired PedidoRepository repo;

    @AfterEach void limpiar(){ SecurityContextHolder.clearContext(); }

    @Test void pagina() {
        var dia=LocalDate.now();
        var pagina=repo.pagina(dia.minusYears(1).atStartOfDay(),dia.plusDays(1).atStartOfDay(),
            "TODOS",true,"",-1L,org.springframework.data.domain.PageRequest.of(0,5));
        assertTrue(pagina.getContent().size()<=5);
        assertTrue(pagina.stream().noneMatch(p->"ENTREGADO".equals(p.getEstado())));
        caja.resumen();
    }

    @Test void sinAperturaNoSeCobra() {
        Assumptions.assumeFalse(caja.abiertaHoy());
        assertThrows(Conflicto.class,()->caja.registrar(new com.lavanderia.gestionpedidos.model.Pedido(),BigDecimal.ONE,"EFECTIVO"));
    }

    @Test void aperturaDuplicada() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("prueba",null,"ROLE_TRABAJADOR"));
        Assumptions.assumeTrue("SIN APERTURA".equals(caja.actual().get("estado")));
        var apertura=new Arqueo(BigDecimal.ZERO,"",null,null);
        caja.abrir(apertura,false);
        assertThrows(Conflicto.class,()->caja.abrir(apertura,false));
    }

    @Test void arqueo() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("prueba",null,"ROLE_ADMIN"));
        var estado=caja.actual();
        Assumptions.assumeTrue("SIN APERTURA".equals(estado.get("estado")));
        var base=BigDecimal.TEN;
        var turno=caja.abrir(new Arqueo(base,"",null,null),false);
        assertTrue(caja.abiertaHoy());
        var esperado=base.add((BigDecimal)((Map<?,?>)estado.get("montos")).get("EFECTIVO"));
        var cierre=caja.cerrar(new Arqueo(esperado,"",turno.getId(),esperado));
        assertFalse(caja.abiertaHoy());
        assertEquals(0,cierre.getDiferencia().signum());
        var nuevo=caja.abrir(new Arqueo(BigDecimal.ZERO,"Corrección",turno.getId(),null),true);
        assertEquals(0,base.compareTo(nuevo.getInicial()));
        assertNotEquals(turno.getId(),nuevo.getId());
        assertThrows(IllegalArgumentException.class,()->caja.cerrar(new Arqueo(BigDecimal.ZERO,"",nuevo.getId(),esperado)));
    }
}
