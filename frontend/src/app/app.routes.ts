import { Panel } from './panel';
import { inject } from '@angular/core';
import { AuthService } from './services/auth.service';
import { Usuarios } from './usuarios';
import { Router, Routes } from '@angular/router';
import { Inicio } from './components/inicio/inicio';
import { Clientes } from './components/clientes/clientes';
import { Servicios } from './components/servicios/servicios';
import { Pedidos } from './components/pedidos/pedidos';
import { Login } from './components/login/login';
import { authGuard } from './guards/auth.guard';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: '', pathMatch: 'full', canMatch: [() => inject(AuthService).esAdmin()], component: Panel },
  { path: '', component: Inicio, canActivate: [authGuard] },
  { path: 'caja', component: Panel, canActivate: [authGuard, () => inject(AuthService).esAdmin() || inject(Router).createUrlTree(['/'],{queryParams:{acceso:'denegado'}})] },
  { path: 'clientes', component: Clientes, canActivate: [authGuard] },
  { path: 'servicios', component: Servicios, canActivate: [authGuard] },
  { path: 'pedidos', component: Pedidos, canActivate: [authGuard] },
  { path: 'usuarios', component: Usuarios, canActivate: [authGuard, () => inject(AuthService).esAdmin() || inject(Router).createUrlTree(['/'],{queryParams:{acceso:'denegado'}})] },
  { path: '**', redirectTo: '' }
];
