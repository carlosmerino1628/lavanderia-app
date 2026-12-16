package com.lavanderia.gestionpedidos.controller;

import com.lavanderia.gestionpedidos.model.Usuario;
import com.lavanderia.gestionpedidos.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    public record Cuenta(String username, String rol, String nombre, String telefono, boolean activo, java.time.LocalDateTime ultimaConexion) {}
    private Cuenta cuenta(Usuario u) {
        return new Cuenta(u.getUsername(), u.getRol(), u.getNombre(), u.getTelefono(),
                !Boolean.FALSE.equals(u.getActivo()), u.getUltimaConexion());
    }
    public record Edicion(String nombre, String telefono, String rol, boolean activo, String password) {}

    @PutMapping("/{username}")
    public ResponseEntity<Cuenta> editar(@PathVariable String username, @RequestBody Edicion datos, java.security.Principal actor) {
        var u = usuarios.findByUsername(username).orElseThrow();
        if (!List.of("ADMIN", "TRABAJADOR").contains(datos.rol())
                || (u.getUsername().equalsIgnoreCase(actor.getName()) && (!datos.activo() || !"ADMIN".equals(datos.rol())))
                || (datos.nombre()!=null && datos.nombre().length()>100)
                || (datos.telefono()!=null && datos.telefono().length()>20)) return ResponseEntity.badRequest().build();
        if (datos.password()!=null && !datos.password().isEmpty()) {
            if (datos.password().isBlank() || datos.password().length()<10 || datos.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
                return ResponseEntity.badRequest().build();
            u.setPassword(encoder.encode(datos.password()));
        }
        u.setNombre(datos.nombre());
        u.setTelefono(datos.telefono());
        u.setRol(datos.rol());
        u.setActivo(datos.activo());
        return ResponseEntity.ok(cuenta(usuarios.save(u)));
    }
    public record Alta(String username, String password, String rol) {}

    @GetMapping
    public List<Cuenta> listar() {
        return usuarios.findAll().stream().map(u -> cuenta(u)).toList();
    }

    @PostMapping
    public ResponseEntity<Cuenta> crear(@RequestBody Alta datos) {
        if (datos.username() == null || !datos.username().matches("[a-zA-Z0-9_-]{3,50}")
                || datos.password() == null || datos.password().isBlank() || datos.password().length() < 10
                || datos.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72
                || !("ADMIN".equals(datos.rol()) || "TRABAJADOR".equals(datos.rol()))) {
            return ResponseEntity.badRequest().build();
        }
        if (usuarios.existsByUsername(datos.username())) return ResponseEntity.status(409).build();
        var u = usuarios.save(new Usuario(null, datos.username(), encoder.encode(datos.password()), datos.rol()));
        return ResponseEntity.status(201).body(cuenta(u));
    }
}
