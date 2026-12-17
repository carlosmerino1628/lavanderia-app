import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { CajaDiaria } from './caja-diaria';
import { AuthService } from './services/auth.service';

describe('Caja diaria', () => {
  for (const admin of [false, true]) {
    it('limita la reapertura y el historial con esAdmin=' + admin, () => {
      TestBed.configureTestingModule({
        imports: [CajaDiaria],
        providers: [provideHttpClient(), provideHttpClientTesting(),
          {provide: AuthService, useValue:{esAdmin:()=>admin, usuario:()=>({username:'prueba'})}}]
      });
      const fixture=TestBed.createComponent(CajaDiaria);
      const http=TestBed.inject(HttpTestingController);
      fixture.detectChanges();
      http.expectOne('http://localhost:8080/api/caja/actual').flush({
        dia:'2026-12-16', estado:'CERRADA', anterior:false,
        turno:{inicial:100}, movimientos:[], montos:{EFECTIVO:80,YAPE:50,PLIN:30,TARJETA:40}
      });
      if(admin)http.expectOne('http://localhost:8080/api/caja/historial').flush({turnos:[],anteriores:[]});
      http.verify();
      fixture.detectChanges();
      expect(fixture.nativeElement.textContent.includes('Reabrir caja')).toBe(admin);
      const caja=fixture.componentInstance;
      expect(caja.esperado).toBe(180);
      expect(caja.total).toBe(200);
      caja.accion='cierre';
      caja.importe=175;
      expect(caja.diferencia).toBe(-5);
      expect(caja.requiereNota).toBe(true);
    });
  }
});
