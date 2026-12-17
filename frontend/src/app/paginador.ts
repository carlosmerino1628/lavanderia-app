import { Component, computed, input, signal } from '@angular/core';

export class Pagina<T> {
  readonly opciones = [5, 10, 20, 50];
  readonly cantidad = signal(10);
  private readonly solicitada = signal(1);
  readonly total = computed(() => this.fuente().length);
  readonly paginas = computed(() => Math.max(1, Math.ceil(this.total() / this.cantidad())));
  readonly actual = computed(() => Math.min(this.solicitada(), this.paginas()));
  readonly inicio = computed(() => (this.actual() - 1) * this.cantidad());
  readonly fin = computed(() => Math.min(this.total(), this.inicio() + this.cantidad()));
  readonly filas = computed(() => this.fuente().slice(this.inicio(), this.fin()));

  constructor(private fuente: () => readonly T[]) {}

  ir(numero: number) {
    this.solicitada.set(Math.max(1, Math.min(numero, this.paginas())));
  }

  cambiarCantidad(numero: number) {
    if (!this.opciones.includes(numero)) return;
    this.cantidad.set(numero);
    this.ir(1);
  }
}

@Component({
  selector: 'app-paginador',
  template: `
    @let p = pagina();
    @if (p.total() > 5) {
      <nav class="d-flex flex-wrap align-items-center gap-2 small py-2 px-2 d-print-none" [attr.aria-label]="nombre()">
        <span class="me-auto text-muted" aria-live="polite">{{p.inicio()+1}}–{{p.fin()}} de {{p.total()}}</span>
        <select class="form-select form-select-sm w-auto" [attr.aria-label]="'Filas por página de ' + nombre()"
          (change)="p.cambiarCantidad(+$any($event.target).value)">
          @for (n of p.opciones; track n) {
            <option [value]="n" [selected]="n===p.cantidad()">{{n}} por página</option>
          }
        </select>
        <button type="button" class="btn btn-sm btn-outline-secondary" [disabled]="p.actual()===1" (click)="p.ir(p.actual()-1)">Anterior</button>
        <span>{{p.actual()}} / {{p.paginas()}}</span>
        <button type="button" class="btn btn-sm btn-outline-secondary" [disabled]="p.actual()===p.paginas()" (click)="p.ir(p.actual()+1)">Siguiente</button>
      </nav>
    }
  `
})
export class Paginador {
  pagina = input.required<Pagina<unknown>>();
  nombre = input.required<string>();
}
