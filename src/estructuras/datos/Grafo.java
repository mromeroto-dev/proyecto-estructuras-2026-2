package estructuras.datos;

/**
 * Grafo no dirigido y ponderado, guardado con listas de adyacencia.
 *
 * Los vértices van en un arreglo dinámico y, en la misma posición de otro
 * arreglo, cada uno tiene su lista de adyacencia: las aristas que lo tocan.
 * Como el grafo no es dirigido, cada arista está en las listas de sus dos
 * puntas (es el mismo objeto en las dos). Así el grafo ocupa O(V + A), y
 * recorrer los vecinos de un vértice cuesta lo que tiene (su grado); con una
 * matriz de adyacencia ocuparía O(V²) aunque tuviera pocas aristas.
 *
 * Una arista se puede cerrar: sigue en el grafo (se ve, y se puede volver a
 * abrir), pero los recorridos y los caminos más cortos no pasan por ella.
 *
 * - Recorrido en anchura (BFS): con una Cola, visita primero los vecinos del
 *   inicio, después los vecinos de esos, y así por niveles. Sirve para saber
 *   a qué vértices se puede llegar.
 * - Dijkstra: el camino de menor peso desde un vértice a todos los demás
 *   (los pesos tienen que ser positivos). Cada vuelta elige, de los que
 *   todavía no están listos, el de menor distancia, lo deja listo y relaja
 *   sus aristas abiertas: si pasando por él se llega más barato a un vecino,
 *   esa es la nueva distancia del vecino (y él, su previo). Elegir el menor
 *   recorriendo el arreglo cuesta O(V) por vuelta, así que en total es
 *   O(V² + A); con un montículo sería O((V + A) log V), pero con unas pocas
 *   decenas de vértices no hace falta. El camino se arma de atrás hacia
 *   adelante con los previos, en una Pila.
 *
 * @param <T> el tipo de los vértices (se comparan con equals)
 */
public class Grafo<T> {

    /**
     * Una arista: sus dos puntas, su peso y si está cerrada.
     *
     * @param <T> el tipo de los vértices
     */
    public static final class Arista<T> {

        private final T a;
        private final T b;
        private final double peso;
        private boolean cerrada;

        private Arista(T a, T b, double peso) {
            this.a = a;
            this.b = b;
            this.peso = peso;
        }

        /**
         * Devuelve una punta de la arista.
         *
         * @return la primera punta (con la que se agregó)
         */
        public T getA() {
            return a;
        }

        /**
         * Devuelve la otra punta de la arista.
         *
         * @return la segunda punta
         */
        public T getB() {
            return b;
        }

        /**
         * Devuelve la punta que no es v.
         *
         * @param v una de las puntas
         * @return la otra
         */
        public T otra(T v) {
            return a.equals(v) ? b : a;
        }

        /**
         * Devuelve el peso de la arista.
         *
         * @return el peso (positivo)
         */
        public double getPeso() {
            return peso;
        }

        /**
         * Indica si la arista está cerrada (los recorridos no pasan por ella).
         *
         * @return true si está cerrada
         */
        public boolean isCerrada() {
            return cerrada;
        }

        /**
         * Indica si la arista une a estos dos vértices (en cualquier orden).
         *
         * @param x un vértice
         * @param y otro vértice
         * @return true si sus puntas son x e y
         */
        public boolean une(T x, T y) {
            return a.equals(x) && b.equals(y) || a.equals(y) && b.equals(x);
        }

        /**
         * Devuelve las dos puntas y el peso, por ejemplo "Bogotá — Madrid (9.4)".
         *
         * @return las puntas y el peso
         */
        @Override
        public String toString() {
            return a + " — " + b + " (" + peso + ")" + (cerrada ? " cerrada" : "");
        }
    }

    /**
     * Lo que deja Dijkstra desde un origen: la distancia de cada vértice, su
     * previo en el camino más corto y el orden en que fueron quedando listos.
     * Es una foto: si el grafo cambia después, no se actualiza.
     *
     * @param <T> el tipo de los vértices
     */
    public static final class Caminos<T> {

