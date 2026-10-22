package estructuras.datos;

/**
 * Arreglo dinámico: crece y se encoge según la cantidad de elementos.
 *
 * Traducción a Java del Arreglo visto en clase: cuando se llena, crece
 * multiplicando su tamaño por la razón áurea; cuando queda muy vacío,
 * se encoge para no desperdiciar memoria.
 *
 * @param <T> el tipo de los elementos que guarda
 */
public class Arreglo<T> {

    private static final double AUREO = 1.618;
    private static final int TAMANO_INICIAL = 10;

    private T[] datos;
    private int n;      // cantidad de elementos guardados
    private int tamano; // capacidad del arreglo interno

    /** Crea un arreglo vacío con capacidad inicial para 10 elementos. */
    @SuppressWarnings("unchecked")
    public Arreglo() {
        n = 0;
        tamano = TAMANO_INICIAL;
        datos = (T[]) new Object[tamano];
    }

    /**
     * Agrega un elemento al final. Si el arreglo está lleno, crece.
     *
     * @param d el elemento que se agrega
     */
    public void agregar(T d) {
        if (n == tamano) {
            redimensionar((int) (tamano * AUREO));
        }
        datos[n] = d;
        n++;
    }

    /**
     * Borra el último elemento. Si el arreglo queda muy vacío, se encoge.
     *
     * @throws IllegalStateException si el arreglo está vacío
     */
    public void borrar() {
        if (n == 0) {
            throw new IllegalStateException("El arreglo está vacío");
        }
        // No se baja de TAMANO_INICIAL: con un tamaño de 0 o 1 el arreglo
        // ya no podría volver a crecer, porque (int)(1 * 1.618) = 1
        if (tamano > TAMANO_INICIAL && n * AUREO * AUREO < tamano) {
            redimensionar(Math.max((int) (n * AUREO), TAMANO_INICIAL));
        }
        n--;
        datos[n] = null; // suelta la referencia para el recolector de basura
    }

    /**
     * Devuelve el elemento en la posición i.
     *
     * @param i la posición, desde 0
     * @return el elemento en esa posición
     * @throws IndexOutOfBoundsException si i no está entre 0 y longitud() - 1
     */
    public T obtener(int i) {
        verificarIndice(i);
        return datos[i];
    }

    /**
     * Reemplaza el elemento en la posición i. (No estaba en la versión de clase.)
     *
     * @param i la posición, desde 0
     * @param d el nuevo elemento
     * @throws IndexOutOfBoundsException si i no está entre 0 y longitud() - 1
     */
    public void asignar(int i, T d) {
        verificarIndice(i);
        datos[i] = d;
    }

    /**
     * Devuelve la cantidad de elementos guardados.
     *
     * @return la cantidad de elementos guardados
     */
    public int longitud() {
        return n;
    }

    /**
     * Devuelve true si no hay elementos.
     *
     * @return true si no hay elementos
     */
    public boolean esVacio() {
        return n == 0;
    }

    @SuppressWarnings("unchecked")
    private void redimensionar(int nuevoTamano) {
        T[] nuevos = (T[]) new Object[nuevoTamano];
        for (int i = 0; i < n; i++) {
            nuevos[i] = datos[i];
        }
        datos = nuevos;
        tamano = nuevoTamano;
    }

    private void verificarIndice(int i) {
        if (i < 0 || i >= n) {
            throw new IndexOutOfBoundsException("Índice " + i + " fuera de rango (longitud " + n + ")");
        }
    }
}
