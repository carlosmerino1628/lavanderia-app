package com.lavanderia.gestionpedidos.controller;
import com.lavanderia.gestionpedidos.model.*;
import com.lavanderia.gestionpedidos.service.CajaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class CajaController {
    private final CajaService caja;

    @PostMapping("/api/pedidos/{id}/pagos")
    public Pedido cobrar(@PathVariable Long id, @RequestBody CajaService.Abono pago) {
        return caja.cobrar(id,pago);
    }

    @PostMapping("/api/caja/cierre")
    public Cierre cerrar() { return caja.cerrar(); }

    @GetMapping("/api/caja")
    public Map<String,Object> resumen() { return caja.resumen(); }
}
