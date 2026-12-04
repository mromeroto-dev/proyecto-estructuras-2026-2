package estructuras.simulacion;

import estructuras.datos.ArbolSegmentos;
import estructuras.datos.Arreglo;
import java.util.Random;

/**
 * Módulo de la pista. Estructura principal: árbol de segmentos.
 *
 * El día de la pista de El Dorado va de 6:00 a 22:00, en franjas de media
 * hora (32 franjas). En cada franja despegan y aterrizan vuelos de otras
 * aerolíneas, y la pista aguanta a lo más CAPACIDAD operaciones por franja (la
 * mitad si llueve). Nuestro vuelo pide una hora de salida: si esa franja está
 * llena, espera la primera que tenga cupo, y el retraso cuesta plata.
 *
 * Los cupos libres de cada franja van en un árbol de segmentos de máximos: si
 * el máximo de un rango es 0, el rango está lleno. Con él se halla la primera
 * franja con cupo desde la hora pedida, sin revisarlas una por una, y se sabe
 * si un rango tiene algún cupo. Cada vez que cambia una franja (llega un
 * vuelo, llueve, despega el nuestro), se actualiza en O(log n).
 *
 * En las horas pico se venden más tiquetes (ver Economia.factorHorario) y,
 * por eso mismo, la pista está más llena: hay que buscar un hueco.
 *
 * La lluvia es una apuesta. Cuando el pronóstico la anuncia, las demás
 * aerolíneas cancelan parte de sus vuelos de esas horas (casi siempre pico):
 * quedan cupos donde no había, y los pasajeros que se quedaron sin vuelo le
 * compran a la nuestra. Pero si al final llueve, la pista aguanta la mitad, y
 * hay que esperar a que escampe o a que haya cupo. Para saber cuánto, los
 * cupos que habría si llueve van en un segundo árbol.
 */
public class ModuloPista {

    /** A qué hora abre la pista. */
    public static final int HORA_APERTURA = 6;
    /** A qué hora cierra (la última franja empieza media hora antes). */
    public static final int HORA_CIERRE = 22;
    /** Cuántos minutos dura una franja. */
    public static final int MINUTOS_FRANJA = 30;
    /** Cuántas franjas tiene el día. */
    public static final int FRANJAS = (HORA_CIERRE - HORA_APERTURA) * 60 / MINUTOS_FRANJA;
    /** Cuántas operaciones (despegues y aterrizajes) aguanta la pista en una franja. */
    public static final int CAPACIDAD = 6;
    /** Con lluvia, la pista aguanta la mitad. */
    public static final int CAPACIDAD_CON_LLUVIA = CAPACIDAD / 2;
    /** La hora que se pide al empezar: las 10:00, con demanda normal. */
    public static final int FRANJA_INICIAL = franjaDe(10, 0);

    /** Qué fracción de la capacidad ocupan los demás vuelos en cada hora, de 6 a 21 (antes del azar). */
    private static final double[] PERFIL = {
        0.85, 1.00, 1.00, 0.85, 0.65, 0.55, 0.50, 0.45, 0.50, 0.60, 0.75, 0.95, 1.00, 0.95, 0.70, 0.45
    };

    /**
     * El pronóstico del día: puede llover entre dos franjas (las dos incluidas).
     *
     * @param desde        la primera franja con lluvia
     * @param hasta        la última franja con lluvia
     * @param probabilidad la probabilidad de que llueva, en porcentaje
     */
    public record Lluvia(int desde, int hasta, int probabilidad) {
    }

    /**
     * Cómo salió el vuelo.
     *
     * @param pedida la franja que se pidió
     * @param salida la franja en que salió (FRANJAS si no hubo cupo hasta el cierre)
     * @param llovio si llovió (y la pista aguantó la mitad)
     */
    public record Despegue(int pedida, int salida, boolean llovio) {

        /**
         * Devuelve cuántos minutos esperó.
         *
         * @return los minutos de retraso (0 si salió a tiempo)
         */
        public int retraso() {
            return (salida - pedida) * MINUTOS_FRANJA;
        }
    }

