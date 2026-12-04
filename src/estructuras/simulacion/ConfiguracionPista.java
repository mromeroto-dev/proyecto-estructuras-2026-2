package estructuras.simulacion;

/**
 * La dificultad de la pista en cada jornada, para ajustarla en
 * Configuración: cuánto tráfico tienen las demás aerolíneas (y cuánto más en
 * las horas pico) y el pronóstico (con qué probabilidad llueve, entre qué
 * horas puede empezar, cuánto dura y cuántos vuelos se cancelan por él).
 * Aplica desde el próximo día de la pista (la próxima jornada o, en el modo
 * libre, «Nuevo día»). Además, cuánto pesan la hora de salida y el pronóstico
 * en la venta de tiquetes, que aplica enseguida.
 *
 * Las horas se guardan como franjas de media hora (ver ModuloPista.franjaDe).
 * Como en ConfiguracionMigracion, los métodos cambiar... ajustan el valor
 * para que tenga sentido y devuelven el que quedó.
 */
public class ConfiguracionPista {

    /** Cuántas jornadas tienen su propio día de pista. */
    public static final int JORNADAS = ConfiguracionHistoria.JORNADAS;
    /** El tráfico más alto que se puede pedir, en porcentaje del normal. */
    public static final int TRAFICO_MAXIMO = 150;
    /** Lo más que puede durar la lluvia, en franjas de media hora. */
    public static final int LLUVIA_MAXIMA = 12;
    /** Lo más que puede pesar la hora de salida en la venta, en porcentaje del normal. */
    public static final int EFECTO_HORA_MAXIMO = 300;
    /** Lo más que se puede vender de más por el pronóstico de lluvia, en porcentaje. */
    public static final int EFECTO_LLUVIA_MAXIMO = 60;
    /** Por defecto: cuánto más se vende en una hora pico con pronóstico de lluvia, en porcentaje. */
    public static final int EFECTO_LLUVIA = 12;
    /** Por defecto: cuántos vuelos de las demás aerolíneas se cancelan por el pronóstico, en porcentaje. */
    public static final int CANCELAN = 35;

    private final int[] trafico = new int[JORNADAS];
    private final int[] traficoPico = new int[JORNADAS];
    private final int[] lluvia = new int[JORNADAS];
    private final int[] lluviaDesde = new int[JORNADAS];
    private final int[] lluviaHasta = new int[JORNADAS];
    private final int[] lluviaFranjas = new int[JORNADAS];
    private int efectoHora;
    private int efectoLluvia;
    private int cancelan;

    /** Crea la configuración con los valores por defecto. */
    public ConfiguracionPista() {
        restaurar();
    }

    /**
     * Vuelve a los valores por defecto: cada jornada, más tráfico (del 75 al
     * 100 %) y, en las últimas, las horas pico llenas; la primera sin lluvia, y
     * de ahí en adelante con más probabilidad (del 40 al 70 %) y más larga.
     */
    public final void restaurar() {
        int[] t = {75, 80, 90, 95, 100};
        int[] pico = {100, 105, 110, 120, 130};
        int[] p = {0, 40, 50, 60, 70};
        int mediodia = ModuloPista.franjaDe(12, 0);
        int tarde = ModuloPista.franjaDe(16, 30);
        int[] desde = {mediodia, mediodia, mediodia, ModuloPista.franjaDe(9, 0), ModuloPista.franjaDe(6, 30)};
        int[] hasta = {tarde, tarde, tarde, ModuloPista.franjaDe(18, 0), ModuloPista.franjaDe(18, 0)};
        int[] largo = {3, 3, 3, 4, 4};
        for (int k = 0; k < JORNADAS; k++) {
            trafico[k] = t[k];
            traficoPico[k] = pico[k];
            lluvia[k] = p[k];
            lluviaDesde[k] = desde[k];
            lluviaHasta[k] = hasta[k];
            lluviaFranjas[k] = largo[k];
        }
        efectoHora = 100;
        efectoLluvia = EFECTO_LLUVIA;
        cancelan = CANCELAN;
    }

    // --- Cambiar ---

    /**
     * Cambia el tráfico de las demás aerolíneas (100 % es el de la tercera jornada por defecto).
     *
     * @param jornada    de 1 a JORNADAS
     * @param porcentaje de 0 a TRAFICO_MAXIMO
     * @return el que quedó
     */
    public int cambiarTrafico(int jornada, int porcentaje) {
        int k = indice(jornada);
        trafico[k] = limitar(porcentaje, 0, TRAFICO_MAXIMO);
        return trafico[k];
    }

    /**
     * Cambia cuánto más tráfico hay en las horas pico: por cuánto se multiplica el de las demás horas.
     *
     * @param jornada    de 1 a JORNADAS
     * @param porcentaje de 0 a TRAFICO_MAXIMO
     * @return el que quedó
     */
    public int cambiarTraficoPico(int jornada, int porcentaje) {
        int k = indice(jornada);
        traficoPico[k] = limitar(porcentaje, 0, TRAFICO_MAXIMO);
        return traficoPico[k];
    }

    /**
     * Cambia la probabilidad de que llueva (con 0 no hay pronóstico).
     *
     * @param jornada    de 1 a JORNADAS
     * @param porcentaje de 0 a 100
     * @return la que quedó
     */
    public int cambiarLluvia(int jornada, int porcentaje) {
        int k = indice(jornada);
        lluvia[k] = limitar(porcentaje, 0, 100);
        return lluvia[k];
    }

