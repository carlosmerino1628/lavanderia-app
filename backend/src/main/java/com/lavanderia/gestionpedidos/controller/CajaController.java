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
    public Turno cerrar(@RequestBody CajaService.Arqueo datos) { return caja.cerrar(datos); }

    @PostMapping("/api/caja/apertura")
    public Turno abrir(@RequestBody CajaService.Arqueo datos) { return caja.abrir(datos,false); }

    @PostMapping("/api/caja/reapertura")
    public Turno reabrir(@RequestBody CajaService.Arqueo datos) { return caja.abrir(datos,true); }

    @GetMapping("/api/caja/actual")
    public Map<String,Object> actual() { return caja.actual(); }

    @GetMapping("/api/caja/historial")
    public Map<String,Object> historial() { return caja.historial(); }

    @GetMapping("/api/caja")
    public Map<String,Object> resumen() { return caja.resumen(); }
}
