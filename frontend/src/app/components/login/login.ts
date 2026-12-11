import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule],
  templateUrl: './login.html',
  styleUrl: './login.css'
})
export class Login {
  private fb = inject(FormBuilder);
  private authService = inject(AuthService);
  private router = inject(Router);

  cargando = signal(false);
  error = signal('');
  verPassword = signal(false);

  form = this.fb.nonNullable.group({
    username: ['', Validators.required],
    password: ['', Validators.required]
  });

  constructor() {
    if (this.authService.estaLogueado()) {
      this.router.navigate(['/']);
    }
  }

  alternarPassword() {
    this.verPassword.update((v) => !v);
  }

  ingresar() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.cargando.set(true);
    this.error.set('');

    this.authService.login(this.form.getRawValue()).subscribe({
      next: () => {
        this.cargando.set(false);
        this.router.navigate(['/']);
      },
      error: (err) => {
        this.cargando.set(false);
        if (err.status === 401) {
          this.error.set(err.error?.mensaje ?? 'Usuario o contraseña incorrectos');
        } else if (err.status === 0) {
          this.error.set('No se pudo conectar con el servidor');
        } else {
          this.error.set('Ocurrió un error, intenta de nuevo');
        }
      }
    });
  }
}