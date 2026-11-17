package estructuras.datos;

/**
 * Árbol n-ario (o árbol general): cada nodo puede tener cualquier cantidad
 * de hijos, guardados en un Arreglo en el orden en que se agregaron. Sirve
 * para jerarquías, como los destinos, que se dividen en países, que tienen aeropuertos.
 *
 * El árbol siempre tiene una raíz y no guarda datos repetidos (se comparan
 * con equals). Para encontrar un dato hay que recorrer el árbol: O(n).
 *
 * @param <T> el tipo de los datos
 */
public class ArbolNario<T> {

    /** La raíz del árbol; nunca es null. */
    protected NodoNario<T> raiz;
    private int tamano;

    /**
     * Crea un árbol con solo la raíz.
     *
     * @param raiz el dato de la raíz
     */
    public ArbolNario(T raiz) {
        this.raiz = new NodoNario<>(raiz);
        this.tamano = 1;
    }

    // --- Agregar y borrar ---

    /**
     * Agrega un dato como el último hijo de otro.
     *
     * @param padre el dato del que va a colgar (tiene que estar en el árbol)
     * @param hijo  el dato nuevo
     * @throws IllegalArgumentException si el padre no está o el hijo ya está en el árbol
     */
    public void agregar(T padre, T hijo) {
        NodoNario<T> nodoPadre = nodoDe(raiz, padre);
        if (nodoPadre == null) {
            throw new IllegalArgumentException(padre + " no está en el árbol");
        }
        if (nodoDe(raiz, hijo) != null) {
            throw new IllegalArgumentException(hijo + " ya está en el árbol");
        }
        nodoPadre.hijos.agregar(new NodoNario<>(hijo));
        tamano++;
    }

    /**
     * Borra un dato y todo lo que cuelga de él (su subárbol).
     *
     * @param d el dato que se borra
     * @return cuántos datos se borraron (el dato y sus descendientes), o 0 si no estaba
     * @throws IllegalArgumentException si se quiere borrar la raíz
     */
    public int borrar(T d) {
        if (raiz.dato.equals(d)) {
            throw new IllegalArgumentException("La raíz no se puede borrar");
        }
        NodoNario<T> padre = padreDe(raiz, d);
        if (padre == null) {
            return 0;
        }
        // Se arma de nuevo el arreglo de hijos del padre, sin ese hijo (así no cambia el orden de los demás)
        Arreglo<NodoNario<T>> quedan = new Arreglo<>();
        int borrados = 0;
        for (int i = 0; i < padre.hijos.longitud(); i++) {
            NodoNario<T> h = padre.hijos.obtener(i);
            if (h.dato.equals(d)) {
                borrados = contar(h);
            } else {
                quedan.agregar(h);
            }
        }
        padre.hijos = quedan;
        tamano -= borrados;
        return borrados;
    }

    // --- Consultas ---

    /**
     * Devuelve el dato de la raíz.
     *
     * @return el dato de la raíz
     */
    public T getRaiz() {
        return raiz.dato;
    }

    /**
     * Indica si un dato está en el árbol.
     *
     * @param d el dato
     * @return true si está
     */
    public boolean contiene(T d) {
        return nodoDe(raiz, d) != null;
    }

    /**
     * Devuelve los hijos de un dato, en el orden en que se agregaron.
     *
     * @param d el dato
     * @return sus hijos (vacío si es una hoja)
     * @throws IllegalArgumentException si el dato no está en el árbol
     */
    public Arreglo<T> hijos(T d) {
        NodoNario<T> nodo = nodoExistente(d);
        Arreglo<T> salida = new Arreglo<>();
        for (int i = 0; i < nodo.hijos.longitud(); i++) {
            salida.agregar(nodo.hijos.obtener(i).dato);
        }
        return salida;
    }

    /**
     * Devuelve el grado de un dato: cuántos hijos tiene.
     *
     * @param d el dato
     * @return la cantidad de hijos
     * @throws IllegalArgumentException si el dato no está en el árbol
     */
    public int grado(T d) {
        return nodoExistente(d).hijos.longitud();
    }

    /**
     * Devuelve el padre de un dato.
     *
     * @param d el dato
     * @return el dato de su padre, o null si es la raíz o no está
     */
    public T padre(T d) {
        NodoNario<T> padre = padreDe(raiz, d);
        return padre == null ? null : padre.dato;
    }

    /**
     * Devuelve el camino desde la raíz hasta un dato, los dos incluidos.
     *
     * @param d el dato
     * @return el camino (vacío si el dato no está)
     */
    public Arreglo<T> camino(T d) {
        Arreglo<T> camino = new Arreglo<>();
        camino(raiz, d, camino);
        return camino;
    }

    /** Arma el camino de nodo a d; devuelve true si d está en el subárbol de nodo. */
    private boolean camino(NodoNario<T> nodo, T d, Arreglo<T> camino) {
        camino.agregar(nodo.dato);
        if (nodo.dato.equals(d)) {
            return true;
        }
        for (int i = 0; i < nodo.hijos.longitud(); i++) {
            if (camino(nodo.hijos.obtener(i), d, camino)) {
                return true;
            }
        }
        camino.borrar(); // por aquí no era: se quita del camino
        return false;
    }

