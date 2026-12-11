package com.lavanderia.gestionpedidos.security;

import com.lavanderia.gestionpedidos.model.Usuario;
import com.lavanderia.gestionpedidos.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        usuarioRepository.findByUsername("admin").ifPresent(usuarioRepository::delete);

        if (!usuarioRepository.existsByUsername("soloadministrador")) {
            usuarioRepository.save(
                    new Usuario(null, "soloadministrador",
                            passwordEncoder.encode("soloadministrador12345"), "ADMIN"));
        }
    }
}