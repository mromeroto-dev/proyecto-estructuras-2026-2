package estructuras.datos;

/**
 * Árbol binario de búsqueda: cada nodo tiene a la izquierda los datos
 * menores que él y a la derecha los mayores. Por eso buscar, insertar y
 * borrar bajan por un solo camino desde la raíz: cuestan O(h), donde h es la
 * altura del árbol (O(log n) si está equilibrado, O(n) si quedó como una lista).
 *
 * No guarda datos repetidos. El orden lo da compareTo de los datos.
 *
 * Cada nodo guarda su altura. Al volver de la recursión de insertar y de
 * borrar, cada nodo del camino (de abajo hacia arriba) pasa por ajustar, que
 * aquí solo recalcula su altura. El árbol AVL (ArbolAVL) cambia ajustar para
 * que, además, equilibre el nodo con rotaciones.
 *
 * @param <T> el tipo de los datos, que se puedan comparar entre sí
 */
public class ArbolBinarioBusqueda<T extends Comparable<T>> {

    /** La raíz del árbol; null si está vacío. */
    protected NodoArbol<T> raiz;
    private int tamano;

    /** Crea un árbol vacío. */
    public ArbolBinarioBusqueda() {
        raiz = null;
        tamano = 0;
    }

    // --- Insertar, buscar y borrar ---

    /**
     * Inserta un dato en su lugar: baja desde la raíz a la izquierda si es
     * menor y a la derecha si es mayor, hasta encontrar un hueco. O(h).
     *
     * @param d el dato que se inserta
     * @return true si se insertó; false si ya había uno igual
     */
    public boolean insertar(T d) {
        int antes = tamano;
        raiz = insertar(raiz, d);
        return tamano > antes;
    }

    private NodoArbol<T> insertar(NodoArbol<T> nodo, T d) {
        if (nodo == null) {
            tamano++;
            return new NodoArbol<>(d);
        }
        int c = d.compareTo(nodo.dato);
        if (c < 0) {
            nodo.izq = insertar(nodo.izq, d);
        } else if (c > 0) {
            nodo.der = insertar(nodo.der, d);
        } else {
            return nodo; // si es igual, no se inserta (y nada cambió)
        }
        return ajustar(nodo);
    }

    /**
     * Busca el dato igual a la clave (según compareTo). O(h).
     *
     * @param clave lo que se busca
     * @return el dato guardado que es igual a la clave, o null si no está
     */
    public T buscar(T clave) {
        NodoArbol<T> nodo = nodoDe(clave);
        return nodo == null ? null : nodo.dato;
    }

    /**
     * Indica si hay un dato igual a la clave.
     *
     * @param clave lo que se busca
     * @return true si está en el árbol
     */
    public boolean contiene(T clave) {
        return nodoDe(clave) != null;
    }

    /**
     * Devuelve los datos por los que pasa la búsqueda de una clave, desde la
     * raíz. Si la clave está, el último es ella; si no, el último es el nodo
     * donde se acabó el camino (ahí iría si se insertara).
     *
     * @param clave lo que se busca
     * @return el camino, vacío si el árbol está vacío
     */
    public Arreglo<T> camino(T clave) {
        Arreglo<T> camino = new Arreglo<>();
        NodoArbol<T> nodo = raiz;
        while (nodo != null) {
            camino.agregar(nodo.dato);
            int c = clave.compareTo(nodo.dato);
            if (c == 0) {
                break;
            }
            nodo = c < 0 ? nodo.izq : nodo.der;
        }
        return camino;
    }

    /**
     * Borra el dato igual a la clave. Si el nodo tiene dos hijos, su lugar lo
     * toma el sucesor: el menor de su subárbol derecho. O(h).
     *
     * @param clave lo que se borra
     * @return true si se borró; false si no estaba
     */
    public boolean borrar(T clave) {
        int antes = tamano;
        raiz = borrar(raiz, clave);
        return tamano < antes;
    }

    private NodoArbol<T> borrar(NodoArbol<T> nodo, T clave) {
        if (nodo == null) {
            return null; // no estaba
        }
        int c = clave.compareTo(nodo.dato);
        if (c < 0) {
            nodo.izq = borrar(nodo.izq, clave);
            return ajustar(nodo);
        }
        if (c > 0) {
            nodo.der = borrar(nodo.der, clave);
            return ajustar(nodo);
        }
        // Es este nodo. Con uno o ningún hijo, ese hijo toma su lugar
        if (nodo.izq == null) {
            tamano--;
            return nodo.der;
        }
        if (nodo.der == null) {
            tamano--;
            return nodo.izq;
        }
        // Con dos hijos: se copia el sucesor aquí y se borra el sucesor de la derecha
        NodoArbol<T> sucesor = nodo.der;
        while (sucesor.izq != null) {
            sucesor = sucesor.izq;
        }
        nodo.dato = sucesor.dato;
        nodo.der = borrar(nodo.der, sucesor.dato);
        return ajustar(nodo);
    }

