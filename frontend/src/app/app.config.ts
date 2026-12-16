import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { AuthService } from './services/auth.service';
import { ApplicationConfig } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    provideRouter(routes),
    provideHttpClient(withInterceptors([(req,next) => {
      if(!req.url.startsWith('http://localhost:8080/api/')) return next(req);
      const auth=inject(AuthService);
      const router=inject(Router);
      return next(req.clone({withCredentials:true})).pipe(tap({
        error: e=>{
          if(e.status===401 && !req.url.endsWith('/login')){
            auth.limpiar();
            router.navigate(['/login']);
          }
        }
      }));
    }]))
  ]
};
