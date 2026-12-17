import { Pagina, Paginador } from '../../paginador';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CurrencyPipe } from '@angular/common';
import { ServicioService } from '../../services/servicio.service';
import { Servicio } from '../../models/servicio.model';

@Component({
  selector: 'app-inicio',
  imports: [Paginador, RouterLink, CurrencyPipe],
  templateUrl: './inicio.html',
  styleUrl: './inicio.css',
})
export class Inicio implements OnInit {
  readonly registros = new Pagina(() => this.servicios());

  private servicioService = inject(ServicioService);
  servicios = signal<Servicio[]>([]);

  ngOnInit(): void {
    this.servicioService.listarActivos().subscribe({
      next: (data) => this.servicios.set(data),
      error: (err) => console.error('Error al cargar tarifas:', err),
    });
  }
}
