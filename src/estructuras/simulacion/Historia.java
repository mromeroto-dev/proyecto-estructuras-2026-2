package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.modelo.Expediente;
import java.time.LocalDate;
import java.util.Random;

/**
 * Modo historia: tres jornadas seguidas en las que los módulos se encadenan.
 * Cada jornada (ver Jornada) pasa por cuatro etapas, en orden:
 *
 * 1. Asientos: se elige el avión (modelo, filas y zonas) y se confirma.
 * 2. Migración: llega a la fila una muestra de los pasajeros del avión, del
 *    5 % de los asientos el primer día al 10 % el último.
 * 3. Abordaje: viajan los aprobados y, en cada zona, la misma proporción de
 *    aprobados se extiende al resto de los asientos.
 * 4. Balance: el resumen del día. Después sigue la próxima jornada y, tras la
 *    tercera, el final.
 *
 * La historia usa los mismos módulos que el modo libre: al empezar cada
 * jornada vacía la migración y el abordaje, y mientras dura no deja cambiar
 * el avión. Por ahora el final depende solo de los aciertos en migración;
 * cuando lleguen el dinero y los eventos, el final dependerá también de ellos.
 */
public class Historia {

    /** Cuántas jornadas tiene la historia. */
    public static final int JORNADAS = 3;

    /** Qué porcentaje de los asientos pasa por migración en cada jornada (cada día hay más trabajo). */
    private static final int[] PORCENTAJE_MUESTRA = {5, 7, 10};

    /** Las etapas de una jornada, en orden, y el final de la historia. */
    public enum Etapa {
        /** Elegir el avión en Asientos y confirmarlo. */
        ASIENTOS("Asientos"),
        /** Atender a la muestra de pasajeros en Migración. */
        MIGRACION("Migración"),
        /** Subir a los que viajan en Abordaje. */
        ABORDAJE("Abordaje"),
        /** El resumen de la jornada. */
        BALANCE("Balance"),
        /** Terminaron las tres jornadas. */
        FINAL("Final");

        private final String nombre;

        Etapa(String nombre) {
            this.nombre = nombre;
        }

        /**
         * Devuelve el nombre para mostrar en pantalla.
         *
         * @return el nombre para mostrar en pantalla
         */
        @Override
        public String toString() {
            return nombre;
        }
    }

    /**
     * Los finales posibles, del mejor al peor. Por ahora dependen solo del
     * porcentaje de aciertos en migración: toca el primero cuyo mínimo se alcance.
     */
    public enum Final {
        /** 85 % de aciertos o más. */
        ASCENSO(85, "Ascenso", "La gerencia de " + Simulador.AEROLINEA
                + " te asciende a la jefatura de migración: casi no se te escapó nada."),
        /** Del 60 % al 84 % de aciertos. */
        SIGUES(60, "Sigues en tu puesto", "Tuviste tus errores, pero " + Simulador.AEROLINEA
                + " te mantiene en la ventanilla. Mañana sale otro vuelo."),
        /** Menos del 60 % de aciertos. */
        DESPIDO(0, "Despido", "Demasiados errores en migración: " + Simulador.AEROLINEA
                + " prescinde de tus servicios.");

        private final int minimo;
        private final String titulo;
        private final String descripcion;

        Final(int minimo, String titulo, String descripcion) {
            this.minimo = minimo;
            this.titulo = titulo;
            this.descripcion = descripcion;
        }

        /**
         * Devuelve el porcentaje mínimo de aciertos para este final.
         *
         * @return el porcentaje mínimo de aciertos, de 0 a 100
         */
        public int getMinimo() {
            return minimo;
        }

        /**
         * Devuelve la condición en pocas palabras, por ejemplo "≥ 85 %" o "60–84 %".
         *
         * @return el rango de aciertos de este final
         */
        public String getCondicion() {
            Final[] todos = values();
            int i = ordinal();
            if (i == 0) {
                return "≥ " + minimo + " %";
            }
            int maximo = todos[i - 1].minimo - 1;
            return minimo == 0 ? "< " + (maximo + 1) + " %" : minimo + "–" + maximo + " %";
        }

        /**
         * Devuelve el título del final.
         *
         * @return el título del final
         */
        public String getTitulo() {
            return titulo;
        }

        /**
         * Devuelve lo que le pasa al jugador.
         *
         * @return lo que le pasa al jugador
         */
        public String getDescripcion() {
            return descripcion;
        }
    }

