import { Routes } from '@angular/router';
import { Inicio } from './components/inicio/inicio';
import { Clientes } from './components/clientes/clientes';
import { Servicios } from './components/servicios/servicios';
import { Pedidos } from './components/pedidos/pedidos';

export const routes: Routes = [
  { path: '', component: Inicio },
  { path: 'clientes', component: Clientes },
  { path: 'servicios', component: Servicios },
  { path: 'pedidos', component: Pedidos },
  { path: '**', redirectTo: '' }
];
