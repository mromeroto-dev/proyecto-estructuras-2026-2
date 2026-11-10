package estructuras.datos;

/**
 * Árbol AVL: un árbol binario de búsqueda que se mantiene equilibrado. En
 * cada nodo, las alturas de sus dos subárboles difieren a lo más en 1 (su
 * factor de equilibrio, altura izquierda − altura derecha, es −1, 0 o 1). Así
 * la altura queda en O(log n) aunque los datos lleguen en orden, y buscar,
 * insertar y borrar cuestan O(log n) siempre. Un ABB común, con los datos en
 * orden, queda como una lista: altura n y búsquedas de O(n).
 *
 * Insertar y borrar son los del ABB. La diferencia está al volver de la
 * recursión: cada nodo del camino, de abajo hacia arriba, recalcula su altura
 * y, si quedó desequilibrado (factor 2 o −2), se arregla con una rotación:
 *
 * - Pesa a la izquierda y su hijo izquierdo no pesa a la derecha: rotación
 *   simple a la derecha (sube el hijo izquierdo).
 * - Pesa a la izquierda y su hijo izquierdo pesa a la derecha: rotación
 *   doble (primero el hijo a la izquierda y luego el nodo a la derecha: sube
 *   el nieto).
 * - Y lo mismo al revés cuando pesa a la derecha.
 *
 * Una rotación cambia quién es padre de quién, pero no el orden: el inorden
 * queda igual. Cuesta O(1), porque solo cambian dos o tres enlaces.
 *
 * El equilibrio automático se puede apagar: entonces se comporta como un ABB
 * común (sirve para ver cómo se degenera) y se puede rotar a mano. Con
 * equilibrarUnPaso se arregla de a una rotación lo que falte.
 *
 * @param <T> el tipo de los datos, que se puedan comparar entre sí
 */
public class ArbolAVL<T extends Comparable<T>> extends ArbolBinarioBusqueda<T> {

    /** Las rotaciones del AVL. Las dobles son dos simples seguidas. */
    public enum TipoRotacion {
        /** Sube el hijo derecho: el nodo pesaba a la derecha. */
        SIMPLE_IZQUIERDA("simple a la izquierda", 1),
        /** Sube el hijo izquierdo: el nodo pesaba a la izquierda. */
        SIMPLE_DERECHA("simple a la derecha", 1),
        /** El hijo izquierdo pesaba a la derecha: se rota él a la izquierda y luego el nodo a la derecha. */
        DOBLE_IZQUIERDA_DERECHA("doble izquierda-derecha", 2),
        /** El hijo derecho pesaba a la izquierda: se rota él a la derecha y luego el nodo a la izquierda. */
        DOBLE_DERECHA_IZQUIERDA("doble derecha-izquierda", 2);

        private final String nombre;
        private final int rotaciones;

        TipoRotacion(String nombre, int rotaciones) {
            this.nombre = nombre;
            this.rotaciones = rotaciones;
        }

        /**
         * Devuelve cuántas rotaciones simples son: 1 o 2.
         *
         * @return 1 si es simple, 2 si es doble
         */
        public int rotaciones() {
            return rotaciones;
        }

        /**
         * Devuelve el nombre para mostrar, por ejemplo "simple a la izquierda".
         *
         * @return el nombre para mostrar
         */
        @Override
        public String toString() {
            return nombre;
        }
    }

    /**
     * Una rotación que se hizo: de qué tipo y en qué nodo (el que estaba
     * desequilibrado, o el que se eligió al rotar a mano).
     *
     * @param <D>  el tipo de los datos
     * @param tipo de qué tipo fue
     * @param dato el dato del nodo donde se rotó
     */
    public record Rotacion<D>(TipoRotacion tipo, D dato) {
    }

    private boolean automatico;
    private Arreglo<Rotacion<T>> ultimas;

    /** Crea un árbol vacío, con el equilibrio automático encendido. */
    public ArbolAVL() {
        super();
        automatico = true;
        ultimas = new Arreglo<>();
    }

    // --- Insertar y borrar: los del ABB, equilibrando al volver ---

    /**
     * Inserta un dato como en el ABB y, al volver, equilibra cada nodo del
     * camino que haga falta. O(log n).
     *
     * @param d el dato que se inserta
     * @return true si se insertó; false si ya había uno igual
     */
    @Override
    public boolean insertar(T d) {
        ultimas = new Arreglo<>();
        return super.insertar(d);
    }

