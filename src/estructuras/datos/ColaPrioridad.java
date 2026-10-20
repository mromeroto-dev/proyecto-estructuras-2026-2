package estructuras.datos;

/**
 * Cola con prioridad: sale primero el elemento de mayor prioridad.
 *
 * Contrato que debe cumplir la implementación:
 * - Un número de prioridad MENOR significa MAYOR prioridad (1 sale antes que 4).
 * - Con la misma prioridad se respeta el orden de llegada (como una cola normal).
 *
 * PENDIENTE DE IMPLEMENTAR (módulo de abordaje).
 */
public class ColaPrioridad<T> {

    /** Agrega d con la prioridad dada. */
    public void encolar(T d, int prioridad) {
        throw new UnsupportedOperationException("ColaPrioridad.encolar");
    }

    /** Quita y devuelve el de mayor prioridad. Error si está vacía. */
    public T desencolar() {
        throw new UnsupportedOperationException("ColaPrioridad.desencolar");
    }

    /** Devuelve el de mayor prioridad sin quitarlo. Error si está vacía. */
    public T frente() {
        throw new UnsupportedOperationException("ColaPrioridad.frente");
    }

    /** Devuelve el elemento k en el orden en que van a salir (k = 0 es el frente). Sirve para dibujar. */
    public T obtener(int k) {
        throw new UnsupportedOperationException("ColaPrioridad.obtener");
    }

    public boolean esVacia() {
        throw new UnsupportedOperationException("ColaPrioridad.esVacia");
    }

    public int longitud() {
        throw new UnsupportedOperationException("ColaPrioridad.longitud");
    }
}
