package com.lavanderia.gestionpedidos.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import lombok.*;

@Entity @Table(name="cierre_caja")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Cierre {
    @Id private LocalDate dia;
    private LocalDateTime fecha;
    private String responsable;
    private BigDecimal total;
}