    /**
     * Borra un dato como en el ABB y, al volver, equilibra cada nodo del
     * camino que haga falta (al borrar puede hacer falta más de una
     * rotación). O(log n).
     *
     * @param clave lo que se borra
     * @return true si se borró; false si no estaba
     */
    @Override
    public boolean borrar(T clave) {
        ultimas = new Arreglo<>();
        return super.borrar(clave);
    }

    /**
     * Recalcula la altura del nodo y, si el equilibrio automático está
     * encendido y el nodo quedó desequilibrado, lo equilibra.
     *
     * @param nodo un nodo del camino de insertar o borrar
     * @return el nodo que queda en su lugar (otro, si hubo rotación)
     */
    @Override
    protected NodoArbol<T> ajustar(NodoArbol<T> nodo) {
        actualizarAltura(nodo);
        return automatico ? equilibrar(nodo) : nodo;
    }

    /** Si el nodo está desequilibrado, hace la rotación que toca (y la anota); devuelve el nodo que queda arriba. */
    private NodoArbol<T> equilibrar(NodoArbol<T> nodo) {
        int f = factor(nodo);
        if (f > 1) { // pesa a la izquierda
            if (factor(nodo.izq) >= 0) {
                anotar(TipoRotacion.SIMPLE_DERECHA, nodo);
                return rotacionDerecha(nodo);
            }
            anotar(TipoRotacion.DOBLE_IZQUIERDA_DERECHA, nodo);
            nodo.izq = rotacionIzquierda(nodo.izq);
            return rotacionDerecha(nodo);
        }
        if (f < -1) { // pesa a la derecha
            if (factor(nodo.der) <= 0) {
                anotar(TipoRotacion.SIMPLE_IZQUIERDA, nodo);
                return rotacionIzquierda(nodo);
            }
            anotar(TipoRotacion.DOBLE_DERECHA_IZQUIERDA, nodo);
            nodo.der = rotacionDerecha(nodo.der);
            return rotacionIzquierda(nodo);
        }
        return nodo; // ya estaba equilibrado
    }

    /*
     * Rotación a la derecha: sube el hijo izquierdo (h) y el nodo baja a ser
     * su hijo derecho. El subárbol de en medio (B) cambia de padre.
     *
     *         nodo              h
     *        /    \           /   \
     *       h      C   →     A    nodo
     *      / \                   /    \
     *     A   B                 B      C
     *
     * La rotación a la izquierda es el espejo.
     */

    private static <T> NodoArbol<T> rotacionDerecha(NodoArbol<T> nodo) {
        NodoArbol<T> h = nodo.izq;
        nodo.izq = h.der;
        h.der = nodo;
        actualizarAltura(nodo); // primero el que quedó abajo
        actualizarAltura(h);
        return h;
    }

    private static <T> NodoArbol<T> rotacionIzquierda(NodoArbol<T> nodo) {
        NodoArbol<T> h = nodo.der;
        nodo.der = h.izq;
        h.izq = nodo;
        actualizarAltura(nodo);
        actualizarAltura(h);
        return h;
    }

    private void anotar(TipoRotacion tipo, NodoArbol<T> nodo) {
        ultimas.agregar(new Rotacion<>(tipo, nodo.dato));
    }

    // --- El equilibrio automático, rotar a mano y equilibrar de a un paso ---

    /**
     * Indica si el equilibrio automático está encendido (si lo está, el árbol es AVL).
     *
     * @return true si insertar y borrar equilibran el árbol
     */
    public boolean isAutomatico() {
        return automatico;
    }

    /**
     * Enciende o apaga el equilibrio automático. Apagado, insertar y borrar
     * son los de un ABB común.
     *
     * @param encendido true para encenderlo
     * @throws IllegalStateException si se enciende con el árbol desequilibrado (hay que equilibrarlo antes)
     */
    public void setAutomatico(boolean encendido) {
        if (encendido && !estaEquilibrado()) {
            throw new IllegalStateException("El árbol no está equilibrado: equilíbralo antes de encender el equilibrio automático");
        }
        automatico = encendido;
    }

