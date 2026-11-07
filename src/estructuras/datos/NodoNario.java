package estructuras.datos;

/**
 * Nodo de un árbol n-ario: guarda un dato y sus hijos, tantos como haga
 * falta, en un Arreglo (en el orden en que se agregaron).
 */
class NodoNario<T> {

    T dato;
    Arreglo<NodoNario<T>> hijos;

    NodoNario(T dato) {
        this.dato = dato;
        this.hijos = new Arreglo<>();
    }
}
