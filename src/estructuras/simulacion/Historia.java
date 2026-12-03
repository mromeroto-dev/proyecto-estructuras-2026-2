package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.modelo.Destino;
import estructuras.modelo.Expediente;
import estructuras.modelo.Ruta;
import java.time.LocalDate;
import java.util.Random;

/**
 * Modo historia: tres jornadas seguidas en las que los módulos se encadenan.
 * Cada jornada (ver Jornada) pasa por estas etapas, en orden:
 *
 * 0. Índice (solo en la segunda y la tercera jornada): anoche se reinstaló el
 *    sistema y una rama del índice de destinos se cargó sin equilibrio y en
 *    un mal orden: en la segunda, de 5 a 7 destinos en orden alfabético o al
 *    revés (bastan rotaciones simples); en la tercera, de 6 a 9 en zigzag,
 *    saltando o en desorden (hacen falta rotaciones dobles). Hay que dejarlo
 *    equilibrado: rotando a mano, gratis, o llamando al técnico, que cobra
 *    por cada nivel de altura que le sobre.
 * 1. Destino: se elige a dónde va el vuelo en el mapa de rutas (un grafo).
 *    La ruta es la más corta en horas desde Bogotá (Dijkstra), y cada
 *    jornada amanecen algunas rutas cerradas (por una tormenta, una
 *    huelga...): hay que dar la vuelta por otro lado, con más escalas o más
 *    kilómetros. En cada escala se vuelve a cargar combustible.
 * 2. Pista: se elige la hora de salida. En las horas pico se venden más
 *    tiquetes, pero si la franja está llena el avión espera.
 * 3. Asientos: se elige el avión (modelo, filas y zonas), el precio de cada
 *    clase y el combustible, y se confirma. Los precios y la hora deciden
 *    cuántos tiquetes se venden.
 * 4. Migración: llega a la fila una muestra de los que compraron, del 5 % el
 *    primer día al 10 % el último.
 * 5. Abordaje: viajan los aprobados y la misma proporción del resto de lo
 *    vendido, en asientos al azar de cualquier clase. Al terminar, el avión
 *    sale a la pista (si llueve, aguanta la mitad) y despega en la primera
 *    franja con cupo.
 * 6. Vuelo: el minijuego (ver ModuloVuelo). Hay que esquivar los obstáculos
 *    que detecta el radar; cada jornada hay menos tiempo para reaccionar y
 *    vienen más. Cada obstáculo que tiene que esquivar el copiloto se cobra,
 *    y cada maniobra sin alerta gasta combustible: con eso se puede perder la
 *    reserva o no llegar.
 * 7. Balance: el resumen del día, con el combustible, el retraso y el dinero.
 *    Después sigue la próxima jornada y, tras la tercera, el final.
 *
 * La historia usa los mismos módulos que el modo libre: al empezar cada
 * jornada vacía la migración y el abordaje y arma un día nuevo en la pista,
 * y mientras dura no deja cambiar el avión, los precios ni el combustible.
 * La aerolínea empieza con un capital (Economia.CAPITAL_INICIAL) y cada
 * jornada le suma lo que se ganó. Por ahora el final depende solo de los
 * aciertos en migración; cuando lleguen los eventos, dependerá también del
 * dinero.
 */
public class Historia {

    /** Cuántas jornadas tiene la historia. */
    public static final int JORNADAS = 3;

    /** Las etapas de una jornada, en orden, y el final de la historia. */
    public enum Etapa {
        /** Arreglar el índice de destinos en Índice (solo en la segunda y la tercera jornada). */
        INDICE("Índice"),
        /** Elegir el destino (y con él la ruta) en Rutas. */
        DESTINO("Destino"),
        /** Elegir la hora de salida en Pista. */
        PISTA("Pista"),
        /** Elegir el avión, los precios y el combustible en Asientos, y confirmarlos. */
        ASIENTOS("Asientos"),
        /** Atender a la muestra de pasajeros en Migración. */
        MIGRACION("Migración"),
        /** Subir a los que viajan en Abordaje. */
        ABORDAJE("Abordaje"),
        /** Volar hasta el destino esquivando obstáculos, en Vuelo. */
        VUELO("Vuelo"),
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

