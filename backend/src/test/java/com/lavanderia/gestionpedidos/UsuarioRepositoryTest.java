package com.lavanderia.gestionpedidos;

import com.lavanderia.gestionpedidos.model.Usuario;
import com.lavanderia.gestionpedidos.repository.UsuarioRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UsuarioRepositoryTest {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    void insertarUsuario() {
        Usuario guardado = usuarioRepository.save(
                new Usuario(null, "test_insertar", "hash123", "EMPLEADO"));

        assertNotNull(guardado.getId());
        assertTrue(usuarioRepository.findByUsername("test_insertar").isPresent());
    }

    @Test
    void actualizarUsuario() {
        Usuario usuario = usuarioRepository.save(
                new Usuario(null, "test_actualizar", "hash123", "EMPLEADO"));

        usuario.setRol("ADMIN");
        usuarioRepository.saveAndFlush(usuario);

        Usuario actualizado = usuarioRepository.findById(usuario.getId()).orElseThrow();
        assertEquals("ADMIN", actualizado.getRol());
    }

    @Test
    void eliminarUsuario() {
        Usuario usuario = usuarioRepository.save(
                new Usuario(null, "test_eliminar", "hash123", "EMPLEADO"));

        usuarioRepository.deleteById(usuario.getId());
        usuarioRepository.flush();

        assertFalse(usuarioRepository.existsById(usuario.getId()));
    }

    @Test
    void listarUsuarios() {
        usuarioRepository.save(new Usuario(null, "test_listar_1", "hash123", "EMPLEADO"));
        usuarioRepository.save(new Usuario(null, "test_listar_2", "hash123", "EMPLEADO"));

        List<Usuario> usuarios = usuarioRepository.findAll();

        assertTrue(usuarios.size() >= 2);
    }
}