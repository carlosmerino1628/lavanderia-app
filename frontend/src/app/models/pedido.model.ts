import { Cliente } from './cliente.model';
import { Servicio } from './servicio.model';

export interface DetallePedido {
  id?: number;
  servicio: Servicio;
  cantidad: number;
  precioUnitario?: number;
  subtotal?: number;
  descripcionPrenda?: string;
}

export interface Pedido {
  id?: number;
  cliente: Cliente;
  estado?: string;      // 'RECIBIDO' | 'EN_PROCESO' | 'LISTO' | 'ENTREGADO'
  estadoPago: string;   // 'PENDIENTE' | 'PAGADO' | 'ADELANTO'
  totalPagar?: number;
  fechaRecepcion?: string;
  fechaEntregaEstimada?: string;
  observaciones?: string;
  detalles: DetallePedido[];
}