    /**
     * Devuelve en qué nivel está un dato (la raíz está en el nivel 0).
     *
     * @param d el dato
     * @return su nivel, o -1 si no está
     */
    public int nivel(T d) {
        return camino(d).longitud() - 1;
    }

    /**
     * Devuelve la altura: cuántos niveles tiene (1 si solo tiene la raíz).
     *
     * @return la altura del árbol
     */
    public int altura() {
        return altura(raiz);
    }

    private int altura(NodoNario<T> nodo) {
        int mayor = 0;
        for (int i = 0; i < nodo.hijos.longitud(); i++) {
            mayor = Math.max(mayor, altura(nodo.hijos.obtener(i)));
        }
        return 1 + mayor;
    }

    /**
     * Devuelve cuántos datos tiene el árbol, contando la raíz.
     *
     * @return cuántos datos tiene el árbol
     */
    public int tamano() {
        return tamano;
    }

    // --- Recorridos ---

    /**
     * Recorrido en preorden: cada nodo y después sus hijos, de izquierda a derecha.
     *
     * @return los datos en preorden
     */
    public Arreglo<T> preorden() {
        Arreglo<T> salida = new Arreglo<>();
        preorden(raiz, salida);
        return salida;
    }

    private void preorden(NodoNario<T> nodo, Arreglo<T> salida) {
        salida.agregar(nodo.dato);
        for (int i = 0; i < nodo.hijos.longitud(); i++) {
            preorden(nodo.hijos.obtener(i), salida);
        }
    }

    /**
     * Recorrido en posorden: primero los hijos y después el nodo.
     *
     * @return los datos en posorden
     */
    public Arreglo<T> posorden() {
        Arreglo<T> salida = new Arreglo<>();
        posorden(raiz, salida);
        return salida;
    }

    private void posorden(NodoNario<T> nodo, Arreglo<T> salida) {
        for (int i = 0; i < nodo.hijos.longitud(); i++) {
            posorden(nodo.hijos.obtener(i), salida);
        }
        salida.agregar(nodo.dato);
    }

    /**
     * Recorrido por niveles: la raíz, luego todos sus hijos, luego todos sus
     * nietos... Usa una Cola: se saca un nodo y se encolan todos sus hijos.
     *
     * @return los datos por niveles
     */
    public Arreglo<T> porNiveles() {
        Arreglo<T> salida = new Arreglo<>();
        Cola<NodoNario<T>> cola = new Cola<>();
        cola.encolar(raiz);
        while (!cola.esVacia()) {
            NodoNario<T> nodo = cola.desencolar();
            salida.agregar(nodo.dato);
            for (int i = 0; i < nodo.hijos.longitud(); i++) {
                cola.encolar(nodo.hijos.obtener(i));
            }
        }
        return salida;
    }

    /**
     * Devuelve las hojas (los datos sin hijos), de izquierda a derecha.
     *
     * @return las hojas
     */
    public Arreglo<T> hojas() {
        Arreglo<T> salida = new Arreglo<>();
        Arreglo<T> todos = preorden();
        for (int i = 0; i < todos.longitud(); i++) {
            if (grado(todos.obtener(i)) == 0) {
                salida.agregar(todos.obtener(i));
            }
        }
        return salida;
    }

    // --- Ayudantes ---

    /** Busca el nodo de d en el subárbol de nodo (en preorden). */
    private NodoNario<T> nodoDe(NodoNario<T> nodo, T d) {
        if (nodo.dato.equals(d)) {
            return nodo;
        }
        for (int i = 0; i < nodo.hijos.longitud(); i++) {
            NodoNario<T> encontrado = nodoDe(nodo.hijos.obtener(i), d);
            if (encontrado != null) {
                return encontrado;
            }
        }
        return null;
    }

    /** Busca el nodo cuyo hijo tiene el dato d, en el subárbol de nodo. */
    private NodoNario<T> padreDe(NodoNario<T> nodo, T d) {
        for (int i = 0; i < nodo.hijos.longitud(); i++) {
            if (nodo.hijos.obtener(i).dato.equals(d)) {
                return nodo;
            }
            NodoNario<T> encontrado = padreDe(nodo.hijos.obtener(i), d);
            if (encontrado != null) {
                return encontrado;
            }
        }
        return null;
    }

    private NodoNario<T> nodoExistente(T d) {
        NodoNario<T> nodo = nodoDe(raiz, d);
        if (nodo == null) {
            throw new IllegalArgumentException(d + " no está en el árbol");
        }
        return nodo;
    }

    /** Cuántos nodos tiene el subárbol de nodo, contándolo a él. */
    private int contar(NodoNario<T> nodo) {
        int c = 1;
        for (int i = 0; i < nodo.hijos.longitud(); i++) {
            c += contar(nodo.hijos.obtener(i));
        }
        return c;
    }
}
