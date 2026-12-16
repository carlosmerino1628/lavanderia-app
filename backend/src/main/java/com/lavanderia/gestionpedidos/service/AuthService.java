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

    @org.springframework.transaction.annotation.Transactional
    public LoginResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByUsername(request.username())
                .orElseThrow(() -> new BadCredentialsException("Usuario o contraseña incorrectos"));

        if (Boolean.FALSE.equals(usuario.getActivo()) || !passwordEncoder.matches(request.password(), usuario.getPassword())) {
            throw new BadCredentialsException("Usuario o contraseña incorrectos");
        }

        usuario.setUltimaConexion(java.time.LocalDateTime.now());
        usuarioRepository.save(usuario);
        return new LoginResponse(usuario.getId(), usuario.getUsername(), usuario.getRol(), "Login exitoso");
    }
}
