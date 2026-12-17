package com.lavanderia.gestionpedidos.controller;

import com.lavanderia.gestionpedidos.model.Pedido;
import com.lavanderia.gestionpedidos.service.PedidoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pedidos")
@CrossOrigin(origins = "http://localhost:4200")
public class PedidoController {

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private com.lavanderia.gestionpedidos.repository.PedidoRepository repo;

    @Autowired
    private com.lavanderia.gestionpedidos.service.CajaService caja;

    @GetMapping("/pagina")
    public java.util.Map<String,Object> pagina(@RequestParam int pagina, @RequestParam int cantidad,
            @RequestParam String estado, @RequestParam boolean pendientes, @RequestParam String texto,
            @RequestParam(required=false) java.time.LocalDate fecha) {
        if(pagina<0 || !List.of(5,10,20,50).contains(cantidad) || texto.length()>100)
            throw new IllegalArgumentException("Revisa los filtros.");
        texto=texto.strip();
        long ticket=-1;
        try { ticket=Long.parseLong(texto.replaceFirst("^#","")); }
        catch(NumberFormatException ignored) { /* Buscar por cliente */ }
        var desde=fecha==null?java.time.LocalDate.of(1753,1,1):fecha;
        var hasta=fecha==null?java.time.LocalDate.of(9999,12,31):fecha.plusDays(1);
        var resultado=repo.pagina(desde.atStartOfDay(),hasta.atStartOfDay(),estado,pendientes,
            texto,ticket,org.springframework.data.domain.PageRequest.of(pagina,cantidad));
        return java.util.Map.of("pedidos",resultado.getContent(),"total",resultado.getTotalElements(),"abierta",caja.abiertaHoy());
    }

    @GetMapping
    public List<Pedido> listarPedidos() {
        return pedidoService.listarTodos();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Pedido> obtenerPedido(@PathVariable Long id) {
        return ResponseEntity.ok(pedidoService.buscarPorId(id));
    }

    @GetMapping("/estado/{estado}")
    public List<Pedido> listarPorEstado(@PathVariable String estado) {
        return pedidoService.listarPorEstado(estado);
    }

    @PostMapping
    public ResponseEntity<Pedido> registrarPedido(@RequestBody Pedido pedido) {
        return ResponseEntity.ok(pedidoService.registrarPedido(pedido));
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<Pedido> actualizarEstado(@PathVariable Long id, @RequestParam String estado) {
        return ResponseEntity.ok(pedidoService.actualizarEstado(id, estado));
    }

}
