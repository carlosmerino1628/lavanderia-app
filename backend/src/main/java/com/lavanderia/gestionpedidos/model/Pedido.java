package com.lavanderia.gestionpedidos.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pedidos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Pedido {

    private String trabajador;
    private BigDecimal abonado = BigDecimal.ZERO;
    @Transient private java.util.UUID operacion;
    @Transient private BigDecimal importe;
    @Transient private String metodo;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @Column(nullable = false, length = 20)
    private String estado; // RECIBIDO, EN_PROCESO, LISTO, ENTREGADO

    @Column(nullable = false, length = 20)
    private String estadoPago; // PENDIENTE, PAGADO, ADELANTO

    @Column(precision = 10, scale = 2)
    private BigDecimal totalPagar = BigDecimal.ZERO;

    private LocalDateTime fechaRecepcion = LocalDateTime.now();
    private LocalDateTime fechaEntregaEstimada;

    @Column(length = 250)
    private String observaciones;

    // Relación unidireccional: JPA crea la columna pedido_id en la tabla detalle_pedidos
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "pedido_id", nullable = false)
    private List<DetallePedido> detalles = new ArrayList<>();
}
