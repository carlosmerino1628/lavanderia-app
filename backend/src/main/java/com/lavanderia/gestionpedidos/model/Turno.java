package com.lavanderia.gestionpedidos.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import lombok.*;

@Entity @Table(name="turnos_caja")
@Getter @Setter @NoArgsConstructor
public class Turno {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    private LocalDate dia;
    private LocalDateTime apertura, cierre;
    private String abiertoPor, cerradoPor;
    private String motivo, observacion;
    @Column(precision=14,scale=2)
    private BigDecimal inicial;
    private BigDecimal esperado, contado, diferencia, total;
}
