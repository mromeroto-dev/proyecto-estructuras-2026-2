package estructuras.datos;

/**
 * Lista simplemente enlazada con referencia al primero (cabeza) y al último.
 *
 * Traducción a Java de la Lista vista en clase. Las posiciones k empiezan en 0.
 */
public class Lista<T> {

    protected NodoLista<T> cabeza;
    protected NodoLista<T> ultimo;

    public Lista() {
        cabeza = null;
        ultimo = null;
    }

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

    /** Inserta d para que quede en la posición k. Devuelve false si k no existe. */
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

    /** Borra el elemento en la posición k. Devuelve false si k no existe. */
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

    /** Devuelve el dato en la posición k. (No estaba en la versión de clase; sirve para dibujar.) */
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

    public boolean esVacia() {
        return cabeza == null;
    }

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
