package estructuras.datos;

/**
 * Cola (FIFO): el primer elemento en entrar es el primero en salir.
 *
 * Usa por dentro una Lista: se mete por el final (insertarAlUltimo) y se
 * saca por el inicio (eliminarPrimero). Como la Lista guarda la referencia
 * al último nodo, ambas operaciones son O(1). La Lista es privada para que
 * nadie pueda colarse en la mitad de la cola.
 */
public class Cola<T> {

    private final Lista<T> lista = new Lista<>();

    /** Agrega d al final de la cola. */
    public void encolar(T d) {
        lista.insertarAlUltimo(d);
    }

    /** Quita y devuelve el primero de la cola. Error si está vacía. */
    public T desencolar() {
        verificarNoVacia();
        return lista.eliminarPrimero();
    }

    /** Devuelve el primero sin quitarlo. Error si está vacía. */
    public T frente() {
        verificarNoVacia();
        return lista.obtener(0);
    }

    /** Devuelve el elemento k contando desde el frente (k = 0 es el frente). Sirve para dibujar. */
    public T obtener(int k) {
        return lista.obtener(k);
    }

    public boolean esVacia() {
        return lista.esVacia();
    }

    public int longitud() {
        return lista.longitud();
    }

    private void verificarNoVacia() {
        if (esVacia()) {
            throw new IllegalStateException("La cola está vacía");
        }
    }
}