    private final ModuloDestinos destinos;
    private final ModuloRutas rutas;
    private final ModuloPista pista;
    private final ModuloAsientos asientos;
    private final ModuloMigracion migracion;
    private final ModuloAbordaje abordaje;
    private final ModuloVuelo vuelo;
    private final GeneradorExpedientes expedientes;
    private final GeneradorPasajeros pasajeros;
    private final Random azar;
    private final Random azarPista;                    // aparte, para que el resto salga igual con la misma semilla
    private final Random azarIndice;                   // la rama que se avería y cómo
    private final Random azarVuelo;                    // los obstáculos del vuelo
    private final Random azarRutas;                    // las rutas que amanecen cerradas
    private final LocalDate fechaInicial;
    private final ConfiguracionHistoria configuracion = new ConfiguracionHistoria();
    private final Arreglo<Runnable> oyentes = new Arreglo<>();

    private boolean activa;
    private int numero;                                // la jornada actual, desde 1 (0 si no está activa)
    private Etapa etapa;                               // null si no está activa
    private Arreglo<Jornada> jornadas = new Arreglo<>(); // las de esta historia, desde que se confirma su avión

    // El arreglo del índice de la jornada actual (se le pasa a su Jornada al confirmar el avión)
    private boolean indiceAveriado;  // si la jornada empezó con el índice averiado
    private boolean tecnicoLlamado;
    private int nivelesCobrados;     // los niveles de más que tenía el índice cuando se llamó al técnico
    private long costoIndice;

    /**
     * Crea la historia sin empezar, sobre los módulos de la simulación. Conecta
     * la pista con los asientos: la hora de salida cambia cuántos tiquetes se venden.
     *
     * @param destinos  el módulo de destinos (su índice se avería)
     * @param rutas     el módulo de rutas (de ahí salen el destino y la ruta de cada jornada, y sus rutas se cierran)
     * @param pista     el módulo de la pista (de ahí sale la hora de salida y el retraso)
     * @param asientos  el módulo de asientos (de ahí salen el avión, los precios y el combustible)
     * @param migracion el módulo de migración (sus probabilidades se usan para la muestra)
     * @param abordaje  el módulo de abordaje
     * @param vuelo     el módulo del vuelo (el minijuego, después del abordaje)
     */
    public Historia(ModuloDestinos destinos, ModuloRutas rutas, ModuloPista pista, ModuloAsientos asientos,
            ModuloMigracion migracion, ModuloAbordaje abordaje, ModuloVuelo vuelo) {
        this(destinos, rutas, pista, asientos, migracion, abordaje, vuelo,
                new GeneradorExpedientes(migracion.getConfiguracion()), new GeneradorPasajeros(), new Random(),
                new Random(), new Random(), new Random(), new Random());
    }

    /**
     * Crea una historia reproducible: con una semilla fija salen siempre las
     * mismas muestras, los mismos manifiestos y los mismos días en la pista
     * (útil para probar).
     *
     * @param destinos  el módulo de destinos
     * @param rutas     el módulo de rutas
     * @param pista     el módulo de la pista
     * @param asientos  el módulo de asientos
     * @param migracion el módulo de migración
     * @param abordaje  el módulo de abordaje
     * @param vuelo     el módulo del vuelo
     * @param semilla   la semilla de los generadores de números aleatorios
     */
    public Historia(ModuloDestinos destinos, ModuloRutas rutas, ModuloPista pista, ModuloAsientos asientos,
            ModuloMigracion migracion, ModuloAbordaje abordaje, ModuloVuelo vuelo, long semilla) {
        this(destinos, rutas, pista, asientos, migracion, abordaje, vuelo,
                new GeneradorExpedientes(semilla, migracion.getConfiguracion()), new GeneradorPasajeros(semilla + 3),
                new Random(semilla + 4), new Random(semilla + 5), new Random(semilla + 6), new Random(semilla + 7),
                new Random(semilla + 8));
    }