    /**
     * Se llama con cada nodo del camino de insertar y de borrar, de abajo
     * hacia arriba, cuando ya se arreglaron sus hijos. Aquí solo recalcula su
     * altura; el AVL lo cambia para equilibrar el nodo si hace falta.
     *
     * @param nodo un nodo del camino (no null)
     * @return el nodo que queda en su lugar (aquí, el mismo)
     */
    protected NodoArbol<T> ajustar(NodoArbol<T> nodo) {
        actualizarAltura(nodo);
        return nodo;
    }

    /**
     * Recalcula la altura de un nodo a partir de la de sus hijos. O(1).
     *
     * @param nodo el nodo (no null)
     */
    protected static void actualizarAltura(NodoArbol<?> nodo) {
        nodo.altura = 1 + Math.max(altura(nodo.izq), altura(nodo.der));
    }

    /**
     * Devuelve la altura de un subárbol: 0 si está vacío.
     *
     * @param nodo la raíz del subárbol, o null
     * @return su altura
     */
    protected static int altura(NodoArbol<?> nodo) {
        return nodo == null ? 0 : nodo.altura;
    }

    /**
     * Devuelve el factor de equilibrio de un nodo: la altura de su subárbol
     * izquierdo menos la del derecho.
     *
     * @param nodo el nodo (no null)
     * @return positivo si pesa más la izquierda, negativo si pesa más la derecha
     */
    protected static int factor(NodoArbol<?> nodo) {
        return altura(nodo.izq) - altura(nodo.der);
    }

    // --- Recorridos ---

    /**
     * Recorrido en inorden (izquierda, raíz, derecha): los datos de menor a mayor.
     *
     * @return los datos en inorden
     */
    public Arreglo<T> inorden() {
        Arreglo<T> salida = new Arreglo<>();
        inorden(raiz, salida);
        return salida;
    }

    private void inorden(NodoArbol<T> nodo, Arreglo<T> salida) {
        if (nodo != null) {
            inorden(nodo.izq, salida);
            salida.agregar(nodo.dato);
            inorden(nodo.der, salida);
        }
    }

    /**
     * Recorrido en preorden (raíz, izquierda, derecha). Insertar los datos en
     * este orden en un árbol vacío lo reconstruye igualito.
     *
     * @return los datos en preorden
     */
    public Arreglo<T> preorden() {
        Arreglo<T> salida = new Arreglo<>();
        preorden(raiz, salida);
        return salida;
    }

    private void preorden(NodoArbol<T> nodo, Arreglo<T> salida) {
        if (nodo != null) {
            salida.agregar(nodo.dato);
            preorden(nodo.izq, salida);
            preorden(nodo.der, salida);
        }
    }

    /**
     * Recorrido en posorden (izquierda, derecha, raíz): cada nodo sale después de sus hijos.
     *
     * @return los datos en posorden
     */
    public Arreglo<T> posorden() {
        Arreglo<T> salida = new Arreglo<>();
        posorden(raiz, salida);
        return salida;
    }

    private void posorden(NodoArbol<T> nodo, Arreglo<T> salida) {
        if (nodo != null) {
            posorden(nodo.izq, salida);
            posorden(nodo.der, salida);
            salida.agregar(nodo.dato);
        }
    }

    /**
     * Recorrido por niveles: la raíz, luego sus hijos, luego sus nietos... Usa
     * una Cola: se saca un nodo y se encolan sus hijos.
     *
     * @return los datos por niveles, de izquierda a derecha en cada nivel
     */
    public Arreglo<T> porNiveles() {
        Arreglo<T> salida = new Arreglo<>();
        if (raiz == null) {
            return salida;
        }
        Cola<NodoArbol<T>> cola = new Cola<>();
        cola.encolar(raiz);
        while (!cola.esVacia()) {
            NodoArbol<T> nodo = cola.desencolar();
            salida.agregar(nodo.dato);
            if (nodo.izq != null) {
                cola.encolar(nodo.izq);
            }
            if (nodo.der != null) {
                cola.encolar(nodo.der);
            }
        }
        return salida;
    }

    // --- Consultas ---

