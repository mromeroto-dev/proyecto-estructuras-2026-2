package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.Matriz;
import estructuras.modelo.Asiento;
import estructuras.modelo.Pasajero;

/**
 * Módulo 1: asientos y sobreventa. Estructura principal: arreglo dinámico.
 *
 * - El avión es una Matriz de asientos (filas x columnas).
 * - Los tiquetes vendidos van en un Arreglo que puede crecer por encima de
 *   la capacidad del avión: eso es la sobreventa. Los que no alcancen
 *   asiento quedan sin volar (o en lista de espera, si se decide así).
 *
 * PENDIENTE DE IMPLEMENTAR.
 */
public class ModuloAsientos {

    private final Matriz<Asiento> mapa;
    private final Arreglo<Pasajero> tiquetesVendidos = new Arreglo<>();

    public ModuloAsientos(int filas, int asientosPorFila) {
        mapa = new Matriz<>(asientosPorFila);
        // PENDIENTE: agregar las filas al mapa y crear un Asiento en cada casilla,
        // decidiendo qué filas son de primera, ejecutiva y económica
    }

    /** Registra la venta de un tiquete, aunque el avión ya esté lleno. */
    public void venderTiquete(Pasajero p) {
        throw new UnsupportedOperationException("ModuloAsientos.venderTiquete");
    }

    /** Sienta al pasajero en (fila, columna). Devuelve false si el asiento está ocupado. */
    public boolean asignarAsiento(Pasajero p, int fila, int columna) {
        throw new UnsupportedOperationException("ModuloAsientos.asignarAsiento");
    }

    public Asiento obtenerAsiento(int fila, int columna) {
        throw new UnsupportedOperationException("ModuloAsientos.obtenerAsiento");
    }

    /** true si se vendieron más tiquetes que asientos. */
    public boolean haySobreventa() {
        throw new UnsupportedOperationException("ModuloAsientos.haySobreventa");
    }

    public int capacidad() {
        throw new UnsupportedOperationException("ModuloAsientos.capacidad");
    }

    public int cantidadVendidos() {
        throw new UnsupportedOperationException("ModuloAsientos.cantidadVendidos");
    }
}
