import { Component, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Pedido } from './models/pedido.model';

interface Cierre {dia:string; responsable:string; total:number}
interface Caja {
  semana: Record<string,number>;
  clientes:number;
  cierre:Cierre|null;
  cierres:Cierre[];
  movimientos:[string,number,string,number,string][];
  servicios:[string,number][];
}

@Component({
  selector:'app-panel',
  imports:[CurrencyPipe,DatePipe,RouterLink],
  template:`
  <main class="container py-4">
    <div class="d-flex justify-content-between align-items-center mb-4">
      <h2 class="text-lavanderia fw-bold">{{caja ? 'Caja diaria' : 'Panel de administración'}}</h2>
      <button class="btn btn-outline-primary" (click)="cargar()">Actualizar</button>
    </div>
    @if(error()){<p class="alert alert-danger">{{error()}}</p>}
    @if(datos(); as d){
      <div class="row g-3 mb-4">
        @for(item of tarjetas; track item[0]){
          <div class="col-6 col-lg-3"><div class="card border-0 shadow-sm p-3">
            <small class="text-muted">{{item[0]}}</small><strong class="fs-4 text-lavanderia">{{item[1]}}</strong>
          </div></div>
        }
      </div>
      @if(!caja){
        <div class="row g-4 mb-4">
          <div class="col-lg-7"><section class="card p-4 shadow-sm border-0">
            <h5>Cobros de los últimos 7 días</h5>
            @for (dia of dias; track dia[0]){
              <div class="d-flex gap-3 align-items-center my-1">
                <small>{{dia[0] | date:'dd/MM'}}</small>
                <div class="progress flex-grow-1"><div class="progress-bar bg-success" [style.width.%]="100*dia[1]/maximo"></div></div>
                {{dia[1] | currency:'PEN':'S/ '}}
              </div>
            }
          </section></div>
          <div class="col-lg-5"><section class="card p-4 shadow-sm border-0">
            <h5>Servicios más solicitados</h5>
            @for(s of d.servicios;track $index){<div>{{s[0]}} · {{s[1]}} solicitudes</div>}@empty{<p>Sin pedidos todavía.</p>}
            <hr><p>{{d.clientes}} clientes · {{pendientes}} pedidos por entregar</p>
            <p>{{retrasados}} con fecha estimada vencida</p>
            <a routerLink="/pedidos">Ver pedidos</a>
            <hr><h6>Pedidos de hoy por trabajador</h6>
            @for(a of actividad;track a[0]){<div>{{a[0]}} · {{a[1]}}</div>}@empty{<small>Sin pedidos hoy.</small>}
          </section></div>
        </div>
      }
      <section class="card shadow-sm border-0 p-4 mb-4">
        <div class="d-flex justify-content-between align-items-center">
          <h5>Movimientos de hoy</h5>
          @if(!caja){<a routerLink="/caja">Ir a caja</a>}
          @else if(d.cierre){<strong>Caja cerrada</strong>}
          @else{<button class="btn btn-lavanderia" (click)="cerrar()">Cerrar caja</button>}
        </div>
        <div class="table-responsive"><table class="table">
          <thead><tr><th>Hora</th><th>Pedido</th><th>Método</th><th>Responsable</th><th>Importe</th></tr></thead>
          <tbody>@for(m of d.movimientos;track $index){
            <tr><td>{{m[0]|date:'HH:mm'}}</td><td>#{{m[1]}}</td><td>{{m[2]}}</td><td>{{m[4]}}</td><td>{{m[3]|currency:'PEN':'S/ '}}</td></tr>
          }@empty{<tr><td colspan="5">Sin cobros hoy.</td></tr>}</tbody>
        </table></div>
        @if(caja){@for(m of metodos; track m[0]){<div>{{m[0]}} · {{m[1]|currency:'PEN':'S/ '}}</div>}}
      </section>
      @if(caja){<h5>Últimos cierres</h5>
        @for(c of d.cierres;track c.dia){<p>{{c.dia}} · {{c.responsable}} · {{c.total|currency:'PEN':'S/ '}}</p>}@empty{<p>Aún no hay cierres.</p>}
      }
    }
  </main>`
})
export class Panel {
  private http=inject(HttpClient);
  private url='http://localhost:8080/api/';
  caja=inject(ActivatedRoute).snapshot.routeConfig?.path==='caja';
  datos=signal<Caja|null>(null);
  error=signal('');
  dias:[string,number][]=[];
  metodos:[string,number][]=[];
  tarjetas:(string|number)[][]=[];
  maximo=1;
  actividad:[string,number][]=[];
  pendientes=0;
  retrasados=0;
  ngOnInit(){this.cargar();}
  cargar(){
    this.error.set('');
    forkJoin({d:this.http.get<Caja>(this.url+'caja'),p:this.http.get<Pedido[]>(this.url+'pedidos')}).subscribe({
      next:({d,p})=>{
        this.dias=Object.entries(d.semana).sort(([a],[b])=>a.localeCompare(b));
        this.maximo=Math.max(1,...Object.values(d.semana));
        const [hoy,total]=this.dias[this.dias.length-1];
        const conteo=new Map<string,number>();
        for(const pedido of p.filter(x=>x.fechaRecepcion?.startsWith(hoy))){
          const nombre=pedido.trabajador || 'Sin asignar';
          conteo.set(nombre,(conteo.get(nombre)||0)+1);
        }
        this.actividad=Array.from(conteo);
        const abiertos=p.filter(x=>x.estado!=='ENTREGADO');
        this.pendientes=abiertos.length;
        this.retrasados=abiertos.filter(x=>x.fechaEntregaEstimada && Date.parse(x.fechaEntregaEstimada)<Date.now()).length;
        const saldo=p.reduce((a,x)=>a+(x.totalPagar||0)-(x.abonado||0),0);
        this.tarjetas=[['Cobrado hoy','S/ '+total.toFixed(2)],['Saldo total pendiente','S/ '+saldo.toFixed(2)],['Pedidos de hoy',p.filter(x=>x.fechaRecepcion?.startsWith(hoy)).length],['Listos para entregar',p.filter(x=>x.estado==='LISTO').length]];
        this.metodos=['EFECTIVO','YAPE','PLIN','TARJETA'].map(m=>[m,d.movimientos.filter(x=>x[2]===m).reduce((a,x)=>a+x[3],0)]);
        this.datos.set(d);
      },error:()=>this.error.set('No se pudo cargar la caja. Verifica tu sesión.')
    });
  }
  cerrar(){
    if(confirm('¿Cerrar la caja de hoy? No podrás registrar más cobros hasta mañana.')){
      this.http.post(this.url+'caja/cierre',{}).subscribe({next:()=>this.cargar(),error:e=>this.error.set(e.error?.mensaje||'No se pudo cerrar la caja.')});
    }
  }
}