    /**
     * Rota a la izquierda en el nodo de un dato: sube su hijo derecho. Solo
     * con el equilibrio automático apagado.
     *
     * @param clave el dato del nodo
     * @return true si se rotó; false si no está o no tiene hijo derecho
     * @throws IllegalStateException si el equilibrio automático está encendido
     */
    public boolean rotarIzquierda(T clave) {
        return rotarAMano(clave, true);
    }

    /**
     * Rota a la derecha en el nodo de un dato: sube su hijo izquierdo. Solo
     * con el equilibrio automático apagado.
     *
     * @param clave el dato del nodo
     * @return true si se rotó; false si no está o no tiene hijo izquierdo
     * @throws IllegalStateException si el equilibrio automático está encendido
     */
    public boolean rotarDerecha(T clave) {
        return rotarAMano(clave, false);
    }

    private boolean rotarAMano(T clave, boolean aLaIzquierda) {
        if (automatico) {
            throw new IllegalStateException("Con el equilibrio automático encendido no se rota a mano: apágalo primero");
        }
        ultimas = new Arreglo<>();
        raiz = rotarEn(raiz, clave, aLaIzquierda);
        return !ultimas.esVacio();
    }

    /** Baja hasta el nodo de la clave, lo rota y, al volver, recalcula la altura de los de arriba. */
    private NodoArbol<T> rotarEn(NodoArbol<T> nodo, T clave, boolean aLaIzquierda) {
        if (nodo == null) {
            return null; // no estaba
        }
        int c = clave.compareTo(nodo.dato);
        if (c == 0) {
            if (aLaIzquierda && nodo.der != null) {
                anotar(TipoRotacion.SIMPLE_IZQUIERDA, nodo);
                return rotacionIzquierda(nodo);
            }
            if (!aLaIzquierda && nodo.izq != null) {
                anotar(TipoRotacion.SIMPLE_DERECHA, nodo);
                return rotacionDerecha(nodo);
            }
            return nodo; // no tiene el hijo que tendría que subir
        }
        if (c < 0) {
            nodo.izq = rotarEn(nodo.izq, clave, aLaIzquierda);
        } else {
            nodo.der = rotarEn(nodo.der, clave, aLaIzquierda);
        }
        actualizarAltura(nodo);
        return nodo;
    }

    /**
     * Hace una sola de las rotaciones (simple o doble) que faltan para que el
     * árbol quede equilibrado: busca el nodo desequilibrado más profundo (el
     * primero en posorden, que ya tiene sus subárboles equilibrados) y le
     * aplica la rotación del AVL. Llamándolo hasta que devuelva null, cualquier
     * árbol queda equilibrado. O(n) por paso.
     *
     * @return la rotación que se hizo, o null si ya estaba equilibrado
     */
    public Rotacion<T> equilibrarUnPaso() {
        ultimas = new Arreglo<>();
        raiz = pasoEn(raiz);
        return ultimas.esVacio() ? null : ultimas.obtener(0);
    }

    private NodoArbol<T> pasoEn(NodoArbol<T> nodo) {
        if (nodo == null || !ultimas.esVacio()) {
            return nodo; // vacío, o el paso ya se hizo más abajo
        }
        nodo.izq = pasoEn(nodo.izq);
        nodo.der = pasoEn(nodo.der);
        actualizarAltura(nodo); // por si el paso se hizo en uno de sus subárboles
        return ultimas.esVacio() ? equilibrar(nodo) : nodo;
    }

    /**
     * Equilibra todo el árbol (de a un paso, hasta que no falte ninguno) y
     * enciende el equilibrio automático.
     *
     * @return cuántas rotaciones simples hicieron falta (una doble cuenta dos)
     */
    public int equilibrarTodo() {
        int rotaciones = 0;
        Rotacion<T> r = equilibrarUnPaso();
        while (r != null) {
            rotaciones += r.tipo().rotaciones();
            r = equilibrarUnPaso();
        }
        automatico = true;
        return rotaciones;
    }

    /**
     * Devuelve las rotaciones que hizo la última operación (insertar, borrar,
     * rotar a mano o equilibrar un paso), en el orden en que se hicieron.
     *
     * @return las rotaciones, vacío si no hubo
     */
    public Arreglo<Rotacion<T>> getUltimasRotaciones() {
        return ultimas;
    }
}
