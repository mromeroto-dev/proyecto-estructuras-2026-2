package estructuras.datos;

/**
 * Matriz dinámica: una tabla de filas x columnas a la que se le pueden
 * agregar y quitar filas. Sirve para el mapa de asientos del avión.
 *
 * Por dentro es un Arreglo de filas, donde cada fila es a su vez un
 * Arreglo: {@code Arreglo<Arreglo<T>>}. Así la matriz crece y se encoge
 * igual que el arreglo dinámico de clase.
 *
 * @param <T> el tipo de los elementos de cada casilla
 */
public class Matriz<T> {

    private final Arreglo<Arreglo<T>> filas = new Arreglo<>();
    private final int columnas;

    /**
     * Crea una matriz vacía (sin filas).
     *
     * @param columnas cuántas casillas tiene cada fila
     * @throws IllegalArgumentException si columnas no es positivo
     */
    public Matriz(int columnas) {
        if (columnas <= 0) {
            throw new IllegalArgumentException("La matriz necesita al menos una columna");
        }
        this.columnas = columnas;
    }

    /** Agrega una fila al final, con todas sus casillas en null. */
    public void agregarFila() {
        Arreglo<T> fila = new Arreglo<>();
        for (int j = 0; j < columnas; j++) {
            fila.agregar(null);
        }
        filas.agregar(fila);
    }

    /**
     * Borra la última fila.
     *
     * @throws IllegalStateException si la matriz no tiene filas
     */
    public void borrarFila() {
        if (filas.esVacio()) {
            throw new IllegalStateException("La matriz no tiene filas");
        }
        filas.borrar();
    }

    /**
     * Devuelve el elemento de una casilla.
     *
     * @param fila    la fila, desde 0
     * @param columna la columna, desde 0
     * @return el elemento (null si la casilla está vacía)
     * @throws IndexOutOfBoundsException si la casilla no existe
     */
    public T obtener(int fila, int columna) {
        return filas.obtener(fila).obtener(columna);
    }

    /**
     * Pone un elemento en una casilla.
     *
     * @param fila    la fila, desde 0
     * @param columna la columna, desde 0
     * @param d       el elemento
     * @throws IndexOutOfBoundsException si la casilla no existe
     */
    public void asignar(int fila, int columna, T d) {
        filas.obtener(fila).asignar(columna, d);
    }

    /**
     * Devuelve cuántas filas tiene la matriz.
     *
     * @return la cantidad de filas
     */
    public int filas() {
        return filas.longitud();
    }

    /**
     * Devuelve cuántas columnas tiene cada fila.
     *
     * @return la cantidad de columnas
     */
    public int columnas() {
        return columnas;
    }
}