        private final T origen;
        private final Arreglo<T> vertices;
        private final double[] distancia;
        private final int[] previo;
        private final Arreglo<T> orden;

        private Caminos(T origen, Arreglo<T> vertices, double[] distancia, int[] previo, Arreglo<T> orden) {
            this.origen = origen;
            this.vertices = vertices;
            this.distancia = distancia;
            this.previo = previo;
            this.orden = orden;
        }

        /**
         * Devuelve el vértice desde el que se calcularon los caminos.
         *
         * @return el origen
         */
        public T getOrigen() {
            return origen;
        }

        /**
         * Devuelve el peso del camino más corto hasta un vértice.
         *
         * @param v el vértice
         * @return la distancia (infinita si no se puede llegar, o si v no estaba en el grafo)
         */
        public double distancia(T v) {
            int i = posicionEn(vertices, v);
            return i < 0 ? Double.POSITIVE_INFINITY : distancia[i];
        }

        /**
         * Indica si hay camino hasta un vértice.
         *
         * @param v el vértice
         * @return true si se puede llegar (el origen siempre)
         */
        public boolean alcanzable(T v) {
            return distancia(v) < Double.POSITIVE_INFINITY;
        }

        /**
         * Devuelve el vértice anterior a v en su camino más corto.
         *
         * @param v el vértice
         * @return su previo, o null si es el origen o no se puede llegar
         */
        public T previo(T v) {
            int i = posicionEn(vertices, v);
            return i < 0 || previo[i] < 0 ? null : vertices.obtener(previo[i]);
        }

        /**
         * Devuelve el camino más corto del origen hasta un vértice: se sigue
         * de previo en previo desde el final, apilando, y al desapilar sale
         * en orden.
         *
         * @param v el vértice al que se va
         * @return los vértices del camino, del origen a v (vacío si no se puede llegar)
         */
        public Arreglo<T> camino(T v) {
            Arreglo<T> salida = new Arreglo<>();
            int i = posicionEn(vertices, v);
            if (i < 0 || distancia[i] == Double.POSITIVE_INFINITY) {
                return salida;
            }
            Pila<T> pila = new Pila<>();
            while (i >= 0) {
                pila.apilar(vertices.obtener(i));
                i = previo[i];
            }
            while (!pila.esVacia()) {
                salida.agregar(pila.desapilar());
            }
            return salida;
        }

        /**
         * Devuelve el orden en que los vértices quedaron listos (su distancia
         * ya no podía bajar): primero el origen, después de menor a mayor
         * distancia. Los que no se alcanzan no están.
         *
         * @return los vértices alcanzables, en el orden de Dijkstra
         */
        public Arreglo<T> orden() {
            return orden;
        }
    }

    private final Arreglo<T> vertices = new Arreglo<>();
    private final Arreglo<Lista<Arista<T>>> adyacencia = new Arreglo<>();
    private int cantidadAristas;

    /** Crea un grafo vacío. */
    public Grafo() {
    }

    // --- Vértices ---

    /**
     * Agrega un vértice sin aristas.
     *
     * @param v el vértice
     * @throws IllegalArgumentException si ya estaba
     */
    public void agregarVertice(T v) {
        if (contiene(v)) {
            throw new IllegalArgumentException(v + " ya está en el grafo");
        }
        vertices.agregar(v);
        adyacencia.agregar(new Lista<>());
    }

    /**
     * Borra un vértice y todas las aristas que lo tocan. El último vértice
     * del arreglo pasa a ocupar su lugar (así no hay que correr a los demás).
     *
     * @param v el vértice
     * @return true si estaba
     */
    public boolean borrarVertice(T v) {
        int i = posicion(v);
        if (i < 0) {
            return false;
        }
        // Cada arista suya se quita también de la lista de la otra punta
        NodoLista<Arista<T>> aux = adyacencia.obtener(i).cabeza;
        while (aux != null) {
            quitar(adyacencia.obtener(posicion(aux.dato.otra(v))), aux.dato);
            cantidadAristas--;
            aux = aux.sig;
        }
        int ultimo = vertices.longitud() - 1;
        vertices.asignar(i, vertices.obtener(ultimo));
        adyacencia.asignar(i, adyacencia.obtener(ultimo));
        vertices.borrar();
        adyacencia.borrar();
        return true;
    }

