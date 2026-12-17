import { Pagina, Paginador } from '../../paginador';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CurrencyPipe } from '@angular/common';
import { ServicioService } from '../../services/servicio.service';
import { Servicio } from '../../models/servicio.model';

@Component({
  selector: 'app-servicios',
  imports: [Paginador, FormsModule, CurrencyPipe],
  templateUrl: './servicios.html',
  styleUrl: './servicios.css'
})
export class Servicios implements OnInit {
  readonly registros = new Pagina(() => this.listaServicios());

  auth = inject(AuthService);
  private servicioService = inject(ServicioService);

  listaServicios = signal<Servicio[]>([]);

  servicioForm: Servicio = {
    nombre: '',
    unidadMedida: 'KILO',
    precioUnitario: 0,
    activo: true
  };

  editando: boolean = false;
  mensajeExito = signal<string>('');
  mensajeError = signal<string>('');

  ngOnInit(): void {
    this.cargarServicios();
  }

  cargarServicios(): void {
    this.servicioService.listarActivos().subscribe({
      next: (data) => this.listaServicios.set(data),
      error: (err) => console.error('Error al cargar servicios:', err)
    });
  }

  guardarServicio(): void {
    if (!this.servicioForm.nombre || this.servicioForm.precioUnitario <= 0) {
      return;
    }

    if (this.editando && this.servicioForm.id) {
      this.servicioService.actualizar(this.servicioForm.id, this.servicioForm).subscribe({
        next: () => {
          this.mensajeError.set('');
          this.mostrarMensaje('Tarifa actualizada correctamente.');
          this.limpiarFormulario();
          this.cargarServicios();
        },
        error: (err) => {
          this.mensajeError.set(err.error?.mensaje || 'Error al actualizar: el nombre del servicio ya existe.');
        }
      });
    } else {
      this.servicioService.registrar(this.servicioForm).subscribe({
        next: () => {
          this.mensajeError.set('');
          this.mostrarMensaje('Servicio registrado en el catálogo.');
          this.limpiarFormulario();
          this.cargarServicios();
        },
        error: (err) => {
          this.mensajeError.set(err.error?.mensaje || 'No se pudo registrar: el servicio ya existe.');
        }
      });
    }
  }

  seleccionarParaEditar(servicio: Servicio): void {
    this.mensajeError.set('');
    this.servicioForm = { ...servicio };
    this.editando = true;
  }

  desactivarServicio(id?: number): void {
    if (!id) return;
    if (confirm('¿Deseas quitar este servicio del catálogo activo?')) {
      this.servicioService.desactivar(id).subscribe({
        next: () => {
          this.mostrarMensaje('Servicio desactivado.');
          this.cargarServicios();
        }
      });
    }
  }

  limpiarFormulario(): void {
    this.servicioForm = {
      nombre: '',
      unidadMedida: 'KILO',
      precioUnitario: 0,
      activo: true
    };
    this.editando = false;
    this.mensajeError.set('');
  }

  private mostrarMensaje(texto: string): void {
    this.mensajeExito.set(texto);
    setTimeout(() => this.mensajeExito.set(''), 3000);
  }
}

import { AuthService } from '../../services/auth.service';
