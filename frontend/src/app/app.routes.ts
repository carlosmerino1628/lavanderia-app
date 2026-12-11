import { Routes } from '@angular/router';
import { Inicio } from './components/inicio/inicio';
import { Clientes } from './components/clientes/clientes';
import { Servicios } from './components/servicios/servicios';
import { Pedidos } from './components/pedidos/pedidos';
import { Login } from './components/login/login';
import { authGuard } from './guards/auth.guard';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: '', component: Inicio, canActivate: [authGuard] },
  { path: 'clientes', component: Clientes, canActivate: [authGuard] },
  { path: 'servicios', component: Servicios, canActivate: [authGuard] },
  { path: 'pedidos', component: Pedidos, canActivate: [authGuard] },
  { path: '**', redirectTo: '' }
];