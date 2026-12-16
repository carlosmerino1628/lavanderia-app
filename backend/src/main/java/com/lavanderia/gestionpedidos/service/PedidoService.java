package com.lavanderia.gestionpedidos.service;

import com.lavanderia.gestionpedidos.model.Pedido;
import java.util.List;

public interface PedidoService {
    List<Pedido> listarTodos();
    Pedido buscarPorId(Long id);
    Pedido registrarPedido(Pedido pedido);
    Pedido actualizarEstado(Long id, String nuevoEstado);

    List<Pedido> listarPorEstado(String estado);
}
