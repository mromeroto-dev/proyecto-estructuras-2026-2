package estructuras.simulacion;

import estructuras.datos.Matriz;
import estructuras.modelo.Asiento;
import estructuras.modelo.Clase;

/**
 * Módulo 1: asientos. Estructura principal: arreglo dinámico (una Matriz).
 *
 * Basado en la parte de asientos de Hanna Mesa: se elige un modelo de avión,
 * con eso se arma el mapa de asientos (filas x columnas, con un pasillo cada
 * tres asientos), se le pueden agregar o quitar filas y se calcula el valor
 * de vender todos los tiquetes a un precio dado.
 */
public class ModuloAsientos {

    /**
     * Un modelo de avión y la distribución de sus asientos.
     *
     * @param nombre   el nombre comercial, por ejemplo "Airbus A320neo"
     * @param filas    cuántas filas de asientos tiene
     * @param columnas cuántos asientos hay por fila
     */
    public record ModeloAvion(String nombre, int filas, int columnas) {
    }

    /** Los modelos que se pueden elegir. */
    public static final ModeloAvion[] MODELOS = {
        new ModeloAvion("Boeing 737-800", 27, 6),
        new ModeloAvion("Airbus A320neo", 30, 6),
        new ModeloAvion("Boeing 787-9 Dreamliner", 49, 6),
        new ModeloAvion("Airbus A350-900", 35, 9),
        new ModeloAvion("Boeing 777-300ER", 38, 9)
    };

    /** Cada cuántos asientos hay un pasillo. */
    public static final int ASIENTOS_POR_BLOQUE = 3;

    private ModeloAvion modelo;    // null hasta que se elija uno
    private Matriz<Asiento> mapa;  // null hasta que se elija un modelo
    private Double precioTiquete;  // null hasta que se calcule una venta

    /** Crea el módulo sin ningún avión elegido. */
    public ModuloAsientos() {
    }

    /**
     * Elige un modelo de avión y arma su mapa de asientos desde cero.
     *
     * @param m el modelo elegido
     */
    public void elegirModelo(ModeloAvion m) {
        modelo = m;
        mapa = new Matriz<>(m.columnas());
        precioTiquete = null;
        for (int i = 0; i < m.filas(); i++) {
            agregarFila();
        }
    }

    /**
     * Agrega una fila de asientos libres al final del avión.
     *
     * @throws IllegalStateException si todavía no se ha elegido un modelo
     */
    public void agregarFila() {
        verificarModelo();
        mapa.agregarFila();
        int fila = mapa.filas() - 1;
        for (int j = 0; j < mapa.columnas(); j++) {
            mapa.asignar(fila, j, new Asiento(fila, j, Clase.ECONOMICA));
        }
    }

    /**
     * Quita la última fila de asientos.
     *
     * @throws IllegalStateException si no se ha elegido un modelo o el avión ya no tiene filas
     */
    public void borrarFila() {
        verificarModelo();
        if (mapa.filas() == 0) {
            throw new IllegalStateException("El avión ya no tiene filas para borrar");
        }
        mapa.borrarFila();
    }

    /**
     * Calcula cuánto se recibe si se venden todos los asientos al precio dado,
     * y guarda ese precio para mostrarlo.
     *
     * @param precio el precio de cada tiquete
     * @return el valor total (capacidad x precio)
     * @throws IllegalStateException    si todavía no se ha elegido un modelo
     * @throws IllegalArgumentException si el precio es negativo
     */
    public double calcularVenta(double precio) {
        verificarModelo();
        if (precio < 0) {
            throw new IllegalArgumentException("Valor inválido: el precio no puede ser negativo");
        }
        precioTiquete = precio;
        return valorVenta();
    }

    /**
     * Indica si después de este asiento hay un pasillo (uno cada tres asientos, nunca al final).
     *
     * @param columna  la columna del asiento, desde 0
     * @param columnas cuántos asientos tiene la fila
     * @return true si después de esa columna va un pasillo
     */
    public static boolean hayPasilloDespues(int columna, int columnas) {
        return (columna + 1) % ASIENTOS_POR_BLOQUE == 0 && columna < columnas - 1;
    }

    /**
     * Devuelve true si ya se eligió un modelo de avión.
     *
     * @return true si ya se eligió un modelo de avión
     */
    public boolean hayModelo() {
        return modelo != null;
    }

    /**
     * Devuelve el modelo elegido, o null si todavía no hay.
     *
     * @return el modelo elegido, o null si todavía no hay
     */
    public ModeloAvion getModelo() {
        return modelo;
    }

    /**
     * Devuelve cuántas filas tiene ahora el avión (0 si no hay modelo).
     *
     * @return cuántas filas tiene ahora el avión (0 si no hay modelo)
     */
    public int filas() {
        return mapa == null ? 0 : mapa.filas();
    }

    /**
     * Devuelve cuántos asientos hay por fila (0 si no hay modelo).
     *
     * @return cuántos asientos hay por fila (0 si no hay modelo)
     */
    public int columnas() {
        return mapa == null ? 0 : mapa.columnas();
    }

    /**
     * Devuelve el total de asientos del avión (filas x columnas).
     *
     * @return el total de asientos del avión (filas x columnas)
     */
    public int capacidad() {
        return filas() * columnas();
    }

    /**
     * Devuelve un asiento del mapa.
     *
     * @param fila    la fila, desde 0
     * @param columna la columna, desde 0
     * @return el asiento
     * @throws IllegalStateException     si todavía no se ha elegido un modelo
     * @throws IndexOutOfBoundsException si el asiento no existe
     */
    public Asiento obtenerAsiento(int fila, int columna) {
        verificarModelo();
        return mapa.obtener(fila, columna);
    }

    /**
     * Devuelve el último precio por tiquete calculado, o null si aún no se ha calculado una venta.
     *
     * @return el último precio por tiquete calculado, o null si aún no se ha calculado una venta
     */
    public Double getPrecioTiquete() {
        return precioTiquete;
    }

    /**
     * Devuelve el valor de vender todos los asientos actuales al último precio (0 si no hay precio).
     *
     * @return el valor de vender todos los asientos actuales al último precio (0 si no hay precio)
     */
    public double valorVenta() {
        return precioTiquete == null ? 0 : capacidad() * precioTiquete;
    }

    private void verificarModelo() {
        if (mapa == null) {
            throw new IllegalStateException("Primero elige un modelo de avión");
        }
    }
}
