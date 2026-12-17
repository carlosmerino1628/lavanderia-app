import { Pagina, Paginador } from './paginador';
import {Component, inject, signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {HttpClient} from '@angular/common/http';

interface Cuenta {username:string; rol:string; activo:boolean; nombre:string; telefono:string; ultimaConexion?:string}
@Component({
  selector: 'app-usuarios',
  imports: [Paginador, FormsModule],
  template: `
    <section class="container py-5">
      <h2>Usuarios</h2>
      <form class="row g-3 my-3" (ngSubmit)="crear()" #form="ngForm">
        <label class="col-md-3">Usuario
          <input class="form-control" name="usuario" [readonly]="editando" [(ngModel)]="username" minlength="3" maxlength="50" required>
        </label>
        <label class="col-md-4">Contraseña (mínimo 10 caracteres)
          <input class="form-control" name="clave" type="password" autocomplete="new-password" [(ngModel)]="password" minlength="10" [required]="!editando">
        </label>
        <label class="col-md-3">Rol
          <select class="form-select" name="rol" [(ngModel)]="rol"><option>TRABAJADOR</option><option>ADMIN</option></select>
        </label>
        <div class="col-md-2 align-self-end"><button class="btn btn-primary" [disabled]="form.invalid">{{editando ? 'Guardar' : 'Crear cuenta'}}</button></div>
      @if(editando){
          <label class="col-md-4">Nombre y apellidos<input class="form-control" maxlength="100" name="nombre" [(ngModel)]="nombre"></label>
          <label class="col-md-3">Teléfono<input class="form-control" maxlength="20" name="telefono" [(ngModel)]="telefono"></label>
          <label class="col-md-2"><input type="checkbox" name="activo" [(ngModel)]="activo"> Activo</label>
          <button type="button" class="col-md-2 btn btn-outline-secondary" (click)="limpiar()">Cancelar</button>
          <small>Deja la contraseña vacía para conservarla o escribe una nueva para restablecerla.</small>
        }
      </form>
      <p role="status">{{mensaje()}}</p>
      <table class="table"><thead><tr><th>Usuario</th><th>Rol</th><th>Nombre</th><th>Estado</th><th>Última conexión</th><th></th></tr></thead>
      <tbody>@for (u of registros.filas(); track u.username) {<tr><td>{{u.username}}</td><td>{{u.rol}}</td><td>{{u.nombre}}</td><td>{{u.activo ? 'Activo' : 'Inactivo'}}</td><td>{{u.ultimaConexion?.slice(0,16)?.replace('T',' ') || 'Sin acceso'}}</td><td><button class="btn btn-outline-primary" (click)="editar(u)">Editar</button></td></tr>}</tbody></table>
    <app-paginador [pagina]="registros" nombre="usuarios"></app-paginador>
    </section>`
})
export class Usuarios {
  readonly registros = new Pagina(() => this.lista());

  private http = inject(HttpClient);
  private url = 'http://localhost:8080/api/usuarios';
  lista = signal<Cuenta[]>([]);
  mensaje = signal('');
  username = '';
  password = '';
  rol = 'TRABAJADOR';
  editando=false;
  nombre='';
  telefono='';
  activo=true;
  editar(u:Cuenta){
    this.editando=true;
    this.username=u.username;
    this.rol=u.rol;
    this.nombre=u.nombre || '';
    this.telefono=u.telefono || '';
    this.activo=u.activo;
    this.password='';
    this.mensaje.set('');
  }
  limpiar(){
    this.editando=false;
    this.username=this.password=this.nombre=this.telefono='';
    this.rol='TRABAJADOR';
    this.activo=true;
  }
  ngOnInit() { this.cargar(); }
  cargar() {
    this.http.get<Cuenta[]>(this.url).subscribe(data => this.lista.set(data));
  }
  crear() {
    const {username, password, rol} = this;
    const op=this.editando ? this.http.put(this.url+'/'+username,{nombre:this.nombre,telefono:this.telefono,activo:this.activo,rol,password}) : this.http.post(this.url,{username,password,rol});
    op.subscribe({
      next: () => {
        this.username = this.password = '';
        this.rol = 'TRABAJADOR';
        this.mensaje.set(this.editando?'Cuenta actualizada.':'Cuenta creada.');
        this.limpiar();
        this.cargar();
      },
      error: err => this.mensaje.set(err.status === 409 ? 'Ese usuario ya existe.' : 'Revisa el usuario y la contraseña.')
    });
  }
}