    /**
     * Indica si un vértice está en el grafo.
     *
     * @param v el vértice
     * @return true si está
     */
    public boolean contiene(T v) {
        return posicion(v) >= 0;
    }

    /**
     * Devuelve los vértices (una copia: cambiarla no cambia el grafo).
     *
     * @return los vértices, en el orden del arreglo
     */
    public Arreglo<T> vertices() {
        Arreglo<T> copia = new Arreglo<>();
        for (int i = 0; i < vertices.longitud(); i++) {
            copia.agregar(vertices.obtener(i));
        }
        return copia;
    }

    /**
     * Devuelve cuántos vértices tiene el grafo.
     *
     * @return V
     */
    public int cantidadVertices() {
        return vertices.longitud();
    }

    // --- Aristas ---

    /**
     * Agrega una arista entre dos vértices que ya están en el grafo.
     *
     * @param a    una punta
     * @param b    la otra
     * @param peso el peso (positivo)
     * @return la arista nueva
     * @throws IllegalArgumentException si falta una punta, son el mismo vértice, el peso no es
     *                                  positivo o ya hay una arista entre ellos
     */
    public Arista<T> agregarArista(T a, T b, double peso) {
        int i = posicion(a);
        int j = posicion(b);
        if (i < 0 || j < 0) {
            throw new IllegalArgumentException((i < 0 ? a : b) + " no está en el grafo");
        }
        if (i == j) {
            throw new IllegalArgumentException("Una arista une dos vértices distintos");
        }
        if (!(peso > 0) || Double.isInfinite(peso)) {
            throw new IllegalArgumentException("El peso de una arista tiene que ser positivo");
        }
        if (arista(a, b) != null) {
            throw new IllegalArgumentException("Ya hay una arista entre " + a + " y " + b);
        }
        Arista<T> nueva = new Arista<>(a, b, peso);
        adyacencia.obtener(i).insertarAlUltimo(nueva);
        adyacencia.obtener(j).insertarAlUltimo(nueva);
        cantidadAristas++;
        return nueva;
    }

    /**
     * Borra la arista entre dos vértices.
     *
     * @param a una punta
     * @param b la otra
     * @return true si había
     */
    public boolean borrarArista(T a, T b) {
        Arista<T> arista = arista(a, b);
        if (arista == null) {
            return false;
        }
        quitar(adyacencia.obtener(posicion(a)), arista);
        quitar(adyacencia.obtener(posicion(b)), arista);
        cantidadAristas--;
        return true;
    }

    /**
     * Devuelve la arista entre dos vértices: la busca en la lista del primero.
     *
     * @param a una punta
     * @param b la otra
     * @return la arista, o null si no hay
     */
    public Arista<T> arista(T a, T b) {
        int i = posicion(a);
        if (i < 0) {
            return null;
        }
        NodoLista<Arista<T>> aux = adyacencia.obtener(i).cabeza;
        while (aux != null) {
            if (aux.dato.une(a, b)) {
                return aux.dato;
            }
            aux = aux.sig;
        }
        return null;
    }

    /**
     * Cierra la arista entre dos vértices: sigue en el grafo, pero los recorridos no pasan por ella.
     *
     * @param a una punta
     * @param b la otra
     * @throws IllegalArgumentException si no hay arista entre ellos
     */
    public void cerrar(T a, T b) {
        aristaQueHay(a, b).cerrada = true;
    }

