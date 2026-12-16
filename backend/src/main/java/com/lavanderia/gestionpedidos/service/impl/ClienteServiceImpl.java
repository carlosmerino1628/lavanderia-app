package com.lavanderia.gestionpedidos.service.impl;

import com.lavanderia.gestionpedidos.model.Cliente;
import com.lavanderia.gestionpedidos.repository.ClienteRepository;
import com.lavanderia.gestionpedidos.service.ClienteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ClienteServiceImpl implements ClienteService {

    @Autowired
    private com.lavanderia.gestionpedidos.repository.PedidoRepository pedidos;

    @Autowired
    private ClienteRepository clienteRepository;

    @Override
    public List<Cliente> listarTodos() {
        return clienteRepository.findAll();
    }

    @Override
    public Cliente buscarPorId(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new java.util.NoSuchElementException("Cliente no encontrado con ID: " + id));
    }

    @Override
    public Cliente guardar(Cliente cliente) {
        if(cliente.getNombre()==null || cliente.getNombre().isBlank() || cliente.getNombre().length()>100
                || cliente.getTelefono()==null || cliente.getTelefono().isBlank() || cliente.getTelefono().length()>15
                || (cliente.getDireccion()!=null && cliente.getDireccion().length()>200))
            throw new IllegalArgumentException("Revisa el nombre, teléfono y dirección del cliente.");
        cliente.setTelefono(cliente.getTelefono().trim());
        Cliente existente = clienteRepository.findByTelefono(cliente.getTelefono());
        
        // Si ya existe un cliente con ese teléfono y no es el mismo ID que estamos editando
        if (existente != null && !existente.getId().equals(cliente.getId())) {
            throw new com.lavanderia.gestionpedidos.exception.Conflicto("Ya existe un cliente registrado con el teléfono " + cliente.getTelefono() + " (" + existente.getNombre() + ")");
        }
        
        return clienteRepository.save(cliente);
    }


    @Override
    public void eliminar(Long id) {
        buscarPorId(id);
        if (pedidos.existsByClienteId(id))
            throw new com.lavanderia.gestionpedidos.exception.Conflicto("No se puede eliminar al cliente porque tiene pedidos asociados.");
        clienteRepository.deleteById(id);
    }

    @Override
    public List<Cliente> buscarPorNombre(String nombre) {
        return clienteRepository.findByNombreContainingIgnoreCase(nombre);
    }
}
