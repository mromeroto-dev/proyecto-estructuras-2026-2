package estructuras.simulacion;

/**
 * La dificultad de la historia en cada ciclo (cada ciclo es una jornada, ver
 * Jornada), para ajustarla en Configuración. Aplica desde el próximo ciclo
 * que empiece. El primero es el tutorial, así que es el más suave:
 *
 * - La muestra de migración: qué porcentaje de los que compraron pasa por la
 *   ventanilla (del 4 % en el primero al 10 % en el último, por defecto), con
 *   un tope de pasajeros (de 6 a 14 por defecto) para que la fila no se haga
 *   eterna en los aviones grandes.
 * - El índice averiado: de cuántos destinos es la rama que se carga en mal
 *   orden (3 en el primero, hasta 9 en el último) y cuánto cobra el técnico
 *   por cada nivel de altura de más.
 * - Las rutas cerradas: cuántas rutas directas amanecen cerradas cada ciclo
 *   (de 1 a 4 por defecto), que obligan a volar por otro lado.
 *
 * Como en ConfiguracionMigracion, los métodos cambiar... ajustan el valor
 * para que tenga sentido y devuelven el que quedó.
 */
public class ConfiguracionHistoria {

    /** Cuántos ciclos (jornadas) tiene la historia. */
    public static final int JORNADAS = 5;
    /** El primer ciclo que empieza con el índice averiado. */
    public static final int PRIMERA_CON_INDICE = 1;
    /** La muestra más grande, en porcentaje de los que compraron. */
    public static final int MUESTRA_MAXIMA = 30;
    /** El tope más bajo que se puede poner a la muestra, en pasajeros. */
    public static final int TOPE_MINIMO = 3;
    /** El tope más alto que se puede poner a la muestra, en pasajeros. */
    public static final int TOPE_MAXIMO = 60;
    /** La rama averiada más pequeña que se puede pedir (el índice tiene 27 destinos). */
    public static final int RAMA_MINIMA = 3;
    /** La rama averiada más grande que se puede pedir. */
    public static final int RAMA_MAXIMA = 15;
    /** Lo más que puede cobrar el técnico por nivel, en pesos. */
    public static final int TECNICO_MAXIMO = 30_000_000;
    /** Cuántas rutas pueden amanecer cerradas en una jornada, como máximo. */
    public static final int RUTAS_CERRADAS_MAXIMO = 10;

    private final int[] muestra = new int[JORNADAS];
    private final int[] tope = new int[JORNADAS];
    private final int[] ramaMinima = new int[JORNADAS];
    private final int[] ramaMaxima = new int[JORNADAS];
    private final int[] tecnico = new int[JORNADAS];
    private final int[] rutasCerradas = new int[JORNADAS];

    /** Crea la configuración con los valores por defecto. */
    public ConfiguracionHistoria() {
        restaurar();
    }

    /** Vuelve a los valores por defecto. */
    public final void restaurar() {
        int[] m = {4, 5, 7, 8, 10};
        int[] topes = {6, 8, 10, 12, 14};
        int[] minima = {3, 5, 5, 6, 6};
        int[] maxima = {3, 7, 7, 9, 9};
        int[] cerradas = {1, 2, 3, 3, 4};
        int[] porNivel = {Economia.TECNICO_POR_NIVEL / 2, Economia.TECNICO_POR_NIVEL, Economia.TECNICO_POR_NIVEL,
            Economia.TECNICO_POR_NIVEL * 2, Economia.TECNICO_POR_NIVEL * 2};
        for (int k = 0; k < JORNADAS; k++) {
            muestra[k] = m[k];
            tope[k] = topes[k];
            ramaMinima[k] = minima[k];
            ramaMaxima[k] = maxima[k];
            rutasCerradas[k] = cerradas[k];
            tecnico[k] = porNivel[k];
        }
    }

    // --- Cambiar ---

    /**
     * Cambia qué porcentaje de los que compraron pasa por migración.
     *
     * @param jornada    de 1 a JORNADAS
     * @param porcentaje de 1 a MUESTRA_MAXIMA
     * @return el que quedó
     */
    public int cambiarMuestra(int jornada, int porcentaje) {
        int k = indice(jornada);
        muestra[k] = limitar(porcentaje, 1, MUESTRA_MAXIMA);
        return muestra[k];
    }

    /**
     * Cambia cuántos pasajeros pasan por migración como mucho (sin contar a
     * los que manda Atigrardo ni a la DIAN).
     *
     * @param jornada de 1 a JORNADAS
     * @param maximo  de TOPE_MINIMO a TOPE_MAXIMO
     * @return el que quedó
     */
    public int cambiarTope(int jornada, int maximo) {
        int k = indice(jornada);
        tope[k] = limitar(maximo, TOPE_MINIMO, TOPE_MAXIMO);
        return tope[k];
    }

