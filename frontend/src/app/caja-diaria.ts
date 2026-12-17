import { Pagina, Paginador } from './paginador';
import { Component, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { AuthService } from './services/auth.service';

interface Turno {
  id: number;
  dia: string;
  abiertoPor: string;
  apertura: string;
  cerradoPor: string;
  cierre: string;
  motivo: string;
  observacion: string;
  inicial: number;
  total: number;
  contado: number;
  esperado: number;
  diferencia: number;
}
interface Actual {
  dia: string;
  anterior: boolean;
  turno: Turno | null;
  estado: string;
  montos: Record<string, number>;
  movimientos: [string, number, string, number, string][];
}
interface Historial {
  turnos: Turno[];
  anteriores: { dia: string; responsable: string; total: number }[];
}

@Component({
  selector: 'app-caja-diaria',
  imports: [Paginador, FormsModule, CurrencyPipe, DatePipe],
  templateUrl: './caja-diaria.html',
})
export class CajaDiaria {
  readonly cobros = new Pagina(() => this.datos()?.movimientos ?? []);
  readonly cierres = new Pagina(() => this.historial()?.turnos ?? []);
  readonly antiguos = new Pagina(() => this.historial()?.anteriores ?? []);

  auth = inject(AuthService);
  private http = inject(HttpClient);
  private url = 'http://localhost:8080/api/caja/';
  datos = signal<Actual | null>(null);
  historial = signal<Historial | null>(null);
  error = signal('');
  fallo = signal('');
  enviando = signal(false);
  accion = '';
  titulo = '';
  nota = '';
  importe: number | null = null;
  metodos = ['EFECTIVO', 'YAPE', 'PLIN', 'TARJETA'];
  get esperado() {
    return +((this.datos()?.turno?.inicial || 0) + (this.datos()?.montos['EFECTIVO'] || 0)).toFixed(
      2,
    );
  }
  get total() {
    return Object.values(this.datos()?.montos || {}).reduce((a, b) => a + b, 0);
  }
  get diferencia() {
    return +((this.importe || 0) - this.esperado).toFixed(2);
  }
  get requiereNota() {
    return this.accion === 'reapertura' || (this.accion === 'cierre' && this.diferencia !== 0);
  }
  ngOnInit() {
    this.cargar();
  }
  cargar() {
    this.error.set('');
    this.cobros.ir(1);
    this.datos.set(null);
    this.http.get<Actual>(this.url + 'actual').subscribe({
      next: (r) => this.datos.set(r),
      error: () => this.error.set('No se pudo consultar la caja.'),
    });
    if (this.auth.esAdmin())
      this.http.get<Historial>(this.url + 'historial').subscribe({
        next: (r) => this.historial.set(r),
        error: () => this.error.set('No se pudo actualizar el historial.'),
      });
  }
  mostrar(dialogo: HTMLDialogElement, accion: string, titulo: string) {
    this.accion = accion;
    this.titulo = titulo;
    this.importe = accion === 'reapertura' ? (this.datos()?.turno?.inicial ?? 0) : null;
    this.nota = '';
    this.fallo.set('');
    dialogo.showModal();
  }
  guardar(dialogo: HTMLDialogElement) {
    if (this.enviando()) return;
    this.enviando.set(true);
    this.http
      .post(this.url + this.accion, {
        importe: this.importe,
        nota: this.nota,
        turno: this.datos()?.turno?.id,
        esperado: this.esperado,
      })
      .subscribe({
        next: () => {
          this.enviando.set(false);
          dialogo.close();
          this.cargar();
        },
        error: (e) => {
          this.enviando.set(false);
          this.fallo.set(e.error?.mensaje || 'No se pudo confirmar. Actualiza la caja.');
        },
      });
  }
}