    private final int[] operaciones = new int[FRANJAS];
    private final int[] capacidad = new int[FRANJAS];
    private final int[] cancelados = new int[FRANJAS]; // los vuelos de otras que se cancelaron por el pronóstico
    private ArbolSegmentos cupos;       // máximos: lo que queda libre en cada franja
    private ArbolSegmentos cuposSiLlueve; // lo mismo, si lloviera lo que dice el pronóstico
    private int pedida = FRANJA_INICIAL;
    private Lluvia pronostico;          // null si no hay riesgo de lluvia
    private boolean llueve;
    private Despegue despegue;          // null hasta que despega el vuelo
    private int jornada;
    private final ConfiguracionPista configuracion = new ConfiguracionPista();
    private final Arreglo<Runnable> oyentes = new Arreglo<>();

    /** Crea la pista con el día del modo libre (ver reiniciar). */
    public ModuloPista() {
        reiniciar();
    }

    /**
     * Devuelve el tráfico y el pronóstico de cada jornada, que se ajustan en
     * Configuración (aplican desde el próximo día de la pista).
     *
     * @return la configuración de la pista
     */
    public ConfiguracionPista getConfiguracion() {
        return configuracion;
    }

    /** Vuelve al día del modo libre: tráfico de la segunda jornada, siempre el mismo. */
    public final void reiniciar() {
        nuevoDia(2, new Random(2026));
    }

    /**
     * Registra una acción que se ejecuta cada vez que cambia la pista.
     *
     * @param oyente lo que se ejecuta
     */
    public void alCambiar(Runnable oyente) {
        oyentes.agregar(oyente);
    }

    /**
     * Arma un día nuevo con la configuración de la jornada: el tráfico de las
     * demás aerolíneas y el pronóstico (por defecto, más tráfico cada jornada,
     * sobre todo en las horas pico; sin lluvia la primera y luego con más
     * probabilidad y más larga; ver ConfiguracionPista). Si hay pronóstico, en
     * esas horas se cancelan vuelos. La hora pedida vuelve a las 10:00.
     *
     * @param jornada el número de la jornada, desde 1 (fuera de rango se usa la más cercana)
     * @param azar    de dónde sale el tráfico
     */
    public void nuevoDia(int jornada, Random azar) {
        this.jornada = Math.max(1, Math.min(ConfiguracionPista.JORNADAS, jornada));
        double trafico = configuracion.getTrafico(this.jornada) / 100.0;
        double pico = configuracion.getTraficoPico(this.jornada) / 100.0;
        for (int f = 0; f < FRANJAS; f++) {
            double esperado = CAPACIDAD * PERFIL[horaDe(f) - HORA_APERTURA] * trafico * (esPico(f) ? pico : 1);
            operaciones[f] = (int) Math.max(0, Math.min(CAPACIDAD, Math.round(esperado + azar.nextGaussian() * 0.9)));
            capacidad[f] = CAPACIDAD;
            cancelados[f] = 0;
        }
        pronostico = configuracion.getLluvia(this.jornada) == 0 ? null
                : lluviaEntre(configuracion.getLluviaDesde(this.jornada), configuracion.getLluviaHasta(this.jornada),
                        configuracion.getLluviaFranjas(this.jornada), configuracion.getLluvia(this.jornada), azar);
        if (pronostico != null) {
            for (int f = pronostico.desde(); f <= pronostico.hasta(); f++) {
                cancelados[f] = (int) Math.round(operaciones[f] * configuracion.getCancelan() / 100.0);
                operaciones[f] -= cancelados[f];
            }
        }
        llueve = false;
        despegue = null;
        pedida = FRANJA_INICIAL;
        construirArboles();
        avisar();
    }

    /**
     * El pronóstico: empieza en una de las franjas posibles, de preferencia en
     * una desde la que alcance a caer en hora pico.
     */
    private static Lluvia lluviaEntre(int primera, int ultima, int largo, int probabilidad, Random azar) {
        Arreglo<Integer> enPico = new Arreglo<>();
        for (int f = primera; f <= ultima; f++) {
            if (esPico(f) || esPico(Math.min(FRANJAS - 1, f + largo - 1))) {
                enPico.agregar(f);
            }
        }
        int desde = enPico.esVacio() ? primera + azar.nextInt(ultima - primera + 1)
                : enPico.obtener(azar.nextInt(enPico.longitud()));
        return new Lluvia(desde, Math.min(FRANJAS - 1, desde + largo - 1), probabilidad);
    }