    /**
     * Vuelve a abrir la arista entre dos vértices.
     *
     * @param a una punta
     * @param b la otra
     * @throws IllegalArgumentException si no hay arista entre ellos
     */
    public void abrir(T a, T b) {
        aristaQueHay(a, b).cerrada = false;
    }

    /** Abre todas las aristas cerradas. */
    public void abrirTodas() {
        for (int i = 0; i < adyacencia.longitud(); i++) {
            NodoLista<Arista<T>> aux = adyacencia.obtener(i).cabeza;
            while (aux != null) {
                aux.dato.cerrada = false;
                aux = aux.sig;
            }
        }
    }

    /**
     * Devuelve las aristas que tocan a un vértice (su lista de adyacencia), abiertas o cerradas.
     *
     * @param v el vértice
     * @return sus aristas (vacío si no está)
     */
    public Arreglo<Arista<T>> aristasDe(T v) {
        Arreglo<Arista<T>> salida = new Arreglo<>();
        int i = posicion(v);
        if (i < 0) {
            return salida;
        }
        NodoLista<Arista<T>> aux = adyacencia.obtener(i).cabeza;
        while (aux != null) {
            salida.agregar(aux.dato);
            aux = aux.sig;
        }
        return salida;
    }

    /**
     * Devuelve los vecinos de un vértice: las otras puntas de sus aristas (abiertas o cerradas).
     *
     * @param v el vértice
     * @return sus vecinos
     */
    public Arreglo<T> vecinos(T v) {
        Arreglo<Arista<T>> suyas = aristasDe(v);
        Arreglo<T> salida = new Arreglo<>();
        for (int k = 0; k < suyas.longitud(); k++) {
            salida.agregar(suyas.obtener(k).otra(v));
        }
        return salida;
    }

    /**
     * Devuelve el grado de un vértice: cuántas aristas lo tocan.
     *
     * @param v el vértice
     * @return su grado (0 si no está)
     */
    public int grado(T v) {
        int i = posicion(v);
        return i < 0 ? 0 : adyacencia.obtener(i).longitud();
    }

    /**
     * Devuelve todas las aristas, cada una una vez (la de la lista de su primera punta).
     *
     * @return las aristas
     */
    public Arreglo<Arista<T>> aristas() {
        Arreglo<Arista<T>> salida = new Arreglo<>();
        for (int i = 0; i < vertices.longitud(); i++) {
            NodoLista<Arista<T>> aux = adyacencia.obtener(i).cabeza;
            while (aux != null) {
                if (aux.dato.getA().equals(vertices.obtener(i))) {
                    salida.agregar(aux.dato);
                }
                aux = aux.sig;
            }
        }
        return salida;
    }

    /**
     * Devuelve cuántas aristas tiene el grafo (abiertas o cerradas).
     *
     * @return A
     */
    public int cantidadAristas() {
        return cantidadAristas;
    }

    // --- Recorridos ---

    /**
     * Recorrido en anchura desde un vértice, solo por las aristas abiertas:
     * el inicio entra a la cola; cada vez sale el del frente y entran sus
     * vecinos que todavía no se habían visto.
     *
     * @param inicio de dónde se parte
     * @return los vértices alcanzables, en el orden en que se visitaron (vacío si inicio no está)
     */
    public Arreglo<T> recorridoEnAnchura(T inicio) {
        Arreglo<T> salida = new Arreglo<>();
        int s = posicion(inicio);
        if (s < 0) {
            return salida;
        }
        boolean[] visto = new boolean[vertices.longitud()];
        Cola<Integer> cola = new Cola<>();
        visto[s] = true;
        cola.encolar(s);
        while (!cola.esVacia()) {
            int u = cola.desencolar();
            salida.agregar(vertices.obtener(u));
            NodoLista<Arista<T>> aux = adyacencia.obtener(u).cabeza;
            while (aux != null) {
                if (!aux.dato.cerrada) {
                    int w = posicion(aux.dato.otra(vertices.obtener(u)));
                    if (!visto[w]) {
                        visto[w] = true;
                        cola.encolar(w);
                    }
                }
                aux = aux.sig;
            }
        }
        return salida;
    }

