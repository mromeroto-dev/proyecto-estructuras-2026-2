package estructuras.datos;

import java.util.function.IntBinaryOperator;
import java.util.function.IntPredicate;

/**
 * Árbol de segmentos sobre un arreglo de enteros: responde preguntas sobre un
 * rango (la suma, el máximo o el mínimo de las posiciones i a j) en O(log n),
 * y deja cambiar un valor también en O(log n). Sin el árbol, cada pregunta
 * recorre el rango: O(n).
 *
 * Cada nodo cubre un rango del arreglo y guarda la respuesta de ese rango. La
 * raíz cubre todo el arreglo; cada nodo parte su rango por la mitad y le da
 * una mitad a cada hijo; las hojas cubren una sola posición. Para responder
 * por un rango cualquiera basta juntar O(log n) nodos que lo cubren completos,
 * sin bajar hasta las hojas. Al cambiar un valor, solo se recalculan los
 * nodos del camino de su hoja a la raíz.
 *
 * Como en el montículo, el árbol se guarda en un arreglo: la raíz va en la
 * posición 1 y los hijos del nodo k en 2k y 2k + 1. Con 4n posiciones siempre
 * alcanza.
 *
 * Qué guarda cada nodo lo decide la operación con que se juntan las
 * respuestas de sus dos hijos (sumar, quedarse con el mayor...), que tiene que
 * ser asociativa, y su neutro: el valor que no cambia nada al juntarse (0 para
 * la suma).
 */
public class ArbolSegmentos {

    private final int n;
    private final int[] valor;   // valor[k]: la respuesta del rango que cubre el nodo k
    private final int[] desde;   // el nodo k cubre las posiciones desde[k] a hasta[k]
    private final int[] hasta;
    private final int[] hoja;    // hoja[i]: el nodo hoja de la posición i
    private final IntBinaryOperator juntar;
    private final int neutro;

    /**
     * Construye el árbol sobre una copia de los datos, de abajo hacia arriba:
     * primero las hojas y luego cada nodo con lo de sus dos hijos. O(n).
     *
     * @param datos  los valores iniciales (al menos uno)
     * @param juntar cómo se juntan las respuestas de dos rangos seguidos (asociativa)
     * @param neutro el valor que no cambia nada al juntarse
     * @throws IllegalArgumentException si no hay datos
     */
    public ArbolSegmentos(int[] datos, IntBinaryOperator juntar, int neutro) {
        if (datos.length == 0) {
            throw new IllegalArgumentException("El árbol de segmentos necesita al menos un dato");
        }
        this.n = datos.length;
        this.juntar = juntar;
        this.neutro = neutro;
        valor = new int[4 * n];
        desde = new int[4 * n];
        hasta = new int[4 * n];
        hoja = new int[n];
        construir(1, 0, n - 1, datos);
    }

    /**
     * Crea un árbol de sumas: cada nodo guarda la suma de su rango.
     *
     * @param datos los valores iniciales
     * @return el árbol
     */
    public static ArbolSegmentos deSumas(int[] datos) {
        return new ArbolSegmentos(datos, Integer::sum, 0);
    }

    /**
     * Crea un árbol de máximos: cada nodo guarda el mayor valor de su rango.
     *
     * @param datos los valores iniciales
     * @return el árbol
     */
    public static ArbolSegmentos deMaximos(int[] datos) {
        return new ArbolSegmentos(datos, Math::max, Integer.MIN_VALUE);
    }

    /**
     * Crea un árbol de mínimos: cada nodo guarda el menor valor de su rango.
     *
     * @param datos los valores iniciales
     * @return el árbol
     */
    public static ArbolSegmentos deMinimos(int[] datos) {
        return new ArbolSegmentos(datos, Math::min, Integer.MAX_VALUE);
    }

    private void construir(int k, int l, int r, int[] datos) {
        desde[k] = l;
        hasta[k] = r;
        if (l == r) {
            valor[k] = datos[l];
            hoja[l] = k;
            return;
        }
        int m = (l + r) / 2;
        construir(2 * k, l, m, datos);
        construir(2 * k + 1, m + 1, r, datos);
        valor[k] = juntar.applyAsInt(valor[2 * k], valor[2 * k + 1]);
    }

    // --- Consultar y cambiar ---

    /**
     * Devuelve la respuesta del rango de i a j (los dos incluidos): baja desde
     * la raíz y junta los nodos que caben completos en el rango. O(log n).
     *
     * @param i el principio del rango
     * @param j el final del rango
     * @return la suma, el máximo... de las posiciones i a j
     * @throws IndexOutOfBoundsException si el rango se sale del arreglo o i &gt; j
     */
    public int consultar(int i, int j) {
        verificarRango(i, j);
        return consultar(1, i, j);
    }

    private int consultar(int k, int i, int j) {
        if (j < desde[k] || hasta[k] < i) {
            return neutro; // el nodo no toca el rango
        }
        if (i <= desde[k] && hasta[k] <= j) {
            return valor[k]; // el nodo cabe completo: no hace falta bajar más
        }
        return juntar.applyAsInt(consultar(2 * k, i, j), consultar(2 * k + 1, i, j));
    }