    /** Arma los árboles desde cero con los cupos libres de las franjas actuales. O(n). */
    private void construirArboles() {
        int[] libres = new int[FRANJAS];
        int[] siLlueve = new int[FRANJAS];
        for (int f = 0; f < FRANJAS; f++) {
            libres[f] = libres(f);
            siLlueve[f] = libresSiLlueve(f);
        }
        cupos = ArbolSegmentos.deMaximos(libres);
        cuposSiLlueve = ArbolSegmentos.deMaximos(siLlueve);
    }

    /** Actualiza la hoja de una franja (y su camino hasta la raíz) en los dos árboles. O(log n). */
    private void actualizar(int f) {
        cupos.asignar(f, libres(f));
        cuposSiLlueve.asignar(f, libresSiLlueve(f));
    }

    /** Los cupos que le quedarían a una franja si lloviera lo que dice el pronóstico. */
    private int libresSiLlueve(int f) {
        int aguanta = enPronostico(f) ? Math.min(capacidad[f], CAPACIDAD_CON_LLUVIA) : capacidad[f];
        return Math.max(0, aguanta - operaciones[f]);
    }

    // --- La hora de salida ---

    /**
     * Pide una franja para la salida del vuelo.
     *
     * @param franja la franja, de 0 a FRANJAS − 1
     * @throws IllegalArgumentException si la franja no existe
     * @throws IllegalStateException    si el vuelo ya despegó
     */
    public void pedir(int franja) {
        verificarFranja(franja);
        if (despegue != null) {
            throw new IllegalStateException("El vuelo ya despegó a las " + hora(despegue.salida()));
        }
        pedida = franja;
        avisar();
    }

    /**
     * Devuelve la franja en que saldría el vuelo si despegara ya: la primera
     * con cupo desde la pedida (con el árbol de máximos, en O(log n)).
     *
     * @return la franja de salida, o FRANJAS si no hay cupo hasta el cierre
     */
    public int franjaDeSalida() {
        if (despegue != null) {
            return despegue.salida();
        }
        int f = cupos.primeroDesde(pedida, libres -> libres > 0);
        return f == -1 ? FRANJAS : f;
    }

    /**
     * Devuelve la franja en que saldría el vuelo si lloviera lo que dice el
     * pronóstico: la primera con cupo desde la pedida, en el otro árbol.
     *
     * @return la franja de salida, o FRANJAS si no habría cupo hasta el cierre
     */
    public int franjaDeSalidaSiLlueve() {
        if (despegue != null) {
            return despegue.salida();
        }
        int f = cuposSiLlueve.primeroDesde(pedida, libres -> libres > 0);
        return f == -1 ? FRANJAS : f;
    }

    /**
     * Devuelve cuántos minutos esperaría el vuelo si despegara ya.
     *
     * @return los minutos de retraso (0 si su franja tiene cupo)
     */
    public int retrasoEsperado() {
        return (franjaDeSalida() - pedida) * MINUTOS_FRANJA;
    }

    /**
     * Despega el vuelo: si el pronóstico lo dice, llueve (la pista aguanta la
     * mitad en esas franjas); luego el vuelo sale en la primera franja con
     * cupo desde la pedida y ocupa un cupo de ella.
     *
     * @param azar de dónde sale si llueve o no
     * @return cómo salió el vuelo
     * @throws IllegalStateException si ya despegó
     */
    public Despegue despegar(Random azar) {
        if (despegue != null) {
            throw new IllegalStateException("El vuelo ya despegó a las " + hora(despegue.salida()));
        }
        if (pronostico != null && !llueve && azar.nextInt(100) < pronostico.probabilidad()) {
            llover(pronostico.desde(), pronostico.hasta());
        }
        int salida = franjaDeSalida();
        if (salida < FRANJAS) {
            operaciones[salida]++;
            actualizar(salida);
        }
        despegue = new Despegue(pedida, salida, llueve);
        avisar();
        return despegue;
    }

