package estructuras.datos;

/**
 * Nodo de un árbol binario: guarda un dato, apunta a sus dos hijos y sabe su
 * altura (cuántos niveles tiene el subárbol que empieza en él: 1 si es una hoja).
 */
class NodoArbol<T> {

    T dato;
    NodoArbol<T> izq;
    NodoArbol<T> der;
    int altura;

    NodoArbol(T dato) {
        this.dato = dato;
        this.izq = null;
        this.der = null;
        this.altura = 1;
    }
}
