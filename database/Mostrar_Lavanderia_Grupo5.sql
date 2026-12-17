-- GRUPO 5 | Lavandería | Demostración en SQL Server Management Studio
-- Ejecuta el archivo completo con F5. Solo lee datos. Importes en soles.
-- Cambia @Ticket para consultar otro pedido. Con NULL en @Dia se usa
-- la última fecha con cobros. Para fijar una fecha usa, por ejemplo, '20261216'.
USE [lavanderia];
SET NOCOUNT ON;

DECLARE @Ticket bigint = 7;
DECLARE @Dia date = NULL;
SET @Dia = COALESCE(@Dia, (SELECT CAST(MAX(fecha) AS date) FROM dbo.pagos), CAST(GETDATE() AS date));

-- 1. Las nueve tablas del sistema. La tabla antigua usuario (singular)
-- no corresponde a la entidad usuarios que emplea la aplicación.
SELECT DB_NAME() AS Base, tabla, registros
FROM (
    SELECT 'usuarios' AS tabla, COUNT_BIG(*) AS registros FROM dbo.usuarios
    UNION ALL SELECT 'clientes', COUNT_BIG(*) FROM dbo.clientes
    UNION ALL SELECT 'servicios', COUNT_BIG(*) FROM dbo.servicios
    UNION ALL SELECT 'pedidos', COUNT_BIG(*) FROM dbo.pedidos
    UNION ALL SELECT 'detalle_pedidos', COUNT_BIG(*) FROM dbo.detalle_pedidos
    UNION ALL SELECT 'pagos', COUNT_BIG(*) FROM dbo.pagos
    UNION ALL SELECT 'turnos_caja', COUNT_BIG(*) FROM dbo.turnos_caja
    UNION ALL SELECT 'cierre_caja', COUNT_BIG(*) FROM dbo.cierre_caja
    UNION ALL SELECT 'operaciones_unicas', COUNT_BIG(*) FROM dbo.operaciones_unicas
) AS resumen;

-- 2. Relaciones que SQL Server hace cumplir mediante claves foráneas.
SELECT OBJECT_NAME(parent_object_id) AS Tabla,
       COL_NAME(parent_object_id,parent_column_id) AS ClaveForanea,
       OBJECT_NAME(referenced_object_id) AS TablaReferenciada,
       COL_NAME(referenced_object_id,referenced_column_id) AS ClaveReferenciada
FROM sys.foreign_key_columns
WHERE OBJECT_SCHEMA_NAME(parent_object_id) = 'dbo'
ORDER BY Tabla, ClaveForanea;

-- 3. Perfiles de acceso. No se muestran contraseñas ni datos de contacto.
SELECT rol, COUNT(*) AS Cuentas,
       SUM(CASE WHEN activo=1 THEN 1 ELSE 0 END) AS Activas
FROM dbo.usuarios GROUP BY rol;

-- 4. El ticket conecta al cliente con su pedido.
SELECT p.id AS Ticket, c.nombre AS Cliente, p.fecha_recepcion AS Recepcion,
       p.estado AS Estado, p.estado_pago AS EstadoPago, p.total_pagar AS Total,
       p.abonado AS Abonado,
       CASE WHEN p.estado='CANCELADO' THEN 0 ELSE p.total_pagar-p.abonado END AS Saldo
FROM dbo.pedidos p JOIN dbo.clientes c ON c.id=p.cliente_id
WHERE p.id=@Ticket;

-- 5. Cada línea conserva el precio aplicado al recibir las prendas.
SELECT s.nombre AS Servicio, s.unidad_medida AS Unidad, d.cantidad AS Cantidad,
       d.precio_unitario AS PrecioAplicado, d.subtotal AS Subtotal,
       SUM(d.subtotal) OVER () AS TotalDelDetalle
FROM dbo.detalle_pedidos d JOIN dbo.servicios s ON s.id=d.servicio_id
WHERE d.pedido_id=@Ticket ORDER BY d.id;

-- 6. Abonos del mismo ticket. Un pedido pendiente puede no tener pagos.
SELECT fecha AS Fecha, metodo AS Metodo, monto AS Importe,
       SUM(monto) OVER (ORDER BY fecha,id ROWS UNBOUNDED PRECEDING) AS Acumulado
