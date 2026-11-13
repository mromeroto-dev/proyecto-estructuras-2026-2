package estructuras.simulacion;

import estructuras.simulacion.ModuloVuelo.Dificultad;

/**
 * La dificultad del vuelo (el minijuego) en cada jornada, para ajustarla en
 * Configuración. Aplica desde el próximo despegue.
 *
 * Los tiempos se guardan en décimas de segundo (16 = 1,6 s), para que cada
 * valor sea un entero que se pueda mover con un deslizador. Como en
 * ConfiguracionMigracion, los métodos cambiar... ajustan el valor para que
 * siempre tenga sentido y devuelven el que quedó. Lo que se cuida:
 *
 * - El tiempo para reaccionar no pasa de lo que el obstáculo se ve venir.
 * - Entre un obstáculo y el siguiente hay al menos el tiempo para reaccionar
 *   más la gracia (ModuloVuelo.GRACIA): así nunca hay dos en reacción a la vez.
 * - El intervalo mínimo no pasa del máximo.
 */
public class ConfiguracionVuelo {

    /** Cuántas jornadas tienen su propia dificultad. */
    public static final int JORNADAS = ModuloVuelo.NIVELES;
    /** El tiempo para reaccionar más corto, en décimas de segundo. */
    public static final int VENTANA_MINIMA = 3;
    /** El tiempo para reaccionar más largo, en décimas de segundo. */
    public static final int VENTANA_MAXIMA = 30;
    /** El intervalo más largo entre obstáculos, en décimas de segundo. */
    public static final int INTERVALO_MAXIMO = 150;
    /** Lo más lejos que se ve un obstáculo: lo que alcanza el radar, en décimas de segundo. */
    public static final int A_LA_VISTA_MAXIMA = (int) Math.round(ModuloVuelo.ALCANCE_RADAR * 10);
    /** Lo más que puede gastar una maniobra del copiloto, en km de vuelo. */
    public static final int KM_MAXIMOS = 500;
    /** La multa más alta por una maniobra sin alerta, en pesos. */
    public static final int MULTA_MAXIMA = 10_000_000;

    private static final int GRACIA = (int) Math.round(ModuloVuelo.GRACIA * 10);

    private final int[] ventana = new int[JORNADAS];
    private final int[] intervaloMinimo = new int[JORNADAS];
    private final int[] intervaloMaximo = new int[JORNADAS];
    private final int[] aLaVista = new int[JORNADAS];
    private final int[] aviso = new int[JORNADAS];
    private final int[] kmPorManiobra = new int[JORNADAS];
    private final int[] multaSinAlerta = new int[JORNADAS];

    /** Crea la configuración con los valores por defecto (ver ModuloVuelo.Dificultad.porDefecto). */
    public ConfiguracionVuelo() {
        restaurar();
    }

    /** Vuelve a los valores por defecto. */
    public final void restaurar() {
        for (int j = 1; j <= JORNADAS; j++) {
            Dificultad d = Dificultad.porDefecto(j);
            int k = j - 1;
            ventana[k] = decimas(d.ventana());
            intervaloMinimo[k] = decimas(d.intervaloMinimo());
            intervaloMaximo[k] = decimas(d.intervaloMaximo());
            aLaVista[k] = decimas(d.segundosALaVista());
            aviso[k] = (int) Math.round(d.probabilidadAviso() * 100);
            kmPorManiobra[k] = d.kmPorManiobra();
            multaSinAlerta[k] = d.multaSinAlerta();
        }
    }

    /**
     * Devuelve la dificultad de una jornada, lista para el vuelo.
     *
     * @param jornada de 1 a JORNADAS (fuera de ese rango se usa la más cercana)
     * @return la dificultad con los valores de esta configuración
     */
    public Dificultad dificultad(int jornada) {
        int k = indice(jornada);
        return new Dificultad(ventana[k] / 10.0, intervaloMinimo[k] / 10.0, intervaloMaximo[k] / 10.0, aLaVista[k] / 10.0,
                aviso[k] / 100.0, kmPorManiobra[k], multaSinAlerta[k]);
    }

    // --- Cambiar ---

    /**
     * Cambia el tiempo para reaccionar, sin pasar de lo que el obstáculo se ve
     * venir ni del intervalo mínimo menos la gracia.
     *
     * @param jornada de 1 a JORNADAS
     * @param decimas el tiempo que se quiere, en décimas de segundo
     * @return el que quedó
     */
    public int cambiarVentana(int jornada, int decimas) {
        int k = indice(jornada);
        int tope = Math.min(VENTANA_MAXIMA, Math.min(aLaVista[k], intervaloMinimo[k] - GRACIA));
        ventana[k] = limitar(decimas, VENTANA_MINIMA, tope);
        return ventana[k];
    }

    /**
     * Cambia el intervalo mínimo entre obstáculos, entre el tiempo para
     * reaccionar más la gracia y el intervalo máximo.
     *
     * @param jornada de 1 a JORNADAS
     * @param decimas el intervalo que se quiere, en décimas de segundo
     * @return el que quedó
     */
    public int cambiarIntervaloMinimo(int jornada, int decimas) {
        int k = indice(jornada);
        intervaloMinimo[k] = limitar(decimas, ventana[k] + GRACIA, intervaloMaximo[k]);
        return intervaloMinimo[k];
    }