    /**
     * Devuelve los nodos que se juntan para responder por el rango de i a j:
     * los que caben completos en el rango y cuyo padre no cabe. Son O(log n).
     *
     * @param i el principio del rango
     * @param j el final del rango
     * @return los nodos, de izquierda a derecha
     * @throws IndexOutOfBoundsException si el rango se sale del arreglo o i &gt; j
     */
    public Arreglo<Integer> nodosDeConsulta(int i, int j) {
        verificarRango(i, j);
        Arreglo<Integer> nodos = new Arreglo<>();
        cubrir(1, i, j, nodos);
        return nodos;
    }

    private void cubrir(int k, int i, int j, Arreglo<Integer> nodos) {
        if (j < desde[k] || hasta[k] < i) {
            return;
        }
        if (i <= desde[k] && hasta[k] <= j) {
            nodos.agregar(k);
            return;
        }
        cubrir(2 * k, i, j, nodos);
        cubrir(2 * k + 1, i, j, nodos);
    }

    /**
     * Cambia el valor de una posición: cambia su hoja y recalcula los nodos
     * de su camino hasta la raíz (cada uno con lo de sus dos hijos). O(log n).
     *
     * @param i     la posición
     * @param nuevo el valor nuevo
     * @throws IndexOutOfBoundsException si la posición se sale del arreglo
     */
    public void asignar(int i, int nuevo) {
        verificarRango(i, i);
        int k = hoja[i];
        valor[k] = nuevo;
        for (k = k / 2; k >= 1; k = k / 2) {
            valor[k] = juntar.applyAsInt(valor[2 * k], valor[2 * k + 1]);
        }
    }

    /**
     * Devuelve el valor de una posición (el de su hoja). O(1).
     *
     * @param i la posición
     * @return su valor
     * @throws IndexOutOfBoundsException si la posición se sale del arreglo
     */
    public int obtener(int i) {
        verificarRango(i, i);
        return valor[hoja[i]];
    }

    /**
     * Devuelve los nodos del camino de la raíz a la hoja de una posición: los
     * que se recalculan al cambiarla.
     *
     * @param i la posición
     * @return los nodos, desde la raíz hasta la hoja
     * @throws IndexOutOfBoundsException si la posición se sale del arreglo
     */
    public Arreglo<Integer> caminoDe(int i) {
        verificarRango(i, i);
        Arreglo<Integer> camino = new Arreglo<>();
        int k = 1;
        camino.agregar(k);
        while (desde[k] != hasta[k]) {
            k = i <= hasta[2 * k] ? 2 * k : 2 * k + 1;
            camino.agregar(k);
        }
        return camino;
    }

    /**
     * Busca la primera posición desde i cuyo valor cumpla una condición, sin
     * revisar una por una: si la respuesta de un nodo no la cumple, ningún
     * valor de su rango la cumple y se salta entero. Por eso la condición
     * tiene que ir de acuerdo con la operación: con máximos, «es al menos x»;
     * con mínimos, «es a lo más x». O(log n) en la práctica.
     *
     * @param i     desde dónde se busca
     * @param sirve la condición
     * @return la primera posición desde i que la cumple, o -1 si ninguna
     * @throws IndexOutOfBoundsException si i se sale del arreglo
     */
    public int primeroDesde(int i, IntPredicate sirve) {
        verificarRango(i, i);
        return primeroDesde(1, i, sirve);
    }

    private int primeroDesde(int k, int i, IntPredicate sirve) {
        if (hasta[k] < i || !sirve.test(valor[k])) {
            return -1; // todo el rango queda antes de i, o ningún valor del rango sirve
        }
        if (desde[k] == hasta[k]) {
            return desde[k];
        }
        int izquierda = primeroDesde(2 * k, i, sirve);
        return izquierda != -1 ? izquierda : primeroDesde(2 * k + 1, i, sirve);
    }

    // --- Para recorrer el árbol y dibujarlo ---

    /**
     * Devuelve cuántas posiciones tiene el arreglo.
     *
     * @return cuántas posiciones tiene el arreglo
     */
    public int longitud() {
        return n;
    }

    /**
     * Devuelve el número de la raíz en el arreglo del árbol.
     *
     * @return 1
     */
    public int raiz() {
        return 1;
    }

    /**
     * Indica si un nodo es una hoja (cubre una sola posición).
     *
     * @param k el número del nodo
     * @return true si no tiene hijos
     */
    public boolean esHoja(int k) {
        return desde[k] == hasta[k];
    }

    /**
     * Devuelve la respuesta que guarda un nodo: la de su rango.
     *
     * @param k el número del nodo
     * @return su valor
     */
    public int valorDe(int k) {
        return valor[k];
    }

    /**
     * Devuelve dónde empieza el rango que cubre un nodo.
     *
     * @param k el número del nodo
     * @return la primera posición de su rango
     */
    public int desdeDe(int k) {
        return desde[k];
    }

    /**
     * Devuelve dónde termina el rango que cubre un nodo.
     *
     * @param k el número del nodo
     * @return la última posición de su rango
     */
    public int hastaDe(int k) {
        return hasta[k];
    }

    /**
     * Devuelve la altura del árbol: cuántos niveles tiene, contando las hojas.
     *
     * @return la altura (1 si el arreglo tiene una sola posición)
     */
    public int altura() {
        int h = 1;
        for (int k = 1; !esHoja(k); k = 2 * k) {
            h++;
        }
        // La rama de la izquierda es la más larga: el medio se redondea hacia abajo
        return h;
    }

    private void verificarRango(int i, int j) {
        if (i < 0 || j >= n || i > j) {
            throw new IndexOutOfBoundsException("Rango inválido: " + i + " a " + j + " (el arreglo tiene " + n + ")");
        }
    }
}
