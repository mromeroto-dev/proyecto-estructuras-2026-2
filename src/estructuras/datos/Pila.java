package estructuras.datos;

/**
 * Pila (LIFO): el último elemento en entrar es el primero en salir.
 *
 * Usa por dentro una Lista: se mete y se saca siempre por el inicio
 * (la cabeza de la lista es la cima de la pila), así ambas operaciones
 * son O(1). La Lista es privada para que nadie pueda insertar o borrar
 * en la mitad: desde afuera solo se ve la cima.
 *
 * @param <T> el tipo de los elementos que guarda
 */
public class Pila<T> {

    private final Lista<T> lista = new Lista<>();

    /** Crea una pila vacía. */
    public Pila() {
    }

    /**
     * Pone d encima de la pila.
     *
     * @param d el elemento que se apila
     */
    public void apilar(T d) {
        lista.insertarAlInicio(d);
    }

    /**
     * Quita y devuelve el elemento de encima.
     *
     * @return el elemento que estaba en la cima
     * @throws IllegalStateException si la pila está vacía
     */
    public T desapilar() {
        verificarNoVacia();
        return lista.eliminarPrimero();
    }

    /**
     * Devuelve el elemento de encima sin quitarlo.
     *
     * @return el elemento de la cima
     * @throws IllegalStateException si la pila está vacía
     */
    public T cima() {
        verificarNoVacia();
        return lista.obtener(0);
    }

    /**
     * Devuelve el elemento k contando desde la cima, sin quitarlo. Sirve para dibujar.
     *
     * @param k la posición desde la cima (k = 0 es la cima)
     * @return el elemento en esa posición
     * @throws IndexOutOfBoundsException si la posición k no existe
     */
    public T obtener(int k) {
        return lista.obtener(k);
    }

    /**
     * Devuelve true si la pila no tiene elementos.
     *
     * @return true si la pila no tiene elementos
     */
    public boolean esVacia() {
        return lista.esVacia();
    }

    /**
     * Devuelve la cantidad de elementos de la pila.
     *
     * @return la cantidad de elementos de la pila
     */
    public int longitud() {
        return lista.longitud();
    }

    private void verificarNoVacia() {
        if (esVacia()) {
            throw new IllegalStateException("La pila está vacía");
        }
    }
}
