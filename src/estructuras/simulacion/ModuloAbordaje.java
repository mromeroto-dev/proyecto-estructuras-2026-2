package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.ColaPrioridad;
import estructuras.modelo.Pasajero;

/**
 * Módulo 3: abordaje. Estructura principal: cola con prioridad.
 *
 * Los pasajeros esperan en la sala y abordan por grupos de prioridad
 * (ver prioridadDe). Dentro de un mismo grupo, en orden de llegada.
 *
 * PENDIENTE DE IMPLEMENTAR.
 */
public class ModuloAbordaje {

    private final ColaPrioridad<Pasajero> sala = new ColaPrioridad<>();
    private final Arreglo<Pasajero> abordados = new Arreglo<>();

    /** Grupo de abordaje: 1 asistencia especial, 2 primera, 3 ejecutiva, 4 económica. */
    public static int prioridadDe(Pasajero p) {
        if (p.isAsistenciaEspecial()) {
            return 1;
        }
        return switch (p.getClase()) {
            case PRIMERA -> 2;
            case EJECUTIVA -> 3;
            case ECONOMICA -> 4;
        };
    }

    /** El pasajero llega a la sala de espera. */
    public void llegarASala(Pasajero p) {
        throw new UnsupportedOperationException("ModuloAbordaje.llegarASala");
    }

    /** Aborda el siguiente según prioridad. Error si la sala está vacía. */
    public Pasajero abordarSiguiente() {
        throw new UnsupportedOperationException("ModuloAbordaje.abordarSiguiente");
    }
}
