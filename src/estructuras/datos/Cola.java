package estructuras.datos;

/**
 * Cola (FIFO): el primer elemento en entrar es el primero en salir.
 *
 * PENDIENTE DE IMPLEMENTAR (módulo de migración).
 * Idea: apoyarse en Lista (insertarAlUltimo + eliminarPrimero), que ya
 * guarda la referencia al último nodo; así ambas operaciones son O(1).
 */
public class Cola<T> {

    /** Agrega d al final de la cola. */
    public void encolar(T d) {
        throw new UnsupportedOperationException("Cola.encolar");
    }

    /** Quita y devuelve el primero de la cola. Error si está vacía. */
    public T desencolar() {
        throw new UnsupportedOperationException("Cola.desencolar");
    }

    /** Devuelve el primero sin quitarlo. Error si está vacía. */
    public T frente() {
        throw new UnsupportedOperationException("Cola.frente");
    }

    /** Devuelve el elemento k contando desde el frente (k = 0 es el frente). Sirve para dibujar. */
    public T obtener(int k) {
        throw new UnsupportedOperationException("Cola.obtener");
    }

    public boolean esVacia() {
        throw new UnsupportedOperationException("Cola.esVacia");
    }

    public int longitud() {
        throw new UnsupportedOperationException("Cola.longitud");
    }
}
