package estructuras.datos;

/**
 * Nodo de una lista enlazada: guarda un dato y apunta al siguiente nodo.
 */
class NodoLista<T> {

    T dato;
    NodoLista<T> sig;

    NodoLista(T dato) {
        this.dato = dato;
        this.sig = null;
    }
}