    // --- Cambiar el tráfico (modo libre) ---

    /**
     * Agrega un vuelo de otra aerolínea en una franja.
     *
     * @param franja la franja
     * @throws IllegalArgumentException si la franja no existe o ya está llena
     */
    public void agregarVuelo(int franja) {
        verificarFranja(franja);
        if (libres(franja) == 0) {
            throw new IllegalArgumentException("La franja de las " + hora(franja) + " ya está llena ("
                    + operaciones[franja] + " de " + capacidad[franja] + ")");
        }
        operaciones[franja]++;
        actualizar(franja);
        avisar();
    }

    /**
     * Quita un vuelo de otra aerolínea de una franja.
     *
     * @param franja la franja
     * @throws IllegalArgumentException si la franja no existe o no tiene vuelos
     */
    public void quitarVuelo(int franja) {
        verificarFranja(franja);
        if (operaciones[franja] == 0) {
            throw new IllegalArgumentException("En la franja de las " + hora(franja) + " no hay vuelos");
        }
        operaciones[franja]--;
        actualizar(franja);
        avisar();
    }

    /**
     * Hace llover entre dos franjas: la pista aguanta la mitad (los vuelos que
     * ya estaban se quedan, pero no caben más).
     *
     * @param desde la primera franja
     * @param hasta la última franja
     * @throws IllegalArgumentException si el rango no es válido
     */
    public void llover(int desde, int hasta) {
        verificarFranja(desde);
        verificarFranja(hasta);
        if (desde > hasta) {
            throw new IllegalArgumentException("El rango de la lluvia está al revés");
        }
        for (int f = desde; f <= hasta; f++) {
            capacidad[f] = CAPACIDAD_CON_LLUVIA;
            actualizar(f);
        }
        llueve = true;
        avisar();
    }

    // --- Consultas ---

    /**
     * Devuelve cuántas operaciones hay en una franja.
     *
     * @param franja la franja
     * @return las operaciones de las demás aerolíneas (y la nuestra, si ya salió ahí)
     */
    public int operaciones(int franja) {
        return operaciones[franja];
    }

    /**
     * Devuelve cuántos vuelos de las demás aerolíneas se cancelaron en una franja por el pronóstico.
     *
     * @param franja la franja
     * @return los cancelados (ya no cuentan en las operaciones)
     */
    public int cancelados(int franja) {
        return cancelados[franja];
    }

    /**
     * Devuelve cuántas operaciones aguanta una franja.
     *
     * @param franja la franja
     * @return CAPACIDAD, o CAPACIDAD_CON_LLUVIA si llueve en ella
     */
    public int capacidad(int franja) {
        return capacidad[franja];
    }

    /**
     * Devuelve cuántos cupos le quedan a una franja.
     *
     * @param franja la franja
     * @return la capacidad menos las operaciones (nunca negativo)
     */
    public int libres(int franja) {
        return Math.max(0, capacidad[franja] - operaciones[franja]);
    }

    /**
     * Devuelve el mayor cupo libre entre dos franjas (con el árbol de
     * máximos): si es 0, todo el rango está lleno.
     *
     * @param desde la primera franja
     * @param hasta la última franja
     * @return el máximo de los cupos libres del rango
     */
    public int mayorCupoEntre(int desde, int hasta) {
        return cupos.consultar(desde, hasta);
    }

    /**
     * Devuelve el árbol de los cupos libres (de máximos), para dibujarlo.
     *
     * @return el árbol de segmentos de los cupos
     */
    public ArbolSegmentos getCupos() {
        return cupos;
    }

    /**
     * Devuelve la franja pedida para la salida.
     *
     * @return la franja pedida
     */
    public int getPedida() {
        return pedida;
    }

    /**
     * Devuelve el factor de demanda de la hora pedida (ver factorDe).
     *
     * @return el factor (1 = normal)
     */
    public double factorDemanda() {
        return factorDe(pedida);
    }

