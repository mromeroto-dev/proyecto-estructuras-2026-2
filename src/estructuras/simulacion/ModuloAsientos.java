package estructuras.simulacion;

import estructuras.datos.Matriz;
import estructuras.modelo.Asiento;
import estructuras.modelo.Clase;
import estructuras.modelo.Grupo;

/**
 * Módulo 1: asientos. Estructura principal: arreglo dinámico (una Matriz).
 *
 * Basado en la parte de asientos de Hanna Mesa: se elige un modelo de avión,
 * con eso se arma el mapa de asientos (filas x columnas, con un pasillo cada
 * tres asientos), se le pueden agregar o quitar filas y se calcula el valor
 * de vender todos los tiquetes a un precio dado.
 *
 * El avión se divide en zonas por rangos de filas: adelante las de clase de
 * lujo, luego las de quienes necesitan asistencia y el resto de económica.
 * Cada modelo trae sus rangos por defecto, y se pueden cambiar. Las filas
 * nuevas se agregan atrás, así que son de económica.
 */
public class ModuloAsientos {

    /**
     * Un modelo de avión y la distribución de sus asientos.
     *
     * @param nombre          el nombre comercial, por ejemplo "Airbus A320neo"
     * @param filas           cuántas filas de asientos tiene
     * @param columnas        cuántos asientos hay por fila
     * @param filasLujo       cuántas de las primeras filas son de clase de lujo, por defecto
     * @param filasAsistencia cuántas filas, después de las de lujo, son para quienes necesitan asistencia, por defecto
     */
    public record ModeloAvion(String nombre, int filas, int columnas, int filasLujo, int filasAsistencia) {
    }

    /** Los modelos que se pueden elegir. */
    public static final ModeloAvion[] MODELOS = {
        new ModeloAvion("Boeing 737-800", 27, 6, 3, 2),
        new ModeloAvion("Airbus A320neo", 30, 6, 4, 2),
        new ModeloAvion("Boeing 787-9 Dreamliner", 49, 6, 7, 3),
        new ModeloAvion("Airbus A350-900", 35, 9, 6, 2),
        new ModeloAvion("Boeing 777-300ER", 38, 9, 8, 3)
    };

    /** Cada cuántos asientos hay un pasillo. */
    public static final int ASIENTOS_POR_BLOQUE = 3;

    private ModeloAvion modelo;    // null hasta que se elija uno
    private Matriz<Asiento> mapa;  // null hasta que se elija un modelo
    private Double precioTiquete;  // null hasta que se calcule una venta
    private int filasLujo;         // las filas 0 .. filasLujo - 1
    private int filasAsistencia;   // las siguientes filasAsistencia filas; el resto es económica

    /** Crea el módulo sin ningún avión elegido. */
    public ModuloAsientos() {
    }

    /**
     * Elige un modelo de avión y arma su mapa de asientos desde cero, con las zonas por defecto del modelo.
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
        filasLujo = 0;
        filasAsistencia = 0;
        cambiarFilasLujo(m.filasLujo());
        cambiarFilasAsistencia(m.filasAsistencia());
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
     * Quita la última fila de asientos. Si ya no quedan filas de económica, la
     * fila que se quita es de asistencia (o de lujo), y esa zona se achica.
     *
     * @throws IllegalStateException si no se ha elegido un modelo o el avión ya no tiene filas
     */
    public void borrarFila() {
        verificarModelo();
        if (mapa.filas() == 0) {
            throw new IllegalStateException("El avión ya no tiene filas para borrar");
        }
        mapa.borrarFila();
        filasAsistencia = Math.min(filasAsistencia, mapa.filas() - filasLujo);
        if (filasAsistencia < 0) {
            filasAsistencia = 0;
            filasLujo = mapa.filas();
        }
    }

    /**
     * Cambia cuántas de las primeras filas son de clase de lujo, sin pasar
     * de las filas que no son de asistencia.
     *
     * @param v las filas que se quieren
     * @return las filas de lujo que quedaron
     * @throws IllegalStateException si todavía no se ha elegido un modelo
     */
    public int cambiarFilasLujo(int v) {
        verificarModelo();
        filasLujo = Math.max(0, Math.min(v, filas() - filasAsistencia));
        return filasLujo;
    }

    /**
     * Cambia cuántas filas, justo después de las de lujo, son para quienes
     * necesitan asistencia, sin pasar de las filas que no son de lujo.
     *
     * @param v las filas que se quieren
     * @return las filas de asistencia que quedaron
     * @throws IllegalStateException si todavía no se ha elegido un modelo
     */
    public int cambiarFilasAsistencia(int v) {
        verificarModelo();
        filasAsistencia = Math.max(0, Math.min(v, filas() - filasLujo));
        return filasAsistencia;
    }

    /**
     * Devuelve la zona de una fila: lujo, asistencia o económica.
     *
     * @param fila la fila, desde 0
     * @return el grupo de los asientos de esa fila
     */
    public Grupo zonaDe(int fila) {
        if (fila < filasLujo) {
            return Grupo.LUJO;
        }
        return fila < filasLujo + filasAsistencia ? Grupo.ASISTENCIA : Grupo.ECONOMICA;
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
     * Devuelve cuántas de las primeras filas son de clase de lujo.
     *
     * @return cuántas de las primeras filas son de clase de lujo
     */
    public int getFilasLujo() {
        return filasLujo;
    }

    /**
     * Devuelve cuántas filas, después de las de lujo, son para quienes necesitan asistencia.
     *
     * @return cuántas filas, después de las de lujo, son para quienes necesitan asistencia
     */
    public int getFilasAsistencia() {
        return filasAsistencia;
    }

    /**
     * Devuelve cuántas filas tiene una zona.
     *
     * @param zona la zona
     * @return cuántas filas son de esa zona
     */
    public int filasEn(Grupo zona) {
        return switch (zona) {
            case LUJO -> filasLujo;
            case ASISTENCIA -> filasAsistencia;
            case ECONOMICA -> filas() - filasLujo - filasAsistencia;
        };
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
