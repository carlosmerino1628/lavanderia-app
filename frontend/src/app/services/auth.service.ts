import { Injectable, inject, signal, computed } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { LoginRequest, LoginResponse } from '../models/auth.model';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private apiUrl = 'http://localhost:8080/api/auth';
  private claveSesion = 'sesion_lavanderia';

  private usuarioActual = signal<LoginResponse | null>(this.leerSesion());
  usuario = this.usuarioActual.asReadonly();
  estaLogueado = computed(() => this.usuarioActual() !== null);

  login(datos: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${this.apiUrl}/login`, datos).pipe(
      tap((respuesta) => {
        sessionStorage.setItem(this.claveSesion, JSON.stringify(respuesta));
        this.usuarioActual.set(respuesta);
      })
    );
  }

  esAdmin = computed(() => this.usuario()?.rol === 'ADMIN');

  logout() {
    this.http.post(this.apiUrl + '/logout', {}).subscribe();
    this.limpiar();
  }

  limpiar(){
    sessionStorage.removeItem(this.claveSesion);
    this.usuarioActual.set(null);
  }

  private leerSesion(): LoginResponse | null {
    try {
      const guardado = sessionStorage.getItem(this.claveSesion);
      return guardado ? JSON.parse(guardado) : null;
    } catch {
      return null;
    }
  }
}
