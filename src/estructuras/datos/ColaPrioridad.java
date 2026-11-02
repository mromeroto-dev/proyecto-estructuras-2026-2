package estructuras.datos;

/**
 * Cola con prioridad por niveles: una Cola por cada nivel de prioridad.
 *
 * Las prioridades van de 1 a la cantidad de niveles, y un número MENOR
 * significa MAYOR prioridad (1 sale antes que 3). Con la misma prioridad se
 * respeta el orden de llegada, porque cada nivel es una cola normal.
 *
 * Costos, con n elementos y k niveles:
 * - encolar: O(1), entra al final de la cola de su nivel.
 * - desencolar y frente: O(k), se busca la primera cola que no esté vacía.
 *   Como k es fijo (en el abordaje, 3), en la práctica es O(1).
 * - obtener(i): O(n), recorre las colas en orden. Solo sirve para dibujar.
 *
 * Funciona porque las prioridades son pocas y se conocen de antemano. Para
 * prioridades cualesquiera (por ejemplo, millas acumuladas) haría falta una
 * lista ordenada o un montículo.
 *
 * @param <T> el tipo de los elementos que guarda
 */
public class ColaPrioridad<T> {

    private final Arreglo<Cola<T>> niveles = new Arreglo<>(); // niveles.obtener(p - 1) es la cola de prioridad p
    private int n;                                             // cantidad de elementos entre todos los niveles

    /**
     * Crea una cola vacía con prioridades de 1 a cantidadNiveles.
     *
     * @param cantidadNiveles cuántos niveles de prioridad hay
     * @throws IllegalArgumentException si cantidadNiveles es menor que 1
     */
    public ColaPrioridad(int cantidadNiveles) {
        if (cantidadNiveles < 1) {
            throw new IllegalArgumentException("Debe haber al menos un nivel de prioridad");
        }
        for (int i = 0; i < cantidadNiveles; i++) {
            niveles.agregar(new Cola<>());
        }
    }

    /**
     * Agrega d al final de la cola de su prioridad.
     *
     * @param d         el elemento que se encola
     * @param prioridad su prioridad, de 1 (la más alta) a la cantidad de niveles
     * @throws IllegalArgumentException si la prioridad no está entre 1 y la cantidad de niveles
     */
    public void encolar(T d, int prioridad) {
        if (prioridad < 1 || prioridad > niveles.longitud()) {
            throw new IllegalArgumentException("Prioridad " + prioridad + " fuera de rango: va de 1 a " + niveles.longitud());
        }
        niveles.obtener(prioridad - 1).encolar(d);
        n++;
    }

    /**
     * Quita y devuelve el de mayor prioridad (entre iguales, el que llegó primero).
     *
     * @return el elemento que estaba al frente
     * @throws IllegalStateException si la cola está vacía
     */
    public T desencolar() {
        T d = primerNivelConElementos().desencolar();
        n--;
        return d;
    }

    /**
     * Devuelve el de mayor prioridad sin quitarlo.
     *
     * @return el elemento del frente
     * @throws IllegalStateException si la cola está vacía
     */
    public T frente() {
        return primerNivelConElementos().frente();
    }

    /**
     * Devuelve el elemento i en el orden en que van a salir, sin quitarlo
     * (i = 0 es el frente). Sirve para dibujar la cola.
     *
     * @param i la posición, desde el frente
     * @return el elemento en esa posición
     * @throws IndexOutOfBoundsException si la posición i no existe
     */
    public T obtener(int i) {
        if (i < 0 || i >= n) {
            throw new IndexOutOfBoundsException("Índice " + i + " fuera de rango");
        }
        // Se salta niveles completos hasta llegar al que tiene la posición i
        int nivel = 0;
        while (i >= niveles.obtener(nivel).longitud()) {
            i -= niveles.obtener(nivel).longitud();
            nivel++;
        }
        return niveles.obtener(nivel).obtener(i);
    }

    /**
     * Devuelve cuántos elementos esperan en un nivel de prioridad.
     *
     * @param prioridad el nivel, de 1 a la cantidad de niveles
     * @return cuántos elementos tienen esa prioridad
     */
    public int longitud(int prioridad) {
        return niveles.obtener(prioridad - 1).longitud();
    }

    /**
     * Devuelve true si la cola no tiene elementos.
     *
     * @return true si la cola no tiene elementos
     */
    public boolean esVacia() {
        return n == 0;
    }

    /**
     * Devuelve la cantidad de elementos, entre todos los niveles.
     *
     * @return la cantidad de elementos, entre todos los niveles
     */
    public int longitud() {
        return n;
    }

    /** La cola del nivel de mayor prioridad que tiene elementos. */
    private Cola<T> primerNivelConElementos() {
        if (esVacia()) {
            throw new IllegalStateException("La cola está vacía");
        }
        int nivel = 0;
        while (niveles.obtener(nivel).esVacia()) {
            nivel++;
        }
        return niveles.obtener(nivel);
    }
}
