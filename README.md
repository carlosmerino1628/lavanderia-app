# Sistema de Gestión de Pedidos para Lavandería

Aplicación web **Full Stack** desarrollada para administrar la recepción de prendas, catálogo de servicios, control de clientes y seguimiento de pedidos y caja diaria de una lavandería.

---

## Tecnologías Utilizadas

- **Backend:** Java, Spring Boot, Spring Web (API REST), Spring Data JPA, Lombok, Maven.
- **Base de Datos:** Microsoft SQL Server.
- **Frontend:** Angular (v22), TypeScript, Bootstrap 5, Bootstrap Icons.

---

## Arquitectura y Estructura del Repositorio

```text
lavanderia-app/
├── backend/       # API REST en Spring Boot (puerto 8080)
├── frontend/      # Aplicación web en Angular (puerto 4200)
└── database/      # Scripts SQL de inicialización
```

### Capas del Backend (`com.lavanderia.gestionpedidos`)

- **`model`:** Entidades JPA (`Cliente`, `Servicio`, `Pedido`, `DetallePedido`).
- **`repository`:** Interfaces de acceso a datos con Spring Data JPA.
- **`service` / `service.impl`:** Lógica de negocio, validación de duplicados y cálculo automático de subtotales y totales.
- **`controller`:** Controladores REST (`/api/clientes`, `/api/servicios`, `/api/pedidos`).
- **`exception`:** Manejo global de excepciones con `@RestControllerAdvice`.

---

## Funcionalidades Principales

1. **Gestión de Clientes:** Registro, búsqueda por nombre, edición, eliminación y validación para evitar teléfonos duplicados.
2. **Catálogo de Tarifas y Servicios:** Administración de precios por kilo o por unidad (prendas, ternos, edredones) reflejados en tiempo real en la portada.
3. **Gestión de Pedidos (Tickets):**
   - Creación de pedidos con múltiples ítems/prendas y cálculo automático de montos.
   - Control de flujo operativo (`RECIBIDO` → `EN_PROCESO` → `LISTO` → `ENTREGADO`).
   - Control de estado de pago (`PENDIENTE`, `ADELANTO`, `PAGADO`).
4. **Resumen de Caja Diaria:** Indicadores en tiempo real de lo cobrado hoy, montos pendientes por cobrar, tickets ingresados en el día y pedidos listos para entrega.

---

## Guía de Ejecución Local

### 1. Base de Datos (MS SQL Server)

1. Abrir SQL Server Management Studio (SSMS) y ejecutar los scripts ubicados en la carpeta `database/` (o crear la base de datos `LavanderiaDB`).
2. Verificar usuario, contraseña y puerto (`1433`) en `backend/src/main/resources/application.properties`.

### 2. Backend (Spring Boot)

1. Importar la carpeta `backend/` como proyecto Maven existente en **Spring Tool Suite (STS) / Eclipse**.
2. Ejecutar la clase principal como **Spring Boot App**.
3. El servidor iniciará en `http://localhost:8080` y Hibernate generará las tablas automáticamente.

### 3. Frontend (Angular)

1. Abrir una terminal dentro de la carpeta `frontend/`.
2. Instalar dependencias:
   ```bash
   npm install
   ```
3. Iniciar el servidor de desarrollo:
   ```bash
   ng serve -o
   ```
4. Abrir en el navegador `http://localhost:4200`.
