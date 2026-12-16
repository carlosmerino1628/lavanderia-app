package com.lavanderia.gestionpedidos.model;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name="operaciones_unicas")
public class Operacion {
    @Id private UUID clave;
    protected Operacion() {}
    public Operacion(UUID clave) {
        if (clave == null) throw new IllegalArgumentException("Falta el identificador de operación.");
        this.clave = clave;
    }
}