    private Historia(ModuloDestinos destinos, ModuloRutas rutas, ModuloPista pista, ModuloAsientos asientos,
            ModuloMigracion migracion, ModuloAbordaje abordaje, ModuloVuelo vuelo, GeneradorExpedientes expedientes,
            GeneradorPasajeros pasajeros, Random azar, Random azarPista, Random azarIndice, Random azarVuelo,
            Random azarRutas) {
        this.destinos = destinos;
        this.rutas = rutas;
        this.pista = pista;
        this.asientos = asientos;
        this.migracion = migracion;
        this.abordaje = abordaje;
        this.vuelo = vuelo;
        this.expedientes = expedientes;
        this.pasajeros = pasajeros;
        this.azar = azar;
        this.azarPista = azarPista;
        this.azarIndice = azarIndice;
        this.azarVuelo = azarVuelo;
        this.azarRutas = azarRutas;
        this.fechaInicial = migracion.getFecha();
        asientos.setFactorDemanda(pista::factorDemanda);
        asientos.setFactorConfianza(this::factorConfianza);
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
     * Empieza la historia (o la vuelve a empezar) en la etapa de destino de
     * la primera jornada. Vacía la migración y el abordaje, y deja el índice
     * de destinos equilibrado.
     */
    public void empezar() {
        activa = true;
        jornadas = new Arreglo<>();
        numero = 1;
        destinos.recargarIndice();
        empezarJornada();
    }

    /**
     * Sale de la historia y vuelve al modo libre, con la migración y el
     * abordaje vacíos, la pista como al principio, todas las rutas abiertas y
     * el índice equilibrado.
     */
    public void salir() {
        activa = false;
        jornadas = new Arreglo<>();
        numero = 0;
        etapa = null;
        migracion.reiniciar(fechaInicial);
        abordaje.vaciar();
        vuelo.cancelar();
        pista.reiniciar();
        rutas.abrirTodas();
        if (!destinos.getIndice().isAutomatico()) {
            destinos.recargarIndice();
        }
        avisar();
    }

    /**
     * Llama al técnico para que termine de equilibrar el índice. Cobra según
     * los niveles de altura que le sobren al índice ahora (lo que ya se rotó a
     * mano, se ahorra). Después, sus pasos se hacen con
     * ModuloDestinos.pasoDelTecnico, y revisar pasa al destino cuando terminen.
     *
     * @return lo que cobra
     * @throws IllegalStateException si no es la etapa del índice o ya se le llamó
     */
    public long llamarTecnico() {
        verificarEtapa(Etapa.INDICE);
        if (tecnicoLlamado) {
            throw new IllegalStateException("El técnico ya está trabajando en el índice");
        }
        tecnicoLlamado = true;
        nivelesCobrados = destinos.nivelesDeMas();
        costoIndice = Economia.costoTecnicoConTarifa(nivelesCobrados, tecnicoPorNivel());
        avisar();
        return costoIndice;
    }

    /**
     * Confirma el destino elegido en Rutas (con su ruta) y pasa a la etapa de
     * la pista. Los precios de cada clase quedan en los de referencia de ese
     * destino (después se pueden cambiar en Asientos).
     *
     * @return el destino de la jornada
     * @throws IllegalStateException si no es la etapa de destino o el destino no tiene ruta
     */
    public Destino confirmarDestino() {
        verificarEtapa(Etapa.DESTINO);
        if (rutas.getRuta() == null) {
            throw new IllegalStateException(rutas.sinCamino(destinos.getDestino()) + ": elige otro destino");
        }
        asientos.ponerPreciosDe(destinos.getDestino());
        etapa = Etapa.PISTA;
        avisar();
        return destinos.getDestino();
    }

    /**
     * Confirma la hora de salida pedida en la Pista y pasa a la etapa de asientos.
     *
     * @return la franja pedida
     * @throws IllegalStateException si no es la etapa de la pista
     */
    public int confirmarHorario() {
        verificarEtapa(Etapa.PISTA);
        etapa = Etapa.ASIENTOS;
        avisar();
        return pista.getPedida();
    }

    /**
     * Confirma el avión, los precios y el combustible que están en Asientos, y
     * empieza la migración: se venden los tiquetes y se arma la muestra.
     *
     * @return la jornada que empieza
     * @throws IllegalStateException si no es la etapa de asientos, si no hay un avión con asientos, si
     *                               no le cabe el combustible para llegar con los que compraron, si no
     *                               tiene combustible o si no se vendió ningún tiquete
     */
    public Jornada confirmarAvion() {
        verificarEtapa(Etapa.ASIENTOS);
        if (!asientos.hayModelo()) {
            throw new IllegalStateException("Primero elige un modelo de avión en la sección Asientos");
        }
        if (asientos.capacidad() == 0) {
            throw new IllegalStateException("El avión no tiene asientos: crea al menos una fila en Asientos");
        }
        Destino destino = destinos.getDestino();
        Ruta ruta = rutas.getRuta();
        if (ruta == null) {
            throw new IllegalStateException(rutas.sinCamino(destino));
        }
        int necesarios = Economia.litrosNecesarios(asientos.getModelo(), ruta, asientos.vendidos(destino),
                asientos.capacidad());
        if (necesarios > asientos.getModelo().tanque()) {
            int largo = ruta.tramoMasLargo();
            throw new IllegalStateException("El " + asientos.getModelo().nombre() + " no llega a "
                    + ruta.parada(largo + 1).ciudad() + (ruta.esDirecta() ? "" : " (desde " + ruta.parada(largo).ciudad()
                    + ", el tramo más largo)") + ": con los tiquetes vendidos necesita " + necesarios + " L y le caben "
                    + asientos.getModelo().tanque() + ". Elige un avión más grande o sube los precios");
        }
        if (asientos.getLitros() == 0) {
            throw new IllegalStateException("El avión no tiene combustible: cárgalo en Asientos");
        }
        if (asientos.vendidos(destino) == 0) {
            throw new IllegalStateException("Con estos precios no se vende ni un tiquete: bájalos en Asientos (nadie paga"
                    + " mucho más que el precio de referencia)");
        }
        Jornada j = new Jornada(numero, fecha(), asientos, ruta, porcentajeMuestra(), expedientes, pasajeros, azar);
        j.anotarHorario(pista.getPedida(), pista.factorDemanda());
        j.anotarConfianza(factorConfianza());
        if (indiceAveriado) {
            j.anotarIndice(destinos.getAveria(), destinos.getRotacionesAMano(), destinos.getRotacionesDelTecnico(),
                    nivelesCobrados, costoIndice);
        }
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
     * del índice al destino cuando el índice quedó equilibrado (y se enciende
     * su equilibrio automático), de migración a abordaje cuando ya se decidió
     * sobre toda la muestra, de abordaje al vuelo cuando ya subieron todos
     * (entonces el avión despega) y del vuelo al balance cuando llega. La GUI
     * lo llama después de cada acción en esos módulos.
     *
     * @return true si cambió de etapa
     */
    public boolean revisar() {
        if (!activa) {
            return false;
        }
        if (etapa == Etapa.INDICE && destinos.encenderEquilibrio()) {
            etapa = Etapa.DESTINO;
            avisar();
            return true;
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
            j.despegar(pista, azarPista);
            j.volar(vuelo, azarVuelo);
            etapa = Etapa.VUELO;
            avisar();
            return true;
        }
        if (etapa == Etapa.VUELO && vuelo.isTerminado()) {
            j.aterrizar(vuelo);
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
    public int porcentajeMuestra(int jornada) {
        return configuracion.getMuestra(jornada);
    }

    /**
     * Devuelve lo que cobra el técnico del índice por cada nivel de altura de más en la jornada actual.
     *
     * @return en pesos (ver ConfiguracionHistoria)
     */
    public long tecnicoPorNivel() {
        return configuracion.getTecnico(numero);
    }

    /**
     * Devuelve la dificultad de cada jornada (la muestra de migración y el
     * índice averiado), que se ajusta en Configuración y aplica desde la próxima jornada.
     *
     * @return la configuración de la historia
     */
    public ConfiguracionHistoria getConfiguracion() {
        return configuracion;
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
        return activa && (etapa == Etapa.MIGRACION || etapa == Etapa.ABORDAJE || etapa == Etapa.VUELO);
    }

    /**
     * Devuelve true si ahora no se puede cambiar el destino del vuelo: en la
     * historia, solo se elige en la etapa de destino.
     *
     * @return true si la historia está activa y no es la etapa de destino
     */
    public boolean destinoBloqueado() {
        return activa && etapa != Etapa.DESTINO;
    }

    /**
     * Devuelve true si ahora no se puede cambiar el catálogo de destinos
     * (agregar o borrar aeropuertos): en la historia, solo mientras se elige
     * el destino (antes, el índice puede estar averiado; después, el vuelo ya tiene su ruta).
     *
     * @return true si la historia está activa y no es la etapa de destino
     */
    public boolean catalogoBloqueado() {
        return activa && etapa != Etapa.DESTINO;
    }

    /**
     * Devuelve true si ahora no se puede cambiar la hora de salida: en la
     * historia, solo se elige en la etapa de la pista.
     *
     * @return true si la historia está activa y no es la etapa de la pista
     */
    public boolean horarioBloqueado() {
        return activa && etapa != Etapa.PISTA;
    }

    /**
     * Devuelve true si la jornada actual empezó con el índice averiado.
     *
     * @return true en la segunda y la tercera jornada
     */
    public boolean isIndiceAveriado() {
        return activa && indiceAveriado;
    }

    /**
     * Devuelve true si en esta jornada ya se llamó al técnico del índice.
     *
     * @return true si ya se le llamó
     */
    public boolean isTecnicoLlamado() {
        return activa && tecnicoLlamado;
    }

    /**
     * Devuelve lo que cobraría el técnico si se le llamara ahora (o lo que
     * cobró, si ya se le llamó).
     *
     * @return el costo del técnico, en pesos
     */
    public long costoTecnico() {
        return tecnicoLlamado ? costoIndice : Economia.costoTecnicoConTarifa(destinos.nivelesDeMas(), tecnicoPorNivel());
    }

    /**
     * Devuelve cuánto se vende por la confianza de la gente en esta jornada:
     * si la anterior terminó en un aterrizaje de emergencia, la noticia
     * espanta a los clientes y se vende menos (ver Economia.MALA_PRENSA).
     * Fuera del modo historia, o sin emergencia, es 1.
     *
     * @return el factor (1 = normal, 0,8 = un 20 % menos)
     */
    public double factorConfianza() {
        if (!activa || numero < 2 || jornadas.longitud() < numero - 1) {
            return 1.0;
        }
        Jornada anterior = jornadas.obtener(numero - 2);
        return anterior.yaVolo() && anterior.getLlegada() == Jornada.Llegada.EMERGENCIA ? 1 - Economia.MALA_PRENSA : 1.0;
    }

    /**
     * Devuelve con cuánta plata va la aerolínea: el capital inicial más lo que
     * se ganó (o perdió) en las jornadas terminadas.
     *
     * @return la caja, en pesos
     */
    public long caja() {
        long caja = Economia.CAPITAL_INICIAL;
        for (int k = 0; k < jornadas.longitud(); k++) {
            if (jornadas.obtener(k).isTerminada()) {
                caja += jornadas.obtener(k).ganancia();
            }
        }
        return caja;
    }

    /**
     * Devuelve qué hay que hacer ahora, por ejemplo "Elige el avión en Asientos y pulsa «Confirmar y seguir»".
     *
     * @return qué hay que hacer ahora
     */
    public String pendiente() {
        if (!activa) {
            return "Empieza la historia en la sección Historia";
        }
        return switch (etapa) {
            case INDICE -> tecnicoLlamado
                    ? "El técnico está equilibrando el índice de destinos"
                    : "Arregla el índice de destinos en Índice: rótalo a mano o llama al técnico";
            case DESTINO -> "Elige a dónde va el vuelo en Rutas y pulsa «Elegir y seguir»";
            case PISTA -> "Elige la hora de salida en Pista y pulsa «Confirmar y seguir»";
            case ASIENTOS -> asientos.hayModelo()
                    ? "Confirma el avión con «Confirmar y seguir», en Asientos"
                    : "Elige el avión en Asientos y pulsa «Confirmar y seguir»";
            case MIGRACION -> "Atiende a los pasajeros en Migración: faltan " + faltanEnMigracion() + " de "
                    + getJornada().tamanoMuestra();
            case ABORDAJE -> abordaje.hayPasajeros()
                    ? "Los pasajeros están subiendo en Abordaje"
                    : "Ve a Abordaje: los pasajeros llegan y suben solos";
            case VUELO -> "Vuela hasta " + getJornada().getDestino().ciudad() + " en Vuelo: esquiva lo que detecte el radar";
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

    /**
     * Empieza la jornada número {@code numero}: un día nuevo en la pista y, en
     * la segunda y la tercera, el índice averiado (la primera empieza en el destino).
     */
    private void empezarJornada() {
        migracion.reiniciar(fecha());
        abordaje.vaciar();
        vuelo.cancelar();
        pista.nuevoDia(numero, azarPista);
        rutas.cerrarAlAzar(configuracion.getRutasCerradas(numero), azarRutas);
        tecnicoLlamado = false;
        nivelesCobrados = 0;
        costoIndice = 0;
        indiceAveriado = numero >= ConfiguracionHistoria.PRIMERA_CON_INDICE;
        if (indiceAveriado) {
            // La segunda, una rama corta en línea recta; la tercera, más larga y con curvas (rotaciones dobles)
            ModuloDestinos.Averia[] posibles = numero == 2
                    ? new ModuloDestinos.Averia[] {ModuloDestinos.Averia.ALFABETICA, ModuloDestinos.Averia.INVERSA}
                    : new ModuloDestinos.Averia[] {ModuloDestinos.Averia.ZIGZAG, ModuloDestinos.Averia.SALTEADA,
                        ModuloDestinos.Averia.AL_AZAR};
            ModuloDestinos.Averia tipo = posibles[azarIndice.nextInt(posibles.length)];
            destinos.averiarIndice(tipo, configuracion.getRamaMinima(numero), configuracion.getRamaMaxima(numero), azarIndice);
            etapa = Etapa.INDICE;
        } else {
            etapa = Etapa.DESTINO;
        }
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
