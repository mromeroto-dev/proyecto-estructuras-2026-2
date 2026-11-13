package estructuras.simulacion;

/**
 * Qué tanto se venden los tiquetes, para ajustarlo en Configuración (aplica
 * enseguida: en Asientos se ve el cambio). Con los valores por defecto, al
 * precio de referencia se vende el 75 % de una zona, y cada vez que el precio
 * sube la mitad de la referencia se vende un 25 % menos (ver Economia.demanda).
 * El peso de la hora de salida está en ConfiguracionPista.
 */
public class ConfiguracionVentas {

    /** Lo menos que se puede vender al precio de referencia, en porcentaje. */
    public static final int A_REFERENCIA_MINIMA = 10;
    /** Lo más que puede caer la venta cada vez que el precio sube la mitad, en puntos. */
    public static final int CAIDA_MAXIMA = 75;

    private int alReferencia;
    private int caidaPorMitad;

    /** Crea la configuración con los valores por defecto. */
    public ConfiguracionVentas() {
        restaurar();
    }

    /** Vuelve a los valores por defecto (Economia.VENTA_A_REFERENCIA y Economia.CAIDA_POR_MITAD). */
    public final void restaurar() {
        alReferencia = Economia.VENTA_A_REFERENCIA;
        caidaPorMitad = Economia.CAIDA_POR_MITAD;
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
