package estructuras.modelo;

/**
 * Un asiento del avión, identificado por fila y columna (por ejemplo "12C").
 */
public class Asiento {

    private final int fila;    // empieza en 0; se muestra como fila + 1
    private final int columna; // empieza en 0; se muestra como letra (A, B, C...)
    private final Clase clase;
    private Pasajero ocupante; // null si está libre

    public Asiento(int fila, int columna, Clase clase) {
        this.fila = fila;
        this.columna = columna;
        this.clase = clase;
    }

    /** Código visible del asiento, por ejemplo "12C". */
    public String codigo() {
        return (fila + 1) + String.valueOf((char) ('A' + columna));
    }

    public boolean estaLibre() {
        return ocupante == null;
    }

    public int getFila() {
        return fila;
    }

    public int getColumna() {
        return columna;
    }

    public Clase getClase() {
        return clase;
    }

    public Pasajero getOcupante() {
        return ocupante;
    }

    public void setOcupante(Pasajero ocupante) {
        this.ocupante = ocupante;
    }

    @Override
    public String toString() {
        return codigo();
    }
}
