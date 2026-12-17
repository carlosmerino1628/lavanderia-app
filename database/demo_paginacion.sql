-- Ejecutar manualmente en una base de pruebas tras iniciar el backend.
-- Crea 53 clientes, servicios y pedidos pendientes (S/ 1022). No registra pagos.
-- Los pedidos se asignan al día de la primera ejecución.
USE lavanderia;
SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRY
    BEGIN TRANSACTION;
    DECLARE @bloqueo int;
    EXEC @bloqueo = sys.sp_getapplock @Resource = 'DemoPag', @LockMode = 'Exclusive',
        @LockOwner = 'Transaction', @LockTimeout = 10000;
    IF @bloqueo < 0 THROW 50001, 'No se pudo reservar el lote DemoPag.', 1;

    IF EXISTS (SELECT 1 FROM clientes WHERE telefono LIKE '900990%' OR nombre LIKE 'DemoPag %')
       OR EXISTS (SELECT 1 FROM servicios WHERE nombre LIKE 'DemoPag %')
       OR EXISTS (SELECT 1 FROM pedidos WHERE trabajador = 'DemoPag' OR observaciones LIKE 'DemoPag %')
    BEGIN
        -- Corrige solo los nombres de clientes de la carga anterior.
        UPDATE c SET nombre = SUBSTRING(c.nombre, 15, 100)
        FROM clientes c
        WHERE c.nombre LIKE 'DemoPag [0-9][0-9][0-9] - _%'
          AND c.telefono = CONCAT('900990', SUBSTRING(c.nombre, 9, 3))
          AND c.direccion = CONCAT('Calle de prueba ', TRY_CONVERT(int, SUBSTRING(c.nombre, 9, 3)));
        PRINT CONCAT('Nombres corregidos: ', @@ROWCOUNT, '. No se insertaron registros.');
        COMMIT;
        RETURN;
    END;

    DECLARE @ahora datetime2 = SYSDATETIME();
    DECLARE @lote TABLE (etiqueta char(3) PRIMARY KEY, n int, cant int, precio decimal(10,2));
    ;WITH serie AS (SELECT 1 n UNION ALL SELECT n+1 FROM serie WHERE n<53)
    INSERT INTO @lote
    SELECT RIGHT('000'+CAST(n AS varchar(3)),3), n, 1+n%3, 4+n%12 FROM serie;

    INSERT INTO clientes (nombre, telefono, direccion)
    SELECT CONCAT(CHOOSE(1+n%7,'Ana','Pedro','Lucia','Elena','Jose','Rosa','Diego'),' ',
                  CHOOSE(1+n%8,'Rios','Rojas','Garcia','Perez','Ramos','Torres','Ruiz','Flores')),
           CONCAT('900990',etiqueta), CONCAT('Calle de prueba ',n)
    FROM @lote;

    INSERT INTO servicios (nombre, unidad_medida, precio_unitario, activo)
    SELECT CONCAT('DemoPag ',etiqueta,' - ',
                  CHOOSE(1+n%4,'Lavado','Planchado','Limpieza','Lavado especial'),' de ',
                  CHOOSE(1+n%7,'pantalon','falda','manta','chaqueta','camisa','abrigo','cortina')),
           'UNIDAD', precio, 1
    FROM @lote;

    INSERT INTO pedidos (estado, estado_pago, fecha_entrega_estimada, fecha_recepcion,
                         observaciones, total_pagar, cliente_id, abonado, trabajador)
    SELECT CHOOSE(1+n%3,'RECIBIDO','EN_PROCESO','LISTO'), 'PENDIENTE',
           DATEADD(day,1+n%3,@ahora), DATEADD(second,n-54,@ahora),
           CONCAT('DemoPag ',etiqueta), precio*cant, c.id, 0, 'DemoPag'
    FROM @lote JOIN clientes c ON c.telefono = CONCAT('900990',etiqueta);

    INSERT INTO detalle_pedidos (cantidad, descripcion_prenda, precio_unitario, subtotal, servicio_id, pedido_id)
    SELECT cant, p.observaciones, precio, precio*cant, s.id, p.id
    FROM @lote
    JOIN pedidos p ON p.observaciones = CONCAT('DemoPag ',etiqueta)
    JOIN servicios s ON s.nombre LIKE CONCAT('DemoPag ',etiqueta,' - %');

    IF @@ROWCOUNT <> 53 THROW 50002, 'Lote incompleto. Se cancela la carga.', 1;
    COMMIT;
    PRINT 'DemoPag cargado correctamente.';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK;
    THROW;
END CATCH;