    private final ModuloAsientos asientos;
    private final ModuloMigracion migracion;
    private final ModuloAbordaje abordaje;
    private final GeneradorExpedientes expedientes;
    private final GeneradorPasajeros pasajeros;
    private final Random azar;
    private final LocalDate fechaInicial;
    private final Arreglo<Runnable> oyentes = new Arreglo<>();

    private boolean activa;
    private int numero;                                // la jornada actual, desde 1 (0 si no está activa)
    private Etapa etapa;                               // null si no está activa
    private Arreglo<Jornada> jornadas = new Arreglo<>(); // las de esta historia, desde que se confirma su avión

    /**
     * Crea la historia sin empezar, sobre los módulos de la simulación.
     *
     * @param asientos  el módulo de asientos (de ahí sale el avión de cada jornada)
     * @param migracion el módulo de migración (sus probabilidades se usan para la muestra)
     * @param abordaje  el módulo de abordaje
     */
    public Historia(ModuloAsientos asientos, ModuloMigracion migracion, ModuloAbordaje abordaje) {
        this(asientos, migracion, abordaje, new GeneradorExpedientes(migracion.getConfiguracion()),
                new GeneradorPasajeros(), new Random());
    }

    /**
     * Crea una historia reproducible: con una semilla fija salen siempre las
     * mismas muestras y los mismos manifiestos (útil para probar).
     *
     * @param asientos  el módulo de asientos
     * @param migracion el módulo de migración
     * @param abordaje  el módulo de abordaje
     * @param semilla   la semilla de los generadores de números aleatorios
     */
    public Historia(ModuloAsientos asientos, ModuloMigracion migracion, ModuloAbordaje abordaje, long semilla) {
        this(asientos, migracion, abordaje, new GeneradorExpedientes(semilla, migracion.getConfiguracion()),
                new GeneradorPasajeros(semilla + 3), new Random(semilla + 4));
    }

    private Historia(ModuloAsientos asientos, ModuloMigracion migracion, ModuloAbordaje abordaje,
            GeneradorExpedientes expedientes, GeneradorPasajeros pasajeros, Random azar) {
        this.asientos = asientos;
        this.migracion = migracion;
        this.abordaje = abordaje;
        this.expedientes = expedientes;
        this.pasajeros = pasajeros;
        this.azar = azar;
        this.fechaInicial = migracion.getFecha();
    }

    /**
     * Registra una acción que se ejecuta cada vez que la historia cambia de
     * etapa (o empieza, o termina). La GUI la usa para actualizarse.
     *
     * @param oyente lo que se ejecuta
     */
    public void alCambiar(Runnable oyente) {
        oyentes.agregar(oyente);
    }

    /**
     * Empieza la historia (o la vuelve a empezar) en la etapa de asientos de
     * la primera jornada. Vacía la migración y el abordaje.
     */
    public void empezar() {
        activa = true;
        jornadas = new Arreglo<>();
        numero = 1;
        empezarJornada();
    }

    /** Sale de la historia y vuelve al modo libre, con la migración y el abordaje vacíos. */
    public void salir() {
        activa = false;
        jornadas = new Arreglo<>();
        numero = 0;
        etapa = null;
        migracion.reiniciar(fechaInicial);
        abordaje.vaciar();
        avisar();
    }

    /**
     * Confirma el avión que está elegido en Asientos y empieza la migración:
     * se arma la muestra de pasajeros de la jornada.
     *
     * @return la jornada que empieza
     * @throws IllegalStateException si no es la etapa de asientos, o si no hay un avión con asientos
     */
    public Jornada confirmarAvion() {
        verificarEtapa(Etapa.ASIENTOS);
        if (!asientos.hayModelo()) {
            throw new IllegalStateException("Primero elige un modelo de avión en la sección Asientos");
        }
        if (asientos.capacidad() == 0) {
            throw new IllegalStateException("El avión no tiene asientos: crea al menos una fila en Asientos");
        }
        Jornada j = new Jornada(numero, fecha(), asientos, porcentajeMuestra(), expedientes, pasajeros, azar);
        jornadas.agregar(j);
        migracion.reiniciar(fecha());
        abordaje.vaciar();
        etapa = Etapa.MIGRACION;
        avisar();
        return j;
    }

    /**
     * Hace llegar a la fila de migración al siguiente pasajero de la muestra.
     *
     * @return el expediente del que llegó
     * @throws IllegalStateException si no es la etapa de migración o ya llegaron todos
     */
    public Expediente llegaAMigracion() {
        verificarEtapa(Etapa.MIGRACION);
        Expediente e = getJornada().siguienteLlegada();
        migracion.llegarAFila(e);
        return e;
    }

