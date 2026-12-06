package com.lavanderia.gestionpedidos.service;

import com.lavanderia.gestionpedidos.model.Cliente;
import java.util.List;

public interface ClienteService {
    List<Cliente> listarTodos();
    Cliente buscarPorId(Long id);
    Cliente guardar(Cliente cliente);
    void eliminar(Long id);
    List<Cliente> buscarPorNombre(String nombre);
}