    /**
     * Dijkstra desde un vértice, solo por las aristas abiertas.
     *
     * @param origen de dónde se parte
     * @return las distancias y los caminos más cortos
     * @throws IllegalArgumentException si el origen no está en el grafo
     */
    public Caminos<T> dijkstra(T origen) {
        return dijkstra(origen, 0);
    }

    /**
     * Dijkstra desde un vértice, solo por las aristas abiertas, con un costo
     * fijo por cada vértice intermedio del camino (al salir de un vértice que
     * no es el origen se suma {@code costoPorParada}). En las rutas de vuelo
     * es el tiempo de cada escala: así, entre dos caminos de casi el mismo
     * peso, gana el de menos paradas.
     *
     * @param origen         de dónde se parte
     * @param costoPorParada lo que suma cada parada intermedia (0 o más)
     * @return las distancias y los caminos más cortos
     * @throws IllegalArgumentException si el origen no está en el grafo o el costo es negativo
     */
    public Caminos<T> dijkstra(T origen, double costoPorParada) {
        int s = posicion(origen);
        if (s < 0) {
            throw new IllegalArgumentException(origen + " no está en el grafo");
        }
        if (costoPorParada < 0) {
            throw new IllegalArgumentException("El costo por parada no puede ser negativo");
        }
        int n = vertices.longitud();
        double[] distancia = new double[n];
        int[] previo = new int[n];
        boolean[] listo = new boolean[n];
        for (int i = 0; i < n; i++) {
            distancia[i] = Double.POSITIVE_INFINITY;
            previo[i] = -1;
        }
        distancia[s] = 0;
        Arreglo<T> orden = new Arreglo<>();
        for (int vuelta = 0; vuelta < n; vuelta++) {
            // El que no está listo y tiene la menor distancia
            int u = -1;
            for (int i = 0; i < n; i++) {
                if (!listo[i] && distancia[i] < Double.POSITIVE_INFINITY && (u < 0 || distancia[i] < distancia[u])) {
                    u = i;
                }
            }
            if (u < 0) {
                break; // los que faltan no se alcanzan
            }
            listo[u] = true;
            orden.agregar(vertices.obtener(u));
            double parada = u == s ? 0 : costoPorParada;
            // Relajar sus aristas abiertas
            NodoLista<Arista<T>> aux = adyacencia.obtener(u).cabeza;
            while (aux != null) {
                if (!aux.dato.cerrada) {
                    int w = posicion(aux.dato.otra(vertices.obtener(u)));
                    double porAqui = distancia[u] + parada + aux.dato.peso;
                    if (!listo[w] && porAqui < distancia[w]) {
                        distancia[w] = porAqui;
                        previo[w] = u;
                    }
                }
                aux = aux.sig;
            }
        }
        return new Caminos<>(origen, vertices(), distancia, previo, orden);
    }

    // --- Ayudantes ---

    private int posicion(T v) {
        return posicionEn(vertices, v);
    }

    private static <T> int posicionEn(Arreglo<T> arreglo, T v) {
        if (v == null) {
            return -1;
        }
        for (int i = 0; i < arreglo.longitud(); i++) {
            if (arreglo.obtener(i).equals(v)) {
                return i;
            }
        }
        return -1;
    }

    private Arista<T> aristaQueHay(T a, T b) {
        Arista<T> arista = arista(a, b);
        if (arista == null) {
            throw new IllegalArgumentException("No hay arista entre " + a + " y " + b);
        }
        return arista;
    }

    /** Quita una arista (la misma, no una igual) de una lista de adyacencia. */
    private static <T> void quitar(Lista<Arista<T>> lista, Arista<T> arista) {
        int k = 0;
        NodoLista<Arista<T>> aux = lista.cabeza;
        while (aux != null && aux.dato != arista) {
            aux = aux.sig;
            k++;
        }
        if (aux != null) {
            lista.borrar(k);
        }
    }
}
