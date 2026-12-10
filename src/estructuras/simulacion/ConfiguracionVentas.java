package estructuras.simulacion;

import estructuras.modelo.Grupo;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;

/**
 * Cuánto del avión puede ser de cada clase y qué tanto se venden los
 * tiquetes, para ajustarlo en Configuración (aplica enseguida: en Asientos se
 * ve el cambio). Con los valores por defecto, hasta un tercio de las filas
 * puede ser de lujo y hasta un quinto de asistencia; al precio de referencia
 * se vende el 85 % de una zona, y cada vez que el precio
 * sube la mitad de la referencia se vende un 45 % menos (ver Economia.demanda).
 * El peso de la hora de salida está en ConfiguracionPista.
 */
public class ConfiguracionVentas {

    /** Hasta qué porcentaje de las filas puede ser de lujo, por defecto (un tercio). */
    public static final int TOPE_LUJO = 33;
    /** Hasta qué porcentaje de las filas puede ser de asistencia, por defecto (un quinto). */
    public static final int TOPE_ASISTENCIA = 20;
    /** Lo menos que se puede vender al precio de referencia, en porcentaje. */
    public static final int A_REFERENCIA_MINIMA = 10;
    /** Lo más que puede caer la venta cada vez que el precio sube la mitad, en puntos. */
    public static final int CAIDA_MAXIMA = 75;

    private int topeLujo;
    private int topeAsistencia;
    private int alReferencia;
    private int caidaPorMitad;

    /** Crea la configuración con los valores por defecto. */
    public ConfiguracionVentas() {
        restaurar();
    }

    /** Vuelve a los valores por defecto (los topes de aquí y los de Economia: VENTA_A_REFERENCIA y CAIDA_POR_MITAD). */
    public final void restaurar() {
        topeLujo = TOPE_LUJO;
        topeAsistencia = TOPE_ASISTENCIA;
        alReferencia = Economia.VENTA_A_REFERENCIA;
        caidaPorMitad = Economia.CAIDA_POR_MITAD;
    }

    /**
     * Cambia hasta qué porcentaje de las filas puede ser de lujo.
     *
     * @param porcentaje de 0 (ninguna) a 100 (todo el avión)
     * @return el que quedó
     */
    public int cambiarTopeLujo(int porcentaje) {
        topeLujo = Math.max(0, Math.min(100, porcentaje));
        return topeLujo;
    }

    /**
     * Cambia hasta qué porcentaje de las filas puede ser de asistencia.
     *
     * @param porcentaje de 0 (ninguna) a 100 (todo el avión)
     * @return el que quedó
     */
    public int cambiarTopeAsistencia(int porcentaje) {
        topeAsistencia = Math.max(0, Math.min(100, porcentaje));
        return topeAsistencia;
    }

    /**
     * Devuelve cuántas filas de una clase le caben como mucho a un avión: de
     * económica, todas las suyas; de lujo y de asistencia, hasta su tope (en el
     * jet privado, todas pueden ser de lujo).
     *
     * @param modelo el avión
     * @param zona   la clase
     * @return sus filas, como máximo
     */
    public int filasMaximas(ModeloAvion modelo, Grupo zona) {
        if (modelo.privado() && zona == Grupo.LUJO) {
            return modelo.filas(); // el jet privado puede ir todo de lujo
        }
        return switch (zona) {
            case LUJO -> (int) Math.round(modelo.filas() * topeLujo / 100.0);
            case ASISTENCIA -> (int) Math.round(modelo.filas() * topeAsistencia / 100.0);
            case ECONOMICA -> modelo.filas();
        };
    }

    /**
     * Cambia el porcentaje de una zona que se vende al precio de referencia.
     *
     * @param porcentaje de A_REFERENCIA_MINIMA a 100
     * @return el que quedó
     */
    public int cambiarAlReferencia(int porcentaje) {
        alReferencia = Math.max(A_REFERENCIA_MINIMA, Math.min(100, porcentaje));
        return alReferencia;
    }

    /**
     * Cambia cuánto cae la venta cada vez que el precio sube la mitad de la
     * referencia (con 0, el precio no importa).
     *
     * @param puntos de 0 a CAIDA_MAXIMA
     * @return los que quedaron
     */
    public int cambiarCaidaPorMitad(int puntos) {
        caidaPorMitad = Math.max(0, Math.min(CAIDA_MAXIMA, puntos));
        return caidaPorMitad;
    }

    /**
     * Devuelve hasta qué porcentaje de las filas puede ser de lujo.
     *
     * @return de 0 a 100
     */
    public int getTopeLujo() {
        return topeLujo;
    }

    /**
     * Devuelve hasta qué porcentaje de las filas puede ser de asistencia.
     *
     * @return de 0 a 100
     */
    public int getTopeAsistencia() {
        return topeAsistencia;
    }

    /**
     * Devuelve el porcentaje de una zona que se vende al precio de referencia.
     *
     * @return de A_REFERENCIA_MINIMA a 100
     */
    public int getAlReferencia() {
        return alReferencia;
    }

    /**
     * Devuelve cuánto cae la venta cada vez que el precio sube la mitad de la referencia.
     *
     * @return en puntos porcentuales
     */
    public int getCaidaPorMitad() {
        return caidaPorMitad;
    }
}
