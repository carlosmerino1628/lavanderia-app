import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Pagina, Paginador } from './paginador';

describe('Paginación de listados', () => {
  const registros = Array.from({ length: 103 }, (_, i) => i + 1);

  it('recorre todas las filas sin duplicar y limita el tamaño a 50', () => {
    const pagina = new Pagina(() => registros);
    expect(pagina.filas().length).toBe(10);
    for (const n of [5,10,20,50]) {
      pagina.cambiarCantidad(n);
      const vistos: number[] = [];
      for (let i=1; i<=pagina.paginas(); i++) {
        pagina.ir(i);
        expect(pagina.filas().length).toBeLessThanOrEqual(n);
        vistos.push(...pagina.filas());
      }
      expect(vistos).toEqual(registros);
    }
    pagina.cambiarCantidad(100);
    expect(pagina.cantidad()).toBe(50);
  });

  it('ajusta la última página al quitar filas o vaciar el listado', () => {
    const datos = signal(registros);
    const pagina = new Pagina(datos);
    pagina.ir(11);
    expect(pagina.filas()).toEqual([101,102,103]);
    datos.set(registros.slice(0,100));
    expect(pagina.actual()).toBe(10);
    expect(pagina.inicio()).toBe(90);
    datos.set([]);
    expect(pagina.actual()).toBe(1);
    expect(pagina.filas()).toEqual([]);
  });

  it('navega con botones y vuelve al inicio al cambiar tamaño', () => {
    const pagina = new Pagina(() => registros);
    const fixture = TestBed.createComponent(Paginador);
    fixture.componentRef.setInput('pagina', pagina);
    fixture.componentRef.setInput('nombre', 'clientes');
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const botones = el.querySelectorAll('button');
    expect(botones[0].disabled).toBe(true);
    botones[1].click();
    fixture.detectChanges();
    expect(el.textContent).toContain('11–20 de 103');
    const select = el.querySelector('select')!;
    select.value = '50';
    select.dispatchEvent(new Event('change'));
    fixture.detectChanges();
    expect(el.textContent).toContain('1–50 de 103');
  });
});
