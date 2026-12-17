import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { App } from './app';

describe('Menú por perfil', () => {
  afterEach(() => sessionStorage.removeItem('sesion_lavanderia'));
  for (const rol of ['ADMIN', 'TRABAJADOR', 'ANONIMO']) {
    it('muestra los enlaces correspondientes a ' + rol, () => {
      if (rol !== 'ANONIMO') sessionStorage.setItem('sesion_lavanderia', JSON.stringify({rol,username:'prueba'}));
      TestBed.configureTestingModule({ imports: [App], providers: [provideRouter([]),provideHttpClient()] });
      const fixture = TestBed.createComponent(App);
      fixture.detectChanges();
      const html = fixture.nativeElement as HTMLElement;
      expect(!!html.querySelector('nav')).toBe(rol !== 'ANONIMO');
      for (const ruta of ['usuarios','caja']) {
        expect(!!html.querySelector('a[href="/'+ruta+'"]')).toBe(ruta==='caja' ? rol!=='ANONIMO' : rol==='ADMIN');
      }
    });
  }
});
