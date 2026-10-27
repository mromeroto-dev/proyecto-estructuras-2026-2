package estructuras.simulacion;

/**
 * Probabilidades (en porcentaje) de cada grupo de abordaje, que usa
 * ModuloAbordaje al llenar el avión. Se pueden cambiar mientras la
 * simulación corre: aplican la próxima vez que se llene el avión.
 *
 * Los tres grupos siempre suman 100 %. Al cambiar asistencia o lujo,
 * económica se queda con el resto; al cambiar económica, se ajusta lujo
 * (y asistencia, si lujo ya no alcanza). Como en ConfiguracionMigracion,
 * los métodos cambiar... devuelven el valor que quedó.
 */
public class ConfiguracionAbordaje {

    /** Por defecto: probabilidad de necesitar asistencia. */
    public static final int ASISTENCIA = 10;
    /** Por defecto: probabilidad de ir en clase de lujo. */
    public static final int LUJO = 20;
    /** Por defecto: probabilidad de ir en clase económica. */
    public static final int ECONOMICA = 70;

    private int probAsistencia;
    private int probLujo;
    private int probEconomica;   // siempre 100 - asistencia - lujo

    /** Crea una configuración con los valores por defecto. */
    public ConfiguracionAbordaje() {
        restaurar();
    }

    /** Vuelve a los valores por defecto. */
    public void restaurar() {
        probAsistencia = ASISTENCIA;
        probLujo = LUJO;
        probEconomica = ECONOMICA;
    }

    /**
     * Cambia la probabilidad de necesitar asistencia; económica se queda con el resto.
     *
     * @param v el porcentaje que se quiere
     * @return el porcentaje que quedó (no puede pasar de 100 menos lujo)
     */
    public int cambiarProbAsistencia(int v) {
        probAsistencia = limitar(v, 0, 100 - probLujo);
        probEconomica = 100 - probAsistencia - probLujo;
        return probAsistencia;
    }

    /**
     * Cambia la probabilidad de clase de lujo; económica se queda con el resto.
     *
     * @param v el porcentaje que se quiere
     * @return el porcentaje que quedó (no puede pasar de 100 menos asistencia)
     */
    public int cambiarProbLujo(int v) {
        probLujo = limitar(v, 0, 100 - probAsistencia);
        probEconomica = 100 - probAsistencia - probLujo;
        return probLujo;
    }

    /**
     * Cambia la probabilidad de clase económica. Lo que sobra (o falta) se
     * ajusta en lujo, y en asistencia solo si lujo ya no alcanza.
     *
     * @param v el porcentaje que se quiere
     * @return el porcentaje que quedó
     */
    public int cambiarProbEconomica(int v) {
        probEconomica = limitar(v, 0, 100);
        int resto = 100 - probEconomica;
        probAsistencia = Math.min(probAsistencia, resto);
        probLujo = resto - probAsistencia;
        return probEconomica;
    }

    /**
     * Devuelve la probabilidad de necesitar asistencia.
     *
     * @return la probabilidad de necesitar asistencia
     */
    public int getProbAsistencia() {
        return probAsistencia;
    }

    /**
     * Devuelve la probabilidad de ir en clase de lujo.
     *
     * @return la probabilidad de ir en clase de lujo
     */
    public int getProbLujo() {
        return probLujo;
    }

    /**
     * Devuelve la probabilidad de ir en clase económica.
     *
     * @return la probabilidad de ir en clase económica
     */
    public int getProbEconomica() {
        return probEconomica;
    }

    private static int limitar(int v, int minimo, int maximo) {
        return Math.max(minimo, Math.min(maximo, v));
    }
}
