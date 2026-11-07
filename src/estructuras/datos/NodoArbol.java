package estructuras.datos;

/**
 * Nodo de un árbol binario: guarda un dato y apunta a sus dos hijos.
 */
class NodoArbol<T> {

    T dato;
    NodoArbol<T> izq;
    NodoArbol<T> der;

    NodoArbol(T dato) {
        this.dato = dato;
        this.izq = null;
        this.der = null;
    }
}