    /**
     * Devuelve cuánto se vende saliendo en una franja: lo de su hora y, si está
     * en el pronóstico de lluvia, lo que suman los pasajeros de los vuelos cancelados.
     *
     * @param franja la franja
     * @return el factor (1 = normal)
     */
    public double factorDe(int franja) {
        return factorDeLaHora(franja) * (1 + efectoDeLaLluvia(franja));
    }

    /**
     * Devuelve cuánto se vende saliendo en una franja solo por la hora (ver
     * Economia.factorHorario), con el peso que diga la configuración.
     *
     * @param franja la franja
     * @return el factor (1 = normal)
     */
    public double factorDeLaHora(int franja) {
        return Economia.factorHorario(horaDe(franja), configuracion.getEfectoHora());
    }

    /**
     * Devuelve cuánto más se vende en una franja por el pronóstico de lluvia:
     * en hora pico, lo que diga la configuración; en las demás, la mitad.
     *
     * @param franja la franja
     * @return por ejemplo 0,12 (0 si la franja no está en el pronóstico)
     */
    public double efectoDeLaLluvia(int franja) {
        return !enPronostico(franja) ? 0 : configuracion.getEfectoLluvia() / (esPico(franja) ? 100.0 : 200.0);
    }

    /**
     * Indica si una franja está en el pronóstico de lluvia.
     *
     * @param franja la franja
     * @return true si puede llover en ella
     */
    public boolean enPronostico(int franja) {
        return pronostico != null && franja >= pronostico.desde() && franja <= pronostico.hasta();
    }

    /**
     * Indica si una franja es de hora pico.
     *
     * @param franja la franja
     * @return true si cae entre las 7 y las 9 o entre las 17 y las 20
     */
    public static boolean esPico(int franja) {
        return Economia.esHoraPico(horaDe(franja));
    }

    /**
     * Devuelve el pronóstico del día.
     *
     * @return la lluvia que puede haber, o null si no hay riesgo
     */
    public Lluvia getPronostico() {
        return pronostico;
    }

    /**
     * Devuelve true si está lloviendo (alguna franja aguanta la mitad).
     *
     * @return true si está lloviendo
     */
    public boolean isLloviendo() {
        return llueve;
    }

    /**
     * Devuelve cómo salió el vuelo, o null si todavía no despega.
     *
     * @return el despegue, o null
     */
    public Despegue getDespegue() {
        return despegue;
    }

    /**
     * Devuelve la jornada del día de la pista (de él depende el tráfico).
     *
     * @return desde 1
     */
    public int getJornada() {
        return jornada;
    }

    // --- Horas y franjas ---

    /**
     * Devuelve la franja en que cae una hora.
     *
     * @param hora    la hora, de 6 a 21
     * @param minutos los minutos
     * @return la franja
     */
    public static int franjaDe(int hora, int minutos) {
        return ((hora - HORA_APERTURA) * 60 + minutos) / MINUTOS_FRANJA;
    }

    /**
     * Devuelve la hora (sin los minutos) en que empieza una franja.
     *
     * @param franja la franja
     * @return la hora, de 6 a 21 (22 para FRANJAS)
     */
    public static int horaDe(int franja) {
        return HORA_APERTURA + franja * MINUTOS_FRANJA / 60;
    }

    /**
     * Escribe la hora en que empieza una franja, por ejemplo "7:30".
     *
     * @param franja la franja (FRANJAS es la hora del cierre)
     * @return la hora escrita
     */
    public static String hora(int franja) {
        int minutos = HORA_APERTURA * 60 + franja * MINUTOS_FRANJA;
        return minutos / 60 + ":" + String.format("%02d", minutos % 60);
    }

    private static void verificarFranja(int franja) {
        if (franja < 0 || franja >= FRANJAS) {
            throw new IllegalArgumentException("La pista trabaja de " + HORA_APERTURA + ":00 a " + HORA_CIERRE + ":00");
        }
    }

    private void avisar() {
        for (int i = 0; i < oyentes.longitud(); i++) {
            oyentes.obtener(i).run();
        }
    }
}