    /**
     * Devuelve cuántos datos tiene el árbol.
     *
     * @return cuántos datos tiene el árbol
     */
    public int tamano() {
        return tamano;
    }

    /**
     * Devuelve true si el árbol no tiene datos.
     *
     * @return true si el árbol no tiene datos
     */
    public boolean esVacio() {
        return raiz == null;
    }

    /**
     * Devuelve la altura: cuántos niveles tiene (0 si está vacío, 1 si solo
     * tiene la raíz). Es O(1), porque cada nodo guarda la suya.
     *
     * @return la altura del árbol
     */
    public int altura() {
        return altura(raiz);
    }

    /**
     * Devuelve el hijo izquierdo de un dato.
     *
     * @param clave el dato
     * @return el dato de su hijo izquierdo, o null si no tiene o si la clave no está
     */
    public T izquierdo(T clave) {
        NodoArbol<T> nodo = nodoDe(clave);
        return nodo == null || nodo.izq == null ? null : nodo.izq.dato;
    }

    /**
     * Devuelve el hijo derecho de un dato.
     *
     * @param clave el dato
     * @return el dato de su hijo derecho, o null si no tiene o si la clave no está
     */
    public T derecho(T clave) {
        NodoArbol<T> nodo = nodoDe(clave);
        return nodo == null || nodo.der == null ? null : nodo.der.dato;
    }

    /**
     * Devuelve el factor de equilibrio de un dato: la altura de su subárbol
     * izquierdo menos la del derecho. En un árbol equilibrado es −1, 0 o 1.
     *
     * @param clave el dato
     * @return el factor de equilibrio (0 si la clave no está)
     */
    public int factorEquilibrio(T clave) {
        NodoArbol<T> nodo = nodoDe(clave);
        return nodo == null ? 0 : factor(nodo);
    }

    /**
     * Indica si el árbol está equilibrado como un AVL: en cada nodo, las
     * alturas de sus dos subárboles difieren a lo más en 1. O(n).
     *
     * @return true si ningún nodo tiene factor de equilibrio 2 o más (o −2 o menos)
     */
    public boolean estaEquilibrado() {
        return equilibrado(raiz);
    }

    private boolean equilibrado(NodoArbol<T> nodo) {
        return nodo == null || (Math.abs(factor(nodo)) <= 1 && equilibrado(nodo.izq) && equilibrado(nodo.der));
    }

    /**
     * Devuelve el dato de la raíz.
     *
     * @return el dato de la raíz, o null si el árbol está vacío
     */
    public T getRaiz() {
        return raiz == null ? null : raiz.dato;
    }

    /**
     * Devuelve en qué nivel está un dato (la raíz está en el nivel 0).
     *
     * @param clave el dato
     * @return su nivel, o -1 si no está
     */
    public int nivel(T clave) {
        NodoArbol<T> nodo = raiz;
        int nivel = 0;
        while (nodo != null) {
            int c = clave.compareTo(nodo.dato);
            if (c == 0) {
                return nivel;
            }
            nodo = c < 0 ? nodo.izq : nodo.der;
            nivel++;
        }
        return -1;
    }

    /**
     * Devuelve el padre de un dato.
     *
     * @param clave el dato
     * @return el dato de su padre, o null si es la raíz o no está
     */
    public T padre(T clave) {
        Arreglo<T> camino = camino(clave);
        int n = camino.longitud();
        if (n < 2 || camino.obtener(n - 1).compareTo(clave) != 0) {
            return null;
        }
        return camino.obtener(n - 2);
    }

    /**
     * Devuelve el menor dato del árbol (el de más a la izquierda).
     *
     * @return el menor dato, o null si el árbol está vacío
     */
    public T minimo() {
        if (raiz == null) {
            return null;
        }
        NodoArbol<T> nodo = raiz;
        while (nodo.izq != null) {
            nodo = nodo.izq;
        }
        return nodo.dato;
    }

    /**
     * Devuelve el mayor dato del árbol (el de más a la derecha).
     *
     * @return el mayor dato, o null si el árbol está vacío
     */
    public T maximo() {
        if (raiz == null) {
            return null;
        }
        NodoArbol<T> nodo = raiz;
        while (nodo.der != null) {
            nodo = nodo.der;
        }
        return nodo.dato;
    }

    private NodoArbol<T> nodoDe(T clave) {
        NodoArbol<T> nodo = raiz;
        while (nodo != null) {
            int c = clave.compareTo(nodo.dato);
            if (c == 0) {
                return nodo;
            }
            nodo = c < 0 ? nodo.izq : nodo.der;
        }
        return null;
    }
}
