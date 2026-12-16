package com.lavanderia.gestionpedidos.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.*;

@Entity @Table(name="pagos")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Pago {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false) private Pedido pedido;
    private BigDecimal monto;
    private String metodo;
    private String trabajador;
    private LocalDateTime fecha;
}