FROM dbo.pagos WHERE pedido_id=@Ticket ORDER BY fecha,id;

-- 7. Primera página de pedidos. Cambia @Pagina a 2 para mostrar la siguiente.
DECLARE @Pagina int=1, @Filas int=10;
SELECT p.id AS Ticket, c.nombre AS Cliente, p.estado AS Estado,
       p.total_pagar AS Total, COUNT(*) OVER () AS TotalRegistros
FROM dbo.pedidos p JOIN dbo.clientes c ON c.id=p.cliente_id
WHERE p.fecha_recepcion>=@Dia AND p.fecha_recepcion<DATEADD(day,1,@Dia)
ORDER BY p.fecha_recepcion DESC,p.id DESC
OFFSET ((@Pagina-1)*@Filas) ROWS FETCH NEXT @Filas ROWS ONLY;

-- 8. Separar los pedidos de paginación para explicar su efecto en el saldo.
SELECT CASE WHEN trabajador='DemoPag' THEN 'Prueba de paginación' ELSE 'Otros pedidos' END AS Grupo,
       estado AS Estado, COUNT(*) AS Pedidos,
       SUM(CASE WHEN estado='CANCELADO' THEN 0 ELSE total_pagar-abonado END) AS SaldoPendiente
FROM dbo.pedidos
GROUP BY CASE WHEN trabajador='DemoPag' THEN 'Prueba de paginación' ELSE 'Otros pedidos' END,estado
ORDER BY Grupo,Estado;

-- 9. Los ingresos se agrupan por fecha de cobro, aunque el pedido sea anterior.
SELECT @Dia AS Dia, COALESCE(metodo,'TOTAL') AS Metodo, COUNT(*) AS Cobros,
       COALESCE(SUM(monto),0) AS Recaudado
FROM dbo.pagos WHERE fecha>=@Dia AND fecha<DATEADD(day,1,@Dia)
GROUP BY ROLLUP(metodo) ORDER BY GROUPING(metodo),metodo;

-- 10. Último turno del día. La base inicial no forma parte de las ventas.
-- Si hubo reaperturas, los cierres del mismo día no se suman entre sí.
SELECT @Dia AS Dia,
       CASE WHEN t.id IS NULL THEN 'Sin turno registrado'
            WHEN t.cierre IS NULL THEN 'Abierta' ELSE 'Cerrada' END AS Caja,
       t.inicial AS BaseInicial, e.Efectivo AS CobrosEnEfectivo,
       COALESCE(t.esperado,t.inicial+e.Efectivo) AS EfectivoEsperado,
       t.contado AS EfectivoContado,t.diferencia AS Diferencia
FROM (SELECT COALESCE(SUM(monto),0) AS Efectivo FROM dbo.pagos
      WHERE metodo='EFECTIVO' AND fecha>=@Dia AND fecha<DATEADD(day,1,@Dia)) e
OUTER APPLY (SELECT TOP (1) * FROM dbo.turnos_caja WHERE dia=@Dia ORDER BY id DESC) t;

-- 11. Comprobar que los detalles y pagos coinciden con cada cabecera.
-- Se suman por separado para evitar duplicar importes en pedidos con varios abonos.
WITH detalles AS (
    SELECT pedido_id,SUM(subtotal) AS importe FROM dbo.detalle_pedidos GROUP BY pedido_id
), cobros AS (
    SELECT pedido_id,SUM(monto) AS importe FROM dbo.pagos GROUP BY pedido_id
)
SELECT COUNT(*) AS PedidosRevisados,
       COUNT(CASE WHEN d.importe IS NULL OR p.total_pagar IS NULL OR d.importe<>p.total_pagar THEN 1 END) AS TotalesConDiferencias,
       COUNT(CASE WHEN p.abonado IS NULL OR COALESCE(c.importe,0)<>p.abonado THEN 1 END) AS AbonosConDiferencias
FROM dbo.pedidos p
LEFT JOIN detalles d ON d.pedido_id=p.id
LEFT JOIN cobros c ON c.pedido_id=p.id;
