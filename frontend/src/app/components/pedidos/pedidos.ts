import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { PedidoService } from '../../services/pedido.service';
import { ClienteService } from '../../services/cliente.service';
import { ServicioService } from '../../services/servicio.service';
import { Pedido, DetallePedido } from '../../models/pedido.model';
import { Cliente } from '../../models/cliente.model';
import { Servicio } from '../../models/servicio.model';

@Component({
  selector: 'app-pedidos',
  imports: [FormsModule, CurrencyPipe, DatePipe],
  templateUrl: './pedidos.html',
  styleUrl: './pedidos.css',
})
export class Pedidos implements OnInit {
  private pedidoService = inject(PedidoService);
  private clienteService = inject(ClienteService);
  private servicioService = inject(ServicioService);

  // Listas reactivas con signal()
  listaPedidos = signal<Pedido[]>([]);
  listaClientes = signal<Cliente[]>([]);
  listaServicios = signal<Servicio[]>([]);

  // Campos del formulario de nuevo pedido
  clienteSeleccionadoId: number | null = null;
  estadoPago: string = 'PENDIENTE';
  observaciones: string = '';

  // Campos para agregar cada línea (detalle) al pedido
  servicioSeleccionadoId: number | null = null;
  cantidadItem: number = 1;
  descripcionPrenda: string = '';

  // Carrito temporal de detalles antes de guardar
  detallesCarrito = signal<DetallePedido[]>([]);

  // Filtro de la tabla de pedidos
  filtroEstado: string = 'TODOS';

  mensajeExito = signal<string>('');
  mensajeError = signal<string>('');

  ngOnInit(): void {
    this.cargarDatosIniciales();
  }

  cargarDatosIniciales(): void {
    this.cargarPedidos();

    this.clienteService.listar().subscribe({
      next: (data) => this.listaClientes.set(data),
    });

    this.servicioService.listarActivos().subscribe({
      next: (data) => this.listaServicios.set(data),
    });
  }

  cargarPedidos(): void {
    if (this.filtroEstado === 'TODOS') {
      this.pedidoService.listar().subscribe({
        next: (data) => this.listaPedidos.set(data),
      });
    } else {
      this.pedidoService.listarPorEstado(this.filtroEstado).subscribe({
        next: (data) => this.listaPedidos.set(data),
      });
    }
  }

  agregarAlCarrito(): void {
    this.mensajeError.set('');

    if (!this.servicioSeleccionadoId || this.cantidadItem <= 0) {
      this.mensajeError.set('Selecciona un servicio e ingresa una cantidad válida mayor a 0.');
      return;
    }

    const servicioEncontrado = this.listaServicios().find(
      (s) => s.id === Number(this.servicioSeleccionadoId),
    );
    if (!servicioEncontrado) return;

    const subtotalCalculado = servicioEncontrado.precioUnitario * this.cantidadItem;

    const nuevoDetalle: DetallePedido = {
      servicio: servicioEncontrado,
      cantidad: this.cantidadItem,
      precioUnitario: servicioEncontrado.precioUnitario,
      subtotal: subtotalCalculado,
      descripcionPrenda: this.descripcionPrenda,
    };

    this.detallesCarrito.update((actual) => [...actual, nuevoDetalle]);

    // Limpiar solo los campos del ítem
    this.servicioSeleccionadoId = null;
    this.cantidadItem = 1;
    this.descripcionPrenda = '';
  }

  quitarDelCarrito(index: number): void {
    this.detallesCarrito.update((actual) => actual.filter((_, i) => i !== index));
  }

  calcularTotalCarrito(): number {
    return this.detallesCarrito().reduce((suma, item) => suma + (item.subtotal || 0), 0);
  }

  guardarPedido(): void {
    this.mensajeError.set('');

    if (!this.clienteSeleccionadoId) {
      this.mensajeError.set('Debes seleccionar un cliente para registrar el pedido.');
      return;
    }

    if (this.detallesCarrito().length === 0) {
      this.mensajeError.set('Agrega al menos una prenda o servicio al pedido.');
      return;
    }

    const nuevoPedido: Pedido = {
      cliente: { id: Number(this.clienteSeleccionadoId), nombre: '', telefono: '' },
      estadoPago: this.estadoPago,
      observaciones: this.observaciones,
      detalles: this.detallesCarrito(),
    };

    this.pedidoService.registrar(nuevoPedido).subscribe({
      next: (pedidoGuardado) => {
        this.mostrarMensaje(`¡Pedido #${pedidoGuardado.id} registrado con éxito!`);
        this.limpiarFormularioPedido();
        this.cargarPedidos();
      },
      error: (err) => {
        this.mensajeError.set(err.error?.mensaje || 'Ocurrió un error al registrar el pedido.');
      },
    });
  }

  cambiarEstado(id: number | undefined, nuevoEstado: string): void {
    if (!id) return;
    this.pedidoService.actualizarEstado(id, nuevoEstado).subscribe({
      next: () => {
        this.mostrarMensaje(`Estado del pedido #${id} actualizado a ${nuevoEstado}.`);
        this.cargarPedidos();
      },
    });
  }

  marcarComoPagado(id: number | undefined): void {
    if (!id) return;
    this.pedidoService.actualizarEstadoPago(id, 'PAGADO').subscribe({
      next: () => {
        this.mostrarMensaje(`Pedido #${id} marcado como PAGADO.`);
        this.cargarPedidos();
      },
    });
  }

  limpiarFormularioPedido(): void {
    this.clienteSeleccionadoId = null;
    this.estadoPago = 'PENDIENTE';
    this.observaciones = '';
    this.detallesCarrito.set([]);
  }

  private mostrarMensaje(texto: string): void {
    this.mensajeExito.set(texto);
    setTimeout(() => this.mensajeExito.set(''), 4000);
  }

  // --- MÉTODOS PARA EL RESUMEN DE CAJA DEL DÍA ---

  private esDeHoy(fechaStr?: string): boolean {
    if (!fechaStr) return false;
    const hoyLocal = new Date().toLocaleDateString('en-CA'); // Devuelve YYYY-MM-DD en tu hora local
    return fechaStr.startsWith(hoyLocal);
  }

  totalCobradoHoy(): number {
    return this.listaPedidos()
      .filter((p) => this.esDeHoy(p.fechaRecepcion) && p.estadoPago === 'PAGADO')
      .reduce((suma, p) => suma + (p.totalPagar || 0), 0);
  }

  totalPorCobrarHoy(): number {
    return this.listaPedidos()
      .filter((p) => this.esDeHoy(p.fechaRecepcion) && p.estadoPago !== 'PAGADO')
      .reduce((suma, p) => suma + (p.totalPagar || 0), 0);
  }

  cantidadPedidosHoy(): number {
    return this.listaPedidos().filter((p) => this.esDeHoy(p.fechaRecepcion)).length;
  }

  cantidadListosParaEntrega(): number {
    return this.listaPedidos().filter((p) => p.estado === 'LISTO').length;
  }
}
