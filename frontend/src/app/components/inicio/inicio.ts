import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CurrencyPipe } from '@angular/common';
import { ServicioService } from '../../services/servicio.service';
import { Servicio } from '../../models/servicio.model';

@Component({
  selector: 'app-inicio',
  imports: [RouterLink, CurrencyPipe],
  templateUrl: './inicio.html',
  styleUrl: './inicio.css'
})
export class Inicio implements OnInit {
  private servicioService = inject(ServicioService);
  servicios: Servicio[] = [];

  ngOnInit(): void {
    this.servicioService.listarActivos().subscribe({
      next: (data) => this.servicios = data,
      error: (err) => console.error('Error al cargar tarifas:', err)
    });
  }
}
