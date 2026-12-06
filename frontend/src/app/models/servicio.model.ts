export interface Servicio {
  id?: number;
  nombre: string;
  unidadMedida: string; // 'KILO' | 'UNIDAD'
  precioUnitario: number;
  activo?: boolean;
}
