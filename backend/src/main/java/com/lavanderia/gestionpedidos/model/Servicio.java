package com.lavanderia.gestionpedidos.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

@Entity
@Table(name = "servicios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Servicio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre; // Ej: Lavado por kilo, Lavado al seco terno, Edredón

    @Column(nullable = false, length = 20)
    private String unidadMedida; // Ej: KILO, UNIDAD

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUnitario; // BigDecimal es ideal para dinero (evita errores de redondeo)

    private Boolean activo = true;
}
