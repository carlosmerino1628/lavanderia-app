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
    private ClienteRepository clienteRepository;

    @Override
    public List<Cliente> listarTodos() {
        return clienteRepository.findAll();
    }

    @Override
    public Cliente buscarPorId(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Cliente no encontrado con ID: " + id));
    }

    @Override
    public Cliente guardar(Cliente cliente) {
        Cliente existente = clienteRepository.findByTelefono(cliente.getTelefono());
        
        // Si ya existe un cliente con ese teléfono y no es el mismo ID que estamos editando
        if (existente != null && !existente.getId().equals(cliente.getId())) {
            throw new RuntimeException("Ya existe un cliente registrado con el teléfono " + cliente.getTelefono() + " (" + existente.getNombre() + ")");
        }
        
        return clienteRepository.save(cliente);
    }


    @Override
    public void eliminar(Long id) {
        clienteRepository.deleteById(id);
    }

    @Override
    public List<Cliente> buscarPorNombre(String nombre) {
        return clienteRepository.findByNombreContainingIgnoreCase(nombre);
    }
}
