package com.lavanderia.gestionpedidos.security;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, com.lavanderia.gestionpedidos.repository.UsuarioRepository usuarios) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                    .requestMatchers("/api/auth/login").permitAll()
                    .requestMatchers("/api/caja/actual","/api/caja/apertura","/api/caja/cierre").hasAnyRole("ADMIN","TRABAJADOR")
                    .requestMatchers("/api/usuarios/**", "/api/caja/**").hasRole("ADMIN")
                    .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/servicios/**").authenticated()
                    .requestMatchers("/api/servicios/**").hasRole("ADMIN")
                    .requestMatchers(org.springframework.http.HttpMethod.DELETE, "/api/clientes/**").hasRole("ADMIN")
                    .anyRequest().hasAnyRole("ADMIN", "TRABAJADOR"))
                .exceptionHandling(e -> e.authenticationEntryPoint((req,res,ex) -> res.setStatus(401)))
                .logout(l -> l.logoutUrl("/api/auth/logout").logoutSuccessHandler((req,res,a) -> res.setStatus(204)));
        http.addFilterBefore(new org.springframework.web.filter.OncePerRequestFilter() {
            @Override protected void doFilterInternal(jakarta.servlet.http.HttpServletRequest req,
                    jakarta.servlet.http.HttpServletResponse res, jakarta.servlet.FilterChain chain)
                    throws java.io.IOException, jakarta.servlet.ServletException {
                var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
                if (auth != null && !"/api/auth/login".equals(req.getRequestURI())
                        && !(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)
                        && usuarios.findByUsername(auth.getName()).filter(u -> !Boolean.FALSE.equals(u.getActivo())
                            && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + u.getRol()))).isEmpty()) {
                    if (req.getSession(false)!=null) req.getSession().invalidate();
                    res.setStatus(401);
                    return;
                }
                chain.doFilter(req,res);
            }
        }, org.springframework.security.web.access.intercept.AuthorizationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:4200"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        config.setAllowCredentials(true);
        config.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