    /**
     * Llena el avión con el manifiesto de la jornada (los que viajan).
     *
     * @return cuántos pasajeros viajan
     * @throws IllegalStateException si no es la etapa de abordaje
     */
    public int llenarAvion() {
        verificarEtapa(Etapa.ABORDAJE);
        return abordaje.llenarAvion(asientos, getJornada().getManifiesto());
    }

    /**
     * Revisa si la etapa actual ya terminó y, si es así, pasa a la siguiente:
     * de migración a abordaje cuando ya se decidió sobre toda la muestra, y de
     * abordaje al balance cuando ya subieron todos. La GUI lo llama después de
     * cada acción en esos módulos.
     *
     * @return true si cambió de etapa
     */
    public boolean revisar() {
        if (!activa) {
            return false;
        }
        Jornada j = getJornada();
        if (etapa == Etapa.MIGRACION && j.porLlegar() == 0 && migracion.personasEnFila() == 0
                && migracion.getEnVentanilla() == null) {
            j.cerrarMigracion(migracion);
            etapa = Etapa.ABORDAJE;
            avisar();
            return true;
        }
        if (etapa == Etapa.ABORDAJE && abordaje.hayPasajeros() && abordaje.porLlegar() == 0 && abordaje.enEspera() == 0) {
            j.terminar();
            etapa = Etapa.BALANCE;
            avisar();
            return true;
        }
        return false;
    }

    /**
     * Después del balance, pasa a la siguiente jornada (otra vez a elegir el
     * avión) o, si era la última, al final de la historia.
     *
     * @throws IllegalStateException si la jornada todavía no termina
     */
    public void siguienteJornada() {
        verificarEtapa(Etapa.BALANCE);
        if (numero == JORNADAS) {
            etapa = Etapa.FINAL;
            avisar();
            return;
        }
        numero++;
        empezarJornada();
    }

    // --- Consultas ---

    /**
     * Devuelve true si se está jugando la historia (y no el modo libre).
     *
     * @return true si se está jugando la historia
     */
    public boolean isActiva() {
        return activa;
    }

    /**
     * Devuelve la etapa actual, o null si la historia no está activa.
     *
     * @return la etapa actual, o null si la historia no está activa
     */
    public Etapa getEtapa() {
        return etapa;
    }

    /**
     * Devuelve el número de la jornada actual, desde 1 (0 si la historia no está activa).
     *
     * @return el número de la jornada actual
     */
    public int getNumero() {
        return numero;
    }

    /**
     * Devuelve la fecha de la jornada actual: un día después por cada jornada.
     *
     * @return la fecha de la jornada actual
     */
    public LocalDate fecha() {
        return fechaInicial.plusDays(Math.max(0, numero - 1));
    }

    /**
     * Devuelve qué porcentaje de los asientos pasa por migración en la jornada actual.
     *
     * @return qué porcentaje de los asientos pasa por migración en la jornada actual
     */
    public int porcentajeMuestra() {
        return porcentajeMuestra(numero);
    }

    /**
     * Devuelve qué porcentaje de los asientos pasa por migración en una jornada.
     *
     * @param jornada el número de la jornada, de 1 a JORNADAS (fuera de ese rango se usa el más cercano)
     * @return el porcentaje de la muestra de esa jornada
     */
    public static int porcentajeMuestra(int jornada) {
        return PORCENTAJE_MUESTRA[Math.max(0, Math.min(jornada, JORNADAS) - 1)];
    }

    /**
     * Devuelve el final al que va el jugador con los aciertos que lleva, o null
     * si todavía no ha decidido sobre nadie.
     *
     * @return el final que le tocaría si la historia terminara ahora, o null
     */
    public Final getFinalProbable() {
        return decisiones() == 0 ? null : getFinal();
    }

    /**
     * Devuelve la jornada actual, o null si todavía no se confirma su avión.
     *
     * @return la jornada actual, o null si todavía no se confirma su avión
     */
    public Jornada getJornada() {
        return activa && jornadas.longitud() == numero ? jornadas.obtener(numero - 1) : null;
    }

    /**
     * Devuelve cuántas jornadas ya empezaron (con su avión confirmado).
     *
     * @return cuántas jornadas ya empezaron
     */
    public int cantidadJornadas() {
        return jornadas.longitud();
    }

    /**
     * Devuelve una de las jornadas que ya empezaron.
     *
     * @param k la posición, desde 0 (la primera jornada)
     * @return esa jornada
     */
    public Jornada jornada(int k) {
        return jornadas.obtener(k);
    }

