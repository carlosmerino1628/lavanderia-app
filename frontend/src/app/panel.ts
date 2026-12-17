import { Pagina, Paginador } from './paginador';
import { Component, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Pedido } from './models/pedido.model';

interface Caja {
  semana: Record<string, number>;
  clientes: number;
  movimientos: [string, number, string, number, string][];
  servicios: [string, number][];
}

@Component({
  selector: 'app-panel',
  imports: [Paginador, CurrencyPipe, DatePipe, RouterLink],
  template: ` <main class="container py-4">
    <div class="d-flex justify-content-between align-items-center mb-4">
      <h2 class="text-lavanderia fw-bold">Panel de administración</h2>
      <button class="btn btn-outline-primary" (click)="cargar()">Actualizar</button>
    </div>
    @if (error()) {
      <p class="alert alert-danger">{{ error() }}</p>
    }
    @if (datos(); as d) {
      <div class="row g-3 mb-4">
        @for (item of tarjetas; track item[0]) {
          <div class="col-6 col-lg-3">
            <div class="card border-0 shadow-sm p-3">
              <small class="text-muted">{{ item[0] }}</small><strong class="fs-4 text-lavanderia">{{
                item[1]
              }}</strong>
            </div>
          </div>
        }
      </div>
      <div class="row g-4 mb-4">
        <div class="col-lg-7">
          <section class="card p-4 shadow-sm border-0">
            <h5>Cobros de los últimos 7 días</h5>
            @for (dia of dias; track dia[0]) {
              <div class="d-flex gap-3 align-items-center my-1">
                <small>{{ dia[0] | date: 'dd/MM' }}</small>
                <div class="progress flex-grow-1">
                  <div
                    class="progress-bar bg-success"
                    [style.width.%]="(100 * dia[1]) / maximo"
                  ></div>
                </div>
                {{ dia[1] | currency: 'PEN' : 'S/ ' }}
              </div>
            }
          </section>
        </div>
        <div class="col-lg-5">
          <section class="card p-4 shadow-sm border-0">
            <h5>Servicios más solicitados</h5>
            @for (s of d.servicios; track $index) {
              <div>{{ s[0] }} · {{ s[1] }} solicitudes</div>
            } @empty {
              <p>Sin pedidos todavía.</p>
            }
            <hr />
            <p>{{ d.clientes }} clientes · {{ pendientes }} pedidos por entregar</p>
            <p>{{ retrasados }} con fecha estimada vencida</p>
            <a routerLink="/pedidos">Ver pedidos</a>
            <hr />
            <h6>Pedidos de hoy por trabajador</h6>
            @for (a of personal.filas(); track a[0]) {
              <div>{{ a[0] }} · {{ a[1] }}</div>
            } @empty {
              <small>Sin pedidos hoy.</small>
            }
        <app-paginador [pagina]="personal" nombre="actividad por trabajador"></app-paginador>
          </section>
        </div>
      </div>
      <section class="card shadow-sm border-0 p-4 mb-4">
        <div class="d-flex justify-content-between align-items-center">
          <h5>Movimientos de hoy</h5>
          <a routerLink="/caja">Ir a caja</a>
        </div>
        <div class="table-responsive">
          <table class="table">
            <thead>
              <tr>
                <th>Hora</th>
                <th>Pedido</th>
                <th>Método</th>
                <th>Responsable</th>
                <th>Importe</th>
              </tr>
            </thead>
            <tbody>
              @for (m of cobros.filas(); track $index) {
                <tr>
                  <td>{{ m[0] | date: 'HH:mm' }}</td>
                  <td>#{{ m[1] }}</td>
                  <td>{{ m[2] }}</td>
                  <td>{{ m[4] }}</td>
                  <td>{{ m[3] | currency: 'PEN' : 'S/ ' }}</td>
                </tr>
              } @empty {
                <tr>
                  <td colspan="5">Sin cobros hoy.</td>
                </tr>
              }
            </tbody>
          </table>
        </div>

        <app-paginador [pagina]="cobros" nombre="cobros"></app-paginador>
      </section>
    }
  </main>`,
})
export class Panel {
  readonly cobros = new Pagina(() => this.datos()?.movimientos ?? []);
  readonly personal = new Pagina(() => this.actividad());

  private http = inject(HttpClient);
  private url = 'http://localhost:8080/api/';
  datos = signal<Caja | null>(null);
  error = signal('');
  dias: [string, number][] = [];
  tarjetas: (string | number)[][] = [];
  maximo = 1;
  actividad = signal<[string, number][]>([]);
  pendientes = 0;
  retrasados = 0;
  ngOnInit() {
    this.cargar();
  }
  cargar() {
    this.cobros.ir(1);
    this.error.set('');
    forkJoin({
      d: this.http.get<Caja>(this.url + 'caja'),
      p: this.http.get<Pedido[]>(this.url + 'pedidos'),
    }).subscribe({
      next: ({ d, p }) => {
        p = p.filter((x) => x.estado !== 'CANCELADO');
        this.dias = Object.entries(d.semana).sort(([a], [b]) => a.localeCompare(b));
        this.maximo = Math.max(1, ...Object.values(d.semana));
        const [hoy, total] = this.dias[this.dias.length - 1];
        const conteo = new Map<string, number>();
        for (const pedido of p.filter((x) => x.fechaRecepcion?.startsWith(hoy))) {
          const nombre = pedido.trabajador || 'Sin asignar';
          conteo.set(nombre, (conteo.get(nombre) || 0) + 1);
        }
        this.actividad.set(Array.from(conteo));
        const abiertos = p.filter((x) => x.estado !== 'ENTREGADO');
        this.pendientes = abiertos.length;
        this.retrasados = abiertos.filter(
          (x) => x.fechaEntregaEstimada && Date.parse(x.fechaEntregaEstimada) < Date.now(),
        ).length;
        const saldo = p.reduce((a, x) => a + (x.totalPagar || 0) - (x.abonado || 0), 0);
        this.tarjetas = [
          ['Cobrado hoy', 'S/ ' + total.toFixed(2)],
          ['Saldo total pendiente', 'S/ ' + saldo.toFixed(2)],
          ['Pedidos de hoy', p.filter((x) => x.fechaRecepcion?.startsWith(hoy)).length],
          ['Listos para entregar', p.filter((x) => x.estado === 'LISTO').length],
        ];
        this.datos.set(d);
      },
      error: () => this.error.set('No se pudo cargar la caja. Verifica tu sesión.'),
    });
  }
}