    /**
     * Cambia el mínimo de destinos de la rama averiada (no pasa del máximo).
     *
     * @param jornada   de PRIMERA_CON_INDICE a JORNADAS
     * @param destinos  de RAMA_MINIMA al máximo actual
     * @return el que quedó
     * @throws IllegalArgumentException si esa jornada no empieza con el índice averiado
     */
    public int cambiarRamaMinima(int jornada, int destinos) {
        int k = indiceConIndice(jornada);
        ramaMinima[k] = limitar(destinos, RAMA_MINIMA, ramaMaxima[k]);
        return ramaMinima[k];
    }

    /**
     * Cambia el máximo de destinos de la rama averiada (no baja del mínimo).
     *
     * @param jornada   de PRIMERA_CON_INDICE a JORNADAS
     * @param destinos  del mínimo actual a RAMA_MAXIMA
     * @return el que quedó
     * @throws IllegalArgumentException si esa jornada no empieza con el índice averiado
     */
    public int cambiarRamaMaxima(int jornada, int destinos) {
        int k = indiceConIndice(jornada);
        ramaMaxima[k] = limitar(destinos, ramaMinima[k], RAMA_MAXIMA);
        return ramaMaxima[k];
    }

    /**
     * Cambia lo que cobra el técnico por cada nivel de altura de más.
     *
     * @param jornada de PRIMERA_CON_INDICE a JORNADAS
     * @param pesos   de 0 a TECNICO_MAXIMO
     * @return lo que quedó
     * @throws IllegalArgumentException si esa jornada no empieza con el índice averiado
     */
    public int cambiarTecnico(int jornada, int pesos) {
        int k = indiceConIndice(jornada);
        tecnico[k] = limitar(pesos, 0, TECNICO_MAXIMO);
        return tecnico[k];
    }

    /**
     * Cambia cuántas rutas amanecen cerradas en una jornada (entre 0 y
     * RUTAS_CERRADAS_MAXIMO). Si no se pueden cerrar tantas sin dejar a un
     * aeropuerto sin camino, se cierran las que se puedan.
     *
     * @param jornada la jornada, de 1 a JORNADAS
     * @param rutas   cuántas rutas
     * @return el valor que quedó
     */
    public int cambiarRutasCerradas(int jornada, int rutas) {
        int k = indice(jornada);
        rutasCerradas[k] = limitar(rutas, 0, RUTAS_CERRADAS_MAXIMO);
        return rutasCerradas[k];
    }

    // --- Consultar ---

    /**
     * Devuelve cuántas rutas amanecen cerradas en una jornada.
     *
     * @param jornada la jornada, de 1 a JORNADAS (fuera de ese rango se usa la más cercana)
     * @return cuántas rutas se cierran
     */
    public int getRutasCerradas(int jornada) {
        return rutasCerradas[indice(jornada)];
    }

    /**
     * Devuelve qué porcentaje de los que compraron pasa por migración.
     *
     * @param jornada de 1 a JORNADAS (fuera de ese rango se usa la más cercana)
     * @return de 1 a MUESTRA_MAXIMA
     */
    public int getMuestra(int jornada) {
        return muestra[indice(jornada)];
    }

    /**
     * Devuelve cuántos pasajeros pasan por migración como mucho.
     *
     * @param jornada de 1 a JORNADAS (fuera de ese rango se usa la más cercana)
     * @return de TOPE_MINIMO a TOPE_MAXIMO
     */
    public int getTope(int jornada) {
        return tope[indice(jornada)];
    }

    /**
     * Devuelve el mínimo de destinos de la rama averiada.
     *
     * @param jornada de 1 a JORNADAS
     * @return el mínimo (0 si esa jornada empieza con el índice bien)
     */
    public int getRamaMinima(int jornada) {
        return ramaMinima[indice(jornada)];
    }

    /**
     * Devuelve el máximo de destinos de la rama averiada.
     *
     * @param jornada de 1 a JORNADAS
     * @return el máximo (0 si esa jornada empieza con el índice bien)
     */
    public int getRamaMaxima(int jornada) {
        return ramaMaxima[indice(jornada)];
    }

    /**
     * Devuelve lo que cobra el técnico por cada nivel de altura de más.
     *
     * @param jornada de 1 a JORNADAS
     * @return en pesos (0 si esa jornada empieza con el índice bien)
     */
    public int getTecnico(int jornada) {
        return tecnico[indice(jornada)];
    }

    private static int indice(int jornada) {
        return Math.max(1, Math.min(JORNADAS, jornada)) - 1;
    }

    private static int indiceConIndice(int jornada) {
        if (jornada < PRIMERA_CON_INDICE || jornada > JORNADAS) {
            throw new IllegalArgumentException("El índice solo amanece averiado del ciclo " + PRIMERA_CON_INDICE
                    + " al " + JORNADAS);
        }
        return jornada - 1;
    }

    private static int limitar(int v, int minimo, int maximo) {
        return Math.max(minimo, Math.min(maximo, v));
    }
}
