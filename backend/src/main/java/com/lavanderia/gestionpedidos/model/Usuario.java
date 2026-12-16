package com.lavanderia.gestionpedidos.model;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor

public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 100)
    private String password;

    @Column(nullable = false, length = 20)
    private String rol;
    private String nombre;
    private String telefono;
    private Boolean activo = true;
    private java.time.LocalDateTime ultimaConexion;

    public Usuario(Long id, String username, String password, String rol) {
        this.id=id;
        this.username=username;
        this.password=password;
        this.rol=rol;
    }
}
