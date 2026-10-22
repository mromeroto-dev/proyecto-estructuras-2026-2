package estructuras.datos;

/**
 * Matriz dinámica: una tabla de filas x columnas a la que se le pueden
 * agregar filas. Sirve para el mapa de asientos del avión.
 *
 * PENDIENTE DE IMPLEMENTAR (módulo de asientos).
 * Idea: un Arreglo de filas, donde cada fila es a su vez un Arreglo:
 * {@code Arreglo<Arreglo<T>>}. Así la matriz crece igual que el arreglo de clase.
 */
public class Matriz<T> {

    private final int columnas;

    /** Crea una matriz vacía (sin filas) con el número de columnas dado. */
    public Matriz(int columnas) {
        this.columnas = columnas;
    }

    /** Agrega una fila al final, con todas sus casillas en null. */
    public void agregarFila() {
        throw new UnsupportedOperationException("Matriz.agregarFila");
    }

    /** Borra la última fila. Error si no hay filas. */
    public void borrarFila() {
        throw new UnsupportedOperationException("Matriz.borrarFila");
    }

    public T obtener(int fila, int columna) {
        throw new UnsupportedOperationException("Matriz.obtener");
    }

    public void asignar(int fila, int columna, T d) {
        throw new UnsupportedOperationException("Matriz.asignar");
    }

    public int filas() {
        throw new UnsupportedOperationException("Matriz.filas");
    }

    public int columnas() {
        return columnas;
    }
}
