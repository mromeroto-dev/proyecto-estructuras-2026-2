package estructuras.modelo;

/**
 * Un asiento del avión, identificado por fila y columna (por ejemplo "12C").
 */
public class Asiento {

    private final int fila;    // empieza en 0; se muestra como fila + 1
    private final int columna; // empieza en 0; se muestra como letra (A, B, C...)
    private final Clase clase;
    private Pasajero ocupante; // null si está libre

    /**
     * Crea un asiento libre.
     *
     * @param fila    la fila, desde 0
     * @param columna la columna, desde 0 (0 = A, 1 = B...)
     * @param clase   la clase a la que pertenece el asiento
     */
    public Asiento(int fila, int columna, Clase clase) {
        this.fila = fila;
        this.columna = columna;
        this.clase = clase;
    }

    /**
     * Devuelve el código visible del asiento, por ejemplo "12C".
     *
     * @return el código visible del asiento, por ejemplo "12C"
     */
    public String codigo() {
        return (fila + 1) + String.valueOf((char) ('A' + columna));
    }

    /**
     * Devuelve true si nadie ocupa el asiento.
     *
     * @return true si nadie ocupa el asiento
     */
    public boolean estaLibre() {
        return ocupante == null;
    }

    /**
     * Devuelve la fila, desde 0.
     *
     * @return la fila, desde 0
     */
    public int getFila() {
        return fila;
    }

    /**
     * Devuelve la columna, desde 0.
     *
     * @return la columna, desde 0
     */
    public int getColumna() {
        return columna;
    }

    /**
     * Devuelve la clase del asiento.
     *
     * @return la clase del asiento
     */
    public Clase getClase() {
        return clase;
    }

    /**
     * Devuelve el pasajero que ocupa el asiento, o null si está libre.
     *
     * @return el pasajero que ocupa el asiento, o null si está libre
     */
    public Pasajero getOcupante() {
        return ocupante;
    }

    /**
     * Cambia el ocupante del asiento.
     *
     * @param ocupante el pasajero que se sienta (null para liberar el asiento)
     */
    public void setOcupante(Pasajero ocupante) {
        this.ocupante = ocupante;
    }

    /**
     * Devuelve el código del asiento, por ejemplo "12C".
     *
     * @return el código del asiento, por ejemplo "12C"
     */
    @Override
    public String toString() {
        return codigo();
    }
}
