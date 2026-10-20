package estructuras.simulacion;

import estructuras.datos.Cola;
import estructuras.datos.Pila;
import estructuras.modelo.Pasajero;

/**
 * Módulo 2: control de migración. Estructuras: cola y pila.
 *
 * - Cola: la fila de pasajeros que esperan pasar por la ventanilla, en
 *   orden de llegada.
 * - Pila: el historial de decisiones del oficial. La última decisión queda
 *   encima, así que "deshacer" la saca y devuelve al pasajero a la ventanilla.
 *
 * PENDIENTE DE IMPLEMENTAR.
 */
public class ModuloMigracion {

    public enum Resultado {
        APROBADO("Aprobado"),
        RECHAZADO("Rechazado"),
        REVISION_EQUIPAJE("Revisión de equipaje");

        private final String nombre;

        Resultado(String nombre) {
            this.nombre = nombre;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    /** Lo que decidió el oficial sobre un pasajero. */
    public record Decision(Pasajero pasajero, Resultado resultado) {
    }

    private final Cola<Pasajero> fila = new Cola<>();
    private final Pila<Decision> historial = new Pila<>();
    private Pasajero enVentanilla; // null si la ventanilla está libre

    /** Un pasajero llega y se forma al final de la fila. */
    public void llegarAFila(Pasajero p) {
        throw new UnsupportedOperationException("ModuloMigracion.llegarAFila");
    }

    /** Pasa el primero de la fila a la ventanilla. Error si la ventanilla está ocupada o la fila vacía. */
    public Pasajero llamarSiguiente() {
        throw new UnsupportedOperationException("ModuloMigracion.llamarSiguiente");
    }

    /** El oficial decide sobre el pasajero en ventanilla; la decisión se apila en el historial. */
    public void decidir(Resultado resultado) {
        throw new UnsupportedOperationException("ModuloMigracion.decidir");
    }

    /** Deshace la última decisión: el pasajero vuelve a la ventanilla. Error si no hay decisiones. */
    public Decision deshacer() {
        throw new UnsupportedOperationException("ModuloMigracion.deshacer");
    }

    public Pasajero getEnVentanilla() {
        return enVentanilla;
    }
}
