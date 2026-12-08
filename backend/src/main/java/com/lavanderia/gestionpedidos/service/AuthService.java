package com.lavanderia.gestionpedidos.service;

import com.lavanderia.gestionpedidos.dto.LoginRequest;
import com.lavanderia.gestionpedidos.dto.LoginResponse;
import com.lavanderia.gestionpedidos.model.Usuario;
import com.lavanderia.gestionpedidos.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public LoginResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByUsername(request.username())
                .orElseThrow(() -> new BadCredentialsException("Usuario o contraseña incorrectos"));

        if (!passwordEncoder.matches(request.password(), usuario.getPassword())) {
            throw new BadCredentialsException("Usuario o contraseña incorrectos");
        }

        return new LoginResponse(usuario.getId(), usuario.getUsername(), usuario.getRol(), "Login exitoso");
    }
}
