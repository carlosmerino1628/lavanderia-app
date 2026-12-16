import { HttpClient } from '@angular/common/http';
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
  http = inject(HttpClient);
  entrega = '';
  importe?: number;
  metodo = 'EFECTIVO';
  cobros: Record<number, number> = {};
  metodos: Record<number, string> = {};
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

  guardando = signal(false);
  cobrando = signal(new Set<number>());
  private operacion = crypto.randomUUID();
  private claves = new Map<number,string>();

  puedeAvanzar(p: Pedido, estado: string) {
    const flujo = ['RECIBIDO','EN_PROCESO','LISTO','ENTREGADO'];
    return flujo.indexOf(estado) === flujo.indexOf(p.estado || '') + 1 &&
      (estado !== 'ENTREGADO' || p.estadoPago === 'PAGADO');
  }

  guardarPedido(): void {
    if (this.guardando()) return;
    this.mensajeError.set('');

    if (!this.clienteSeleccionadoId) {
      this.mensajeError.set('Debes seleccionar un cliente para registrar el pedido.');
      return;
    }

    if (this.detallesCarrito().length === 0) {
      this.mensajeError.set('Agrega al menos una prenda o servicio al pedido.');
      return;
    }

    this.guardando.set(true);
    const nuevoPedido: Pedido = {
      operacion: this.operacion,
      cliente: { id: Number(this.clienteSeleccionadoId), nombre: '', telefono: '' },
      fechaEntregaEstimada: this.entrega || undefined, estadoPago: this.estadoPago, importe: this.importe, metodo: this.metodo,
      observaciones: this.observaciones,
      detalles: this.detallesCarrito(),
    };

    this.pedidoService.registrar(nuevoPedido).subscribe({
      next: (pedidoGuardado) => {
        this.operacion = crypto.randomUUID();
        this.guardando.set(false);
        this.mostrarMensaje(`¡Pedido #${pedidoGuardado.id} registrado con éxito!`);
        this.limpiarFormularioPedido();
        this.cargarPedidos();
      },
      error: (err) => {
        this.guardando.set(false);
        if (err.status === 409) {
          if (err.error?.mensaje?.includes('ya fue registrado')) {
            this.operacion = crypto.randomUUID();
            this.limpiarFormularioPedido();
          }
          this.cargarPedidos();
        }
        this.mensajeError.set(err.error?.mensaje || 'Ocurrió un error al registrar el pedido.');
      },
    });
  }

  cambiarEstado(id: number | undefined, nuevoEstado: string): void {
    if (!id) return;
    this.mensajeError.set('');
    this.pedidoService.actualizarEstado(id, nuevoEstado).subscribe({
      error: e => {
        this.mensajeError.set(e.error?.mensaje || 'No se pudo actualizar el estado.');
        this.cargarPedidos();
      },
      next: () => {
        this.mostrarMensaje(`Estado del pedido #${id} actualizado a ${nuevoEstado}.`);
        this.cargarPedidos();
      },
    });
  }

  cobrar(p: Pedido) {
    if (!p.id) return;
    const id = p.id;
    if(this.cobrando().has(id)) return;
    this.cobrando.update(ids => new Set(ids).add(id));
    const liberar = () => this.cobrando.update(ids => {
      const copia = new Set(ids);
      copia.delete(id);
      return copia;
    });
    const operacion = this.claves.get(id) || crypto.randomUUID();
    this.claves.set(id,operacion);
    this.http.post('http://localhost:8080/api/pedidos/' + id + '/pagos', {
      operacion, abonadoPrevio: p.abonado ?? 0,
      monto: this.cobros[id] ?? Number(((p.totalPagar ?? 0) - (p.abonado ?? 0)).toFixed(2)),
      metodo: this.metodos[id] || 'EFECTIVO'
    }).subscribe({
      next: () => {
        liberar();
        this.claves.delete(id);
        delete this.cobros[id];
        this.mensajeError.set('');
        this.mostrarMensaje('Pago registrado');
        this.cargarPedidos();
      },
      error: e => {
        liberar();
        if(e.status === 409) {
          this.claves.delete(id);
          this.cargarPedidos();
        }
        this.mensajeError.set(e.error?.mensaje || 'No se pudo confirmar el cobro. Verifica el saldo.');
      }
    });
  }

  limpiarFormularioPedido(): void {
    this.entrega = '';
    this.importe = undefined;
    this.metodo = 'EFECTIVO';
    this.clienteSeleccionadoId = null;
    this.estadoPago = 'PENDIENTE';
    this.observaciones = '';
    this.detallesCarrito.set([]);
  }

  private mostrarMensaje(texto: string): void {
    this.mensajeExito.set(texto);
    setTimeout(() => this.mensajeExito.set(''), 4000);
  }
}