    /**
     * Cambia la primera franja en que puede empezar a llover (no pasa de la última).
     *
     * @param jornada de 1 a JORNADAS
     * @param franja  de 0 a la última en que puede empezar
     * @return la que quedó
     */
    public int cambiarLluviaDesde(int jornada, int franja) {
        int k = indice(jornada);
        lluviaDesde[k] = limitar(franja, 0, lluviaHasta[k]);
        return lluviaDesde[k];
    }

    /**
     * Cambia la última franja en que puede empezar a llover (no baja de la primera).
     *
     * @param jornada de 1 a JORNADAS
     * @param franja  de la primera a ModuloPista.FRANJAS − 1
     * @return la que quedó
     */
    public int cambiarLluviaHasta(int jornada, int franja) {
        int k = indice(jornada);
        lluviaHasta[k] = limitar(franja, lluviaDesde[k], ModuloPista.FRANJAS - 1);
        return lluviaHasta[k];
    }

    /**
     * Cambia cuánto dura la lluvia.
     *
     * @param jornada de 1 a JORNADAS
     * @param franjas de 1 a LLUVIA_MAXIMA franjas de media hora
     * @return las que quedaron
     */
    public int cambiarLluviaFranjas(int jornada, int franjas) {
        int k = indice(jornada);
        lluviaFranjas[k] = limitar(franjas, 1, LLUVIA_MAXIMA);
        return lluviaFranjas[k];
    }

    /**
     * Cambia cuánto pesa la hora de salida en la venta: con 100 % las horas pico
     * venden hasta un 15 % más; con 0 %, todas las horas venden igual; con 200 %, el doble de efecto.
     *
     * @param porcentaje de 0 a EFECTO_HORA_MAXIMO
     * @return el que quedó
     */
    public int cambiarEfectoHora(int porcentaje) {
        efectoHora = limitar(porcentaje, 0, EFECTO_HORA_MAXIMO);
        return efectoHora;
    }

    /**
     * Cambia cuánto más se vende en una hora pico con pronóstico de lluvia (en las demás horas, la mitad).
     *
     * @param porcentaje de 0 a EFECTO_LLUVIA_MAXIMO
     * @return el que quedó
     */
    public int cambiarEfectoLluvia(int porcentaje) {
        efectoLluvia = limitar(porcentaje, 0, EFECTO_LLUVIA_MAXIMO);
        return efectoLluvia;
    }

    /**
     * Cambia cuántos vuelos de las demás aerolíneas se cancelan por el pronóstico de lluvia.
     *
     * @param porcentaje de 0 a 100
     * @return el que quedó
     */
    public int cambiarCancelan(int porcentaje) {
        cancelan = limitar(porcentaje, 0, 100);
        return cancelan;
    }

    // --- Consultar ---

    /**
     * Devuelve el tráfico de las demás aerolíneas.
     *
     * @param jornada de 1 a JORNADAS
     * @return en porcentaje
     */
    public int getTrafico(int jornada) {
        return trafico[indice(jornada)];
    }

    /**
     * Devuelve por cuánto se multiplica el tráfico en las horas pico.
     *
     * @param jornada de 1 a JORNADAS
     * @return en porcentaje
     */
    public int getTraficoPico(int jornada) {
        return traficoPico[indice(jornada)];
    }

    /**
     * Devuelve la probabilidad de que llueva.
     *
     * @param jornada de 1 a JORNADAS
     * @return de 0 a 100
     */
    public int getLluvia(int jornada) {
        return lluvia[indice(jornada)];
    }

    /**
     * Devuelve la primera franja en que puede empezar a llover.
     *
     * @param jornada de 1 a JORNADAS
     * @return la franja
     */
    public int getLluviaDesde(int jornada) {
        return lluviaDesde[indice(jornada)];
    }

    /**
     * Devuelve la última franja en que puede empezar a llover.
     *
     * @param jornada de 1 a JORNADAS
     * @return la franja
     */
    public int getLluviaHasta(int jornada) {
        return lluviaHasta[indice(jornada)];
    }

    /**
     * Devuelve cuánto dura la lluvia.
     *
     * @param jornada de 1 a JORNADAS
     * @return en franjas de media hora
     */
    public int getLluviaFranjas(int jornada) {
        return lluviaFranjas[indice(jornada)];
    }

    /**
     * Devuelve cuánto pesa la hora de salida en la venta.
     *
     * @return en porcentaje (100 = lo normal)
     */
    public int getEfectoHora() {
        return efectoHora;
    }

    /**
     * Devuelve cuánto más se vende en una hora pico con pronóstico de lluvia (en las demás horas, la mitad).
     *
     * @return en porcentaje
     */
    public int getEfectoLluvia() {
        return efectoLluvia;
    }

    /**
     * Devuelve cuántos vuelos de las demás aerolíneas se cancelan por el pronóstico de lluvia.
     *
     * @return en porcentaje
     */
    public int getCancelan() {
        return cancelan;
    }

    private static int indice(int jornada) {
        return Math.max(1, Math.min(JORNADAS, jornada)) - 1;
    }

    private static int limitar(int v, int minimo, int maximo) {
        return Math.max(minimo, Math.min(maximo, v));
    }
}