    /**
     * Cambia el intervalo máximo entre obstáculos, entre el mínimo e INTERVALO_MAXIMO.
     *
     * @param jornada de 1 a JORNADAS
     * @param decimas el intervalo que se quiere, en décimas de segundo
     * @return el que quedó
     */
    public int cambiarIntervaloMaximo(int jornada, int decimas) {
        int k = indice(jornada);
        intervaloMaximo[k] = limitar(decimas, intervaloMinimo[k], INTERVALO_MAXIMO);
        return intervaloMaximo[k];
    }

    /**
     * Cambia desde cuántos segundos antes se ve venir un obstáculo, entre el
     * tiempo para reaccionar y lo que alcanza el radar.
     *
     * @param jornada de 1 a JORNADAS
     * @param decimas lo que se quiere, en décimas de segundo
     * @return lo que quedó
     */
    public int cambiarALaVista(int jornada, int decimas) {
        int k = indice(jornada);
        aLaVista[k] = limitar(decimas, ventana[k], A_LA_VISTA_MAXIMA);
        return aLaVista[k];
    }

    /**
     * Cambia la probabilidad de que el copiloto avise cada obstáculo.
     *
     * @param jornada    de 1 a JORNADAS
     * @param porcentaje de 0 a 100
     * @return la que quedó
     */
    public int cambiarAviso(int jornada, int porcentaje) {
        int k = indice(jornada);
        aviso[k] = limitar(porcentaje, 0, 100);
        return aviso[k];
    }

    /**
     * Cambia lo que gasta cada maniobra del copiloto.
     *
     * @param jornada de 1 a JORNADAS
     * @param km      los kilómetros de vuelo que gasta, de 0 a KM_MAXIMOS
     * @return los que quedaron
     */
    public int cambiarKmPorManiobra(int jornada, int km) {
        int k = indice(jornada);
        kmPorManiobra[k] = limitar(km, 0, KM_MAXIMOS);
        return kmPorManiobra[k];
    }

    /**
     * Cambia la multa por cada maniobra sin alerta.
     *
     * @param jornada de 1 a JORNADAS
     * @param pesos   la multa, de 0 a MULTA_MAXIMA
     * @return la que quedó
     */
    public int cambiarMultaSinAlerta(int jornada, int pesos) {
        int k = indice(jornada);
        multaSinAlerta[k] = limitar(pesos, 0, MULTA_MAXIMA);
        return multaSinAlerta[k];
    }

    // --- Consultar ---

    /**
     * Devuelve el tiempo para reaccionar.
     *
     * @param jornada de 1 a JORNADAS
     * @return en décimas de segundo
     */
    public int getVentana(int jornada) {
        return ventana[indice(jornada)];
    }

    /**
     * Devuelve el intervalo mínimo entre obstáculos.
     *
     * @param jornada de 1 a JORNADAS
     * @return en décimas de segundo
     */
    public int getIntervaloMinimo(int jornada) {
        return intervaloMinimo[indice(jornada)];
    }

    /**
     * Devuelve el intervalo máximo entre obstáculos.
     *
     * @param jornada de 1 a JORNADAS
     * @return en décimas de segundo
     */
    public int getIntervaloMaximo(int jornada) {
        return intervaloMaximo[indice(jornada)];
    }

    /**
     * Devuelve desde cuántos segundos antes se ve venir un obstáculo.
     *
     * @param jornada de 1 a JORNADAS
     * @return en décimas de segundo
     */
    public int getALaVista(int jornada) {
        return aLaVista[indice(jornada)];
    }

    /**
     * Devuelve la probabilidad de que el copiloto avise cada obstáculo.
     *
     * @param jornada de 1 a JORNADAS
     * @return de 0 a 100
     */
    public int getAviso(int jornada) {
        return aviso[indice(jornada)];
    }

    /**
     * Devuelve lo que gasta cada maniobra del copiloto.
     *
     * @param jornada de 1 a JORNADAS
     * @return en kilómetros de vuelo
     */
    public int getKmPorManiobra(int jornada) {
        return kmPorManiobra[indice(jornada)];
    }

    /**
     * Devuelve la multa por cada maniobra sin alerta.
     *
     * @param jornada de 1 a JORNADAS
     * @return en pesos
     */
    public int getMultaSinAlerta(int jornada) {
        return multaSinAlerta[indice(jornada)];
    }

    /**
     * Devuelve cuántos obstáculos trae, más o menos, un vuelo de tantos
     * segundos: el radar detecta hasta 10 s antes de llegar, uno cada
     * intervalo promedio.
     *
     * @param jornada  de 1 a JORNADAS
     * @param segundos lo que dura el vuelo (de 30 a 60)
     * @return los obstáculos esperados
     */
    public int obstaculosEsperados(int jornada, double segundos) {
        int k = indice(jornada);
        double promedio = (intervaloMinimo[k] + intervaloMaximo[k]) / 20.0;
        return 1 + (int) Math.round(Math.max(0, segundos - ModuloVuelo.ALCANCE_RADAR - 0.4) / promedio);
    }

    private static int indice(int jornada) {
        return Math.max(1, Math.min(JORNADAS, jornada)) - 1;
    }

    private static int decimas(double segundos) {
        return (int) Math.round(segundos * 10);
    }

    private static int limitar(int v, int minimo, int maximo) {
        return Math.max(minimo, Math.min(maximo, v));
    }
}
