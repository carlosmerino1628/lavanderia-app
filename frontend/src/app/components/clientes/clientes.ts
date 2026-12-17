import { Pagina, Paginador } from '../../paginador';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ClienteService } from '../../services/cliente.service';
import { Cliente } from '../../models/cliente.model';

@Component({
  selector: 'app-clientes',
  imports: [Paginador, FormsModule],
  templateUrl: './clientes.html',
  styleUrl: './clientes.css'
})
export class Clientes implements OnInit {
  readonly registros = new Pagina(() => this.listaClientes());

  auth = inject(AuthService);
  private clienteService = inject(ClienteService);

  listaClientes = signal<Cliente[]>([]);
  textoBusqueda: string = '';

  clienteForm: Cliente = {
    nombre: '',
    telefono: '',
    direccion: ''
  };

  editando: boolean = false;
  mensajeExito = signal<string>('');
  mensajeError = signal<string>('');

  ngOnInit(): void {
    this.cargarClientes();
  }

  cargarClientes(): void {
    this.clienteService.listar().subscribe({
      next: (data) => this.listaClientes.set(data),
      error: (err) => console.error('Error al listar clientes:', err)
    });
  }

  buscar(): void {
    this.registros.ir(1);
    if (this.textoBusqueda.trim() === '') {
      this.cargarClientes();
      return;
    }
    this.clienteService.buscarPorNombre(this.textoBusqueda).subscribe({
      next: (data) => this.listaClientes.set(data),
      error: (err) => console.error('Error al buscar:', err)
    });
  }

  guardarCliente(): void {
    if (!this.clienteForm.nombre || !this.clienteForm.telefono) {
      return;
    }

    if (this.editando && this.clienteForm.id) {
      this.clienteService.actualizar(this.clienteForm.id, this.clienteForm).subscribe({
        error: e => this.mensajeError.set(e.error?.mensaje || "No se pudo actualizar el cliente."),
        next: () => {
          this.mostrarMensaje('Cliente actualizado correctamente.');
          this.limpiarFormulario();
          this.cargarClientes();
        }
      });
    } else {
      this.clienteService.registrar(this.clienteForm).subscribe({
        next: () => {
          this.mensajeError.set('');
          this.mostrarMensaje('Cliente registrado con éxito.');
          this.limpiarFormulario();
          this.cargarClientes();
        },
        error: (err) => {
          // Captura el mensaje exacto enviado por tu GlobalExceptionHandler
          this.mensajeError.set(err.error?.mensaje || 'No se pudo registrar: teléfono duplicado.');
        }
      });
    }
  }

  seleccionarParaEditar(cliente: Cliente): void {
    this.clienteForm = { ...cliente };
    this.editando = true;
  }

  eliminarCliente(id?: number): void {
    if (!id) return;
    if (confirm('¿Seguro que deseas eliminar este cliente?')) {
      this.clienteService.eliminar(id).subscribe({
        error: e => this.mensajeError.set(e.error?.mensaje || 'No se pudo eliminar el cliente.'),
        next: () => {
          this.mostrarMensaje('Cliente eliminado.');
          this.cargarClientes();
        }
      });
    }
  }

  limpiarFormulario(): void {
    this.clienteForm = { nombre: '', telefono: '', direccion: '' };
    this.editando = false;
  }

  private mostrarMensaje(texto: string): void {
    this.mensajeExito.set(texto);
    setTimeout(() => this.mensajeExito.set(''), 3000);
  }
}

import { AuthService } from '../../services/auth.service';
