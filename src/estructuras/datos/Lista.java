package estructuras.datos;

/**
 * Lista simplemente enlazada con referencia al primero (cabeza) y al último.
 *
 * Traducción a Java de la Lista vista en clase. Las posiciones k empiezan en 0.
 *
 * @param <T> el tipo de los elementos que guarda
 */
public class Lista<T> {

    /** Primer nodo de la lista; null si está vacía. */
    protected NodoLista<T> cabeza;
    /** Último nodo de la lista; null si está vacía. */
    protected NodoLista<T> ultimo;

    /** Crea una lista vacía. */
    public Lista() {
        cabeza = null;
        ultimo = null;
    }

    /**
     * Inserta un elemento al final de la lista. O(1) gracias a la referencia al último.
     *
     * @param d el elemento que se inserta
     */
    public void insertarAlUltimo(T d) {
        if (esVacia()) {
            cabeza = new NodoLista<>(d);
            ultimo = cabeza;
        } else {
            NodoLista<T> aux = new NodoLista<>(d);
            ultimo.sig = aux;
            ultimo = aux;
        }
    }

    /**
     * Inserta un elemento al inicio de la lista. O(1).
     *
     * @param d el elemento que se inserta
     */
    public void insertarAlInicio(T d) {
        if (esVacia()) {
            cabeza = new NodoLista<>(d);
            ultimo = cabeza;
        } else {
            NodoLista<T> aux = new NodoLista<>(d);
            aux.sig = cabeza;
            cabeza = aux;
        }
    }

    /**
     * Inserta d para que quede en la posición k.
     *
     * @param d el elemento que se inserta
     * @param k la posición que ocupará, desde 0
     * @return true si se insertó; false si la posición k no existe
     */
    public boolean insertar(T d, int k) {
        if (k == 0) {
            insertarAlInicio(d);
            return true;
        }
        NodoLista<T> aux = cabeza;
        while (k > 1 && aux != null) {
            aux = aux.sig;
            k--;
        }
        if (aux == null) {
            return false;
        }
        NodoLista<T> nuevo = new NodoLista<>(d);
        nuevo.sig = aux.sig;
        if (aux == ultimo) {
            ultimo = nuevo;
        }
        aux.sig = nuevo;
        return true;
    }

    /**
     * Borra el elemento en la posición k.
     *
     * @param k la posición del elemento, desde 0
     * @return true si se borró; false si la lista está vacía o la posición k no existe
     */
    public boolean borrar(int k) {
        if (esVacia()) {
            return false;
        }
        if (k == 0) {
            eliminarPrimero();
            return true;
        }
        NodoLista<T> aux = cabeza;
        while (k > 1 && aux != null) {
            aux = aux.sig;
            k--;
        }
        if (aux == null || aux.sig == null) {
            return false;
        }
        NodoLista<T> aborrar = aux.sig;
        aux.sig = aborrar.sig;
        if (aborrar == ultimo) {
            ultimo = aux;
        }
        return true;
    }

    /**
     * Quita y devuelve el primer elemento. O(1).
     *
     * @return el elemento que estaba de primero
     * @throws IllegalStateException si la lista está vacía
     */
    public T eliminarPrimero() {
        if (esVacia()) {
            throw new IllegalStateException("La lista está vacía");
        }
        T d = cabeza.dato;
        cabeza = cabeza.sig;
        if (esVacia()) {
            ultimo = null;
        }
        return d;
    }

    /** Invierte el orden de la lista cambiando los enlaces, sin crear nodos nuevos. */
    public void invertir() {
        if (!esVacia()) {
            NodoLista<T> a = null;
            NodoLista<T> b = cabeza;
            NodoLista<T> c = b.sig;
            while (c != null) {
                b.sig = a;
                a = b;
                b = c;
                c = c.sig;
            }
            b.sig = a;
            a = cabeza;
            cabeza = ultimo;
            ultimo = a;
        }
    }

    /**
     * Devuelve el dato en la posición k sin quitarlo. O(k). (No estaba en la
     * versión de clase; sirve para recorrer la lista al dibujarla.)
     *
     * @param k la posición, desde 0
     * @return el dato en esa posición
     * @throws IndexOutOfBoundsException si la posición k no existe
     */
    public T obtener(int k) {
        NodoLista<T> aux = cabeza;
        while (k > 0 && aux != null) {
            aux = aux.sig;
            k--;
        }
        if (aux == null || k < 0) {
            throw new IndexOutOfBoundsException("Posición fuera de la lista");
        }
        return aux.dato;
    }

    /**
     * Devuelve true si la lista no tiene elementos.
     *
     * @return true si la lista no tiene elementos
     */
    public boolean esVacia() {
        return cabeza == null;
    }

    /**
     * Devuelve la cantidad de elementos, contándolos uno por uno (O(n)).
     *
     * @return la cantidad de elementos, contándolos uno por uno (O(n))
     */
    public int longitud() {
        int c = 0;
        NodoLista<T> aux = cabeza;
        while (aux != null) {
            c++;
            aux = aux.sig;
        }
        return c;
    }
}