    /**
     * Devuelve cuántos pasajeros de la muestra faltan por llegar a la fila de migración.
     *
     * @return cuántos faltan (0 si no es la etapa de migración)
     */
    public int porLlegarAMigracion() {
        return etapa == Etapa.MIGRACION ? getJornada().porLlegar() : 0;
    }

    /**
     * Devuelve sobre cuántos pasajeros de la muestra falta decidir: los que
     * no han llegado, los de la fila y el de la ventanilla.
     *
     * @return cuántos faltan (0 si no es la etapa de migración)
     */
    public int faltanEnMigracion() {
        if (etapa != Etapa.MIGRACION) {
            return 0;
        }
        return getJornada().porLlegar() + migracion.personasEnFila() + (migracion.getEnVentanilla() != null ? 1 : 0);
    }

    /**
     * Devuelve true si ahora no se puede cambiar el avión, porque su jornada ya empezó.
     *
     * @return true durante la migración y el abordaje de una jornada
     */
    public boolean avionBloqueado() {
        return activa && (etapa == Etapa.MIGRACION || etapa == Etapa.ABORDAJE);
    }

    /**
     * Devuelve qué hay que hacer ahora, por ejemplo "Elige el avión en Asientos y confírmalo en Historia".
     *
     * @return qué hay que hacer ahora
     */
    public String pendiente() {
        if (!activa) {
            return "Empieza la historia en la sección Historia";
        }
        return switch (etapa) {
            case ASIENTOS -> asientos.hayModelo()
                    ? "Confirma el avión con «Confirmar y seguir», en Asientos"
                    : "Elige el avión en Asientos y pulsa «Confirmar y seguir»";
            case MIGRACION -> "Atiende a los pasajeros en Migración: faltan " + faltanEnMigracion() + " de "
                    + getJornada().tamanoMuestra();
            case ABORDAJE -> abordaje.hayPasajeros()
                    ? "Los pasajeros están subiendo en Abordaje"
                    : "Ve a Abordaje: los pasajeros llegan y suben solos";
            case BALANCE -> numero == JORNADAS
                    ? "La última jornada terminó: mira el balance y pasa al final"
                    : "La jornada terminó: mira el balance y pasa a la siguiente";
            case FINAL -> "La historia terminó: puedes empezarla de nuevo o volver al modo libre";
        };
    }

    /**
     * Devuelve cuántas decisiones tomó el oficial en todas las jornadas,
     * contando las de la migración que está en curso.
     *
     * @return cuántas decisiones tomó el oficial
     */
    public int decisiones() {
        int d = etapa == Etapa.MIGRACION ? migracion.getAciertos() + migracion.getErrores() : 0;
        for (int k = 0; k < jornadas.longitud(); k++) {
            d += jornadas.obtener(k).getAciertos() + jornadas.obtener(k).getErrores();
        }
        return d;
    }

    /**
     * Devuelve cuántas decisiones correctas tomó el oficial en todas las
     * jornadas, contando las de la migración que está en curso.
     *
     * @return cuántas decisiones correctas tomó el oficial
     */
    public int aciertos() {
        int a = etapa == Etapa.MIGRACION ? migracion.getAciertos() : 0;
        for (int k = 0; k < jornadas.longitud(); k++) {
            a += jornadas.obtener(k).getAciertos();
        }
        return a;
    }

    /**
     * Devuelve el final que corresponde con los aciertos de todas las jornadas.
     *
     * @return el final de la historia
     */
    public Final getFinal() {
        int porcentaje = decisiones() == 0 ? 0 : Math.round(100f * aciertos() / decisiones());
        for (Final f : Final.values()) {
            if (porcentaje >= f.minimo) {
                return f;
            }
        }
        return Final.values()[Final.values().length - 1];
    }

    // --- Ayudantes ---

    /** Empieza la jornada número {@code numero} en la etapa de asientos. */
    private void empezarJornada() {
        etapa = Etapa.ASIENTOS;
        migracion.reiniciar(fecha());
        abordaje.vaciar();
        avisar();
    }

    private void verificarEtapa(Etapa esperada) {
        if (!activa) {
            throw new IllegalStateException("El modo historia no está activo: empiézalo en la sección Historia");
        }
        if (etapa != esperada) {
            throw new IllegalStateException("Ahora no: " + pendiente().substring(0, 1).toLowerCase() + pendiente().substring(1));
        }
    }

    private void avisar() {
        for (int k = 0; k < oyentes.longitud(); k++) {
            oyentes.obtener(k).run();
        }
    }
}
