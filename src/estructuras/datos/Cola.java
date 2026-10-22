package estructuras.datos;

/**
 * Cola (FIFO): el primer elemento en entrar es el primero en salir.
 *
 * Usa por dentro una Lista: se mete por el final (insertarAlUltimo) y se
 * saca por el inicio (eliminarPrimero). Como la Lista guarda la referencia
 * al último nodo, ambas operaciones son O(1). La Lista es privada para que
 * nadie pueda colarse en la mitad de la cola.
 *
 * @param <T> el tipo de los elementos que guarda
 */
public class Cola<T> {

    private final Lista<T> lista = new Lista<>();

    /** Crea una cola vacía. */
    public Cola() {
    }

    /**
     * Agrega d al final de la cola.
     *
     * @param d el elemento que se encola
     */
    public void encolar(T d) {
        lista.insertarAlUltimo(d);
    }

    /**
     * Quita y devuelve el primero de la cola.
     *
     * @return el elemento que estaba al frente
     * @throws IllegalStateException si la cola está vacía
     */
    public T desencolar() {
        verificarNoVacia();
        return lista.eliminarPrimero();
    }

    /**
     * Devuelve el primero sin quitarlo.
     *
     * @return el elemento del frente
     * @throws IllegalStateException si la cola está vacía
     */
    public T frente() {
        verificarNoVacia();
        return lista.obtener(0);
    }

    /**
     * Devuelve el elemento k contando desde el frente, sin quitarlo. Sirve para dibujar.
     *
     * @param k la posición desde el frente (k = 0 es el frente)
     * @return el elemento en esa posición
     * @throws IndexOutOfBoundsException si la posición k no existe
     */
    public T obtener(int k) {
        return lista.obtener(k);
    }

    /**
     * Devuelve true si la cola no tiene elementos.
     *
     * @return true si la cola no tiene elementos
     */
    public boolean esVacia() {
        return lista.esVacia();
    }

    /**
     * Devuelve la cantidad de elementos de la cola.
     *
     * @return la cantidad de elementos de la cola
     */
    public int longitud() {
        return lista.longitud();
    }

    private void verificarNoVacia() {
        if (esVacia()) {
            throw new IllegalStateException("La cola está vacía");
        }
    }
}
