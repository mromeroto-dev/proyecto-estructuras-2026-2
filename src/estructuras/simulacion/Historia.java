package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.modelo.Destino;
import estructuras.modelo.Expediente;
import estructuras.modelo.Grupo;
import estructuras.modelo.Ruta;
import estructuras.simulacion.ModuloMigracion.ResultadoDecision;
import java.time.LocalDate;
import java.util.Random;

/**
 * La historia (el juego): cinco ciclos seguidos en los que los módulos se
 * encadenan. Cada ciclo es una jornada (ver Jornada) y pasa por estas etapas,
 * que son los puestos del juego, en orden:
 *
 * 0. Índice: anoche se reinstaló el sistema y una rama del índice de destinos
 *    se cargó sin equilibrio y en un mal orden: en el primer ciclo, que es el
 *    tutorial, 3 destinos (basta una rotación); en el segundo, de 5 a 7 en
 *    orden alfabético o al revés (bastan rotaciones simples); desde el
 *    tercero, en zigzag, saltando o en desorden (hacen falta rotaciones
 *    dobles). Hay que dejarlo equilibrado: rotando a mano, gratis, o llamando
 *    al técnico, que cobra por cada nivel de altura que le sobre.
 * 1. Destino: se elige a dónde va el vuelo en el mapa de rutas (un grafo).
 *    La ruta es la más corta en horas desde Bogotá (Dijkstra), y cada
 *    ciclo amanecen algunas rutas cerradas (por una tormenta, una
 *    huelga...): hay que dar la vuelta por otro lado, con más escalas o más
 *    kilómetros. En cada escala se vuelve a cargar combustible.
 * 2. Pista: se elige la hora de salida. En las horas pico se venden más
 *    tiquetes, pero si la franja está llena el avión espera.
 * 3. Asientos: se elige el avión (modelo, filas y zonas), el precio de cada
 *    clase y el combustible, y se confirma. Los precios y la hora deciden
 *    cuántos tiquetes se venden.
 * 4. Migración: llega a la fila una muestra de los que compraron, del 4 % el
 *    primer día al 10 % el último.
 * 5. Abordaje: viajan los aprobados y la misma proporción del resto de lo
 *    vendido, en asientos al azar de cualquier clase. Al terminar, el avión
 *    sale a la pista (si llueve, aguanta la mitad) y despega en la primera
 *    franja con cupo.
 * 6. Vuelo: el minijuego (ver ModuloVuelo). Hay que esquivar los obstáculos
 *    que detecta el radar; cada ciclo hay menos tiempo para reaccionar y
 *    vienen más. Cada obstáculo que tiene que esquivar el copiloto se cobra,
 *    y cada maniobra sin alerta gasta combustible: con eso se puede perder la
 *    reserva o no llegar.
 * 7. Balance: el resumen del día, con el combustible, el retraso y el dinero.
 *    Después sigue el próximo ciclo y, tras el quinto, el final.
 *
 * La historia usa los mismos módulos que la consola, pero cada partida tiene
 * los suyos (ver Partida): al empezar cada ciclo vacía la migración y el
 * abordaje y arma un día nuevo en la pista, y mientras dura no deja cambiar el
 * avión, los precios ni el combustible. La aerolínea empieza con un capital
 * (Economia.CAPITAL_INICIAL) y cada ciclo le suma lo que se ganó. El final
 * depende de los aciertos en migración, de lo que quede en los libros (la caja
 * sin la plata de Atigrardo que no se ha declarado) y de los encargos: la gente
 * que Atigrardo pide dejar pasar y las visitas de la DIAN, que se mezclan en la
 * fila de migración (ver Encargos). Solo hay encargos si se ponen con
 * setEncargos (los pone la partida). Cada ciclo empieza con el noticiero, que
 * dice a quiénes se les pide visa (ver Noticiero, que también pone la partida).
 *
 * La partida se guarda al empezar cada ciclo. Al retomarla, el ciclo empieza
 * otra vez desde el índice, con los mismos eventos: en una partida, el azar de
 * cada ciclo sale de la semilla de la partida y del número del ciclo.
 */
public class Historia {

    /** Cuántos ciclos (jornadas) tiene la historia. */
    public static final int JORNADAS = ConfiguracionHistoria.JORNADAS;

    /** Las etapas de una jornada, en orden, y el final de la historia. */
    public enum Etapa {
        /** Arreglar el índice de destinos en Índice. */
        INDICE("Índice"),
        /** Elegir el destino (y con él la ruta) en Rutas. */
        DESTINO("Rutas"),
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
        /** Terminaron los cinco ciclos. */
        FINAL("Final");

        /** Los puestos: las etapas que se juegan, en orden (las otras dos son el resumen y el final). */
        private static final Etapa[] PUESTOS = {INDICE, DESTINO, PISTA, ASIENTOS, MIGRACION, ABORDAJE, VUELO};

        private final String nombre;

        Etapa(String nombre) {
            this.nombre = nombre;
        }

        /**
         * Devuelve los puestos del juego: las etapas que se juegan, en orden
         * (el balance y el final no son puestos).
         *
         * @return los siete puestos
         */
        public static Etapa[] puestos() {
            return PUESTOS.clone();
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
     * Los finales posibles. Cuál toca lo decide ArbolFinales, que mira en este
     * orden: si la sospecha llegó al tope, el de la DIAN; con los favores que
     * hacen falta, el del socio (ver Encargos); con muchos errores en
     * migración, el despido; si los libros quedaron en rojo, la quiebra; con
     * los aciertos del ascenso y más plata en los libros que al empezar, la
     * gerencia; y si no, según los aciertos, el ascenso o seguir.
     */
    public enum Final {
        /** Los aciertos del ascenso y, además, más plata en los libros que al empezar. */
        GERENCIA(-1, "Gerencia general", Simulador.AEROLINEA + " te nombra gerente general: migración en orden y más plata "
                + "que al empezar. Nadie sabe cómo lo hiciste."),
        /** 85 % de aciertos o más. */
        ASCENSO(85, "Ascenso", "La gerencia de " + Simulador.AEROLINEA
                + " te asciende a la jefatura de migración: casi no se te escapó nada."),
        /** Del 60 % al 84 % de aciertos. */
        SIGUES(60, "Sigues en tu puesto", "Tuviste tus errores, pero " + Simulador.AEROLINEA
                + " te mantiene en la ventanilla. Mañana sale otro vuelo."),
        /** Menos del 60 % de aciertos. */
        DESPIDO(0, "Despido", "Demasiados errores en migración: " + Simulador.AEROLINEA
                + " prescinde de tus servicios."),
        /** Los libros terminaron en rojo. */
        QUIEBRA(-1, "Quiebra", "Los libros de " + Simulador.AEROLINEA
                + " cerraron en rojo: se venden las sillas, los aviones y hasta la cafetera."),
        /** Le hizo a Atigrardo los favores que hacían falta, sin que la DIAN lo descubriera. */
        SOCIO(-1, "Socio de Atigrardo", "Atigrardo te deja media " + Simulador.AEROLINEA
                + " a tu nombre. Media. Los papeles los firmas tú."),
        /** La sospecha de la DIAN llegó al tope. */
        DIAN(-1, "La DIAN cierra", "La DIAN sella las oficinas de " + Simulador.AEROLINEA
                + ": demasiada plata sin explicación.");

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
         * @return el porcentaje mínimo de aciertos, de 0 a 100 (-1 si no depende de los aciertos)
         */
        public int getMinimo() {
            return minimo;
        }

        /**
         * Devuelve la condición en pocas palabras, por ejemplo "≥ 85 %" o "60–84 %".
         *
         * @return el rango de aciertos de este final, o lo que lo causa
         */
        public String getCondicion() {
            return switch (this) {
                case GERENCIA -> "≥ " + ASCENSO.minimo + " % y terminar ganando";
                case ASCENSO -> "≥ " + minimo + " %";
                case SIGUES -> minimo + "–" + (ASCENSO.minimo - 1) + " %";
                case DESPIDO -> "< " + SIGUES.minimo + " %";
                case QUIEBRA -> "los libros en rojo";
                case SOCIO -> "casi todos los favores";
                case DIAN -> "sospecha al 100 %";
            };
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
    private LocalDate fechaInicial;
    private final ConfiguracionHistoria configuracion = new ConfiguracionHistoria();
    private final Arreglo<Runnable> oyentes = new Arreglo<>();

    private boolean activa;
    private int numero;                                // el ciclo actual, desde 1 (0 si no está activa)
    private Etapa etapa;                               // null si no está activa
    private Jornada jornada;                           // la del ciclo actual, o null si todavía no se confirma su avión
    private Arreglo<ResumenCiclo> resumenes = new Arreglo<>(); // los ciclos terminados, en orden (el actual, desde el balance)
    private Encargos encargos;                         // los de Atigrardo y la DIAN, o null si no hay
    private Noticiero noticiero;                       // el de cada ciclo, o null si no hay
    private Noticiero.Emision emision;                 // la del ciclo actual, o null
    private boolean conSemilla;                        // si el azar de cada ciclo sale de la semilla (en una partida)
    private long semilla;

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
        migracion.getVisados().setDestino(() -> destinos.getDestino().pais());
        expedientes.setVisados(migracion.getVisados());
    }

    /**
     * Pone el noticiero, que cada ciclo dice a quiénes se les pide visa (desde el próximo ciclo que empiece).
     *
     * @param noticiero el noticiero, o null para jugar sin él, con las visas de siempre
     */
    public void setNoticiero(Noticiero noticiero) {
        this.noticiero = noticiero;
    }

    /**
     * Devuelve la emisión del noticiero del ciclo actual.
     *
     * @return la emisión, o null si se juega sin noticiero
     */
    public Noticiero.Emision getEmision() {
        return emision;
    }

    /**
     * Pone los encargos de Atigrardo y las visitas de la DIAN (desde el próximo ciclo que empiece).
     *
     * @param encargos los encargos, o null para jugar sin ellos
     */
    public void setEncargos(Encargos encargos) {
        this.encargos = encargos;
    }

    /**
     * Devuelve los encargos de Atigrardo y las visitas de la DIAN.
     *
     * @return los encargos, o null si se juega sin ellos
     */
    public Encargos getEncargos() {
        return encargos;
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
     * Empieza la historia (o la vuelve a empezar) desde el primer ciclo, con
     * el azar de siempre. Vacía la migración y el abordaje, y parte del índice
     * de destinos equilibrado.
     */
    public void empezar() {
        conSemilla = false;
        empezarDesde(1, new Arreglo<>());
    }

    /**
     * Empieza (o retoma) la historia de una partida: los ciclos ya terminados
     * quedan como están en sus resúmenes, y empieza el siguiente. Con la misma
     * semilla, cada ciclo trae siempre los mismos eventos.
     *
     * @param semilla   la semilla de la partida
     * @param primerDia la fecha del primer ciclo
     * @param pasados   los resúmenes de los ciclos terminados, en orden (vacío en una partida nueva)
     * @throws IllegalArgumentException si ya están terminados todos los ciclos
     */
    public void continuar(long semilla, LocalDate primerDia, Arreglo<ResumenCiclo> pasados) {
        if (pasados.longitud() >= JORNADAS) {
            throw new IllegalArgumentException("Esta partida ya terminó sus " + JORNADAS + " ciclos");
        }
        conSemilla = true;
        this.semilla = semilla;
        fechaInicial = primerDia;
        empezarDesde(pasados.longitud() + 1, pasados);
    }

    /**
     * Vuelve a empezar el ciclo actual, desde el índice (en una partida, con
     * los mismos eventos). Lo que se hizo en él se pierde.
     *
     * @throws IllegalStateException si la historia no está en un ciclo
     */
    public void reiniciarCiclo() {
        if (!activa || etapa == Etapa.FINAL) {
            throw new IllegalStateException("No hay ningún ciclo en curso");
        }
        Arreglo<ResumenCiclo> pasados = new Arreglo<>();
        for (int k = 0; k < numero - 1; k++) {
            pasados.agregar(resumenes.obtener(k));
        }
        empezarDesde(numero, pasados);
    }

    private void empezarDesde(int ciclo, Arreglo<ResumenCiclo> pasados) {
        activa = true;
        resumenes = new Arreglo<>();
        for (int k = 0; k < pasados.longitud(); k++) {
            resumenes.agregar(pasados.obtener(k));
        }
        numero = ciclo;
        destinos.recargarIndice();
        empezarJornada();
    }

    /**
     * Sale de la historia: la migración y el abordaje quedan vacíos, la pista
     * como al principio, todas las rutas abiertas y el índice equilibrado.
     */
    public void salir() {
        activa = false;
        resumenes = new Arreglo<>();
        jornada = null;
        numero = 0;
        etapa = null;
        emision = null;
        migracion.getVisados().poner(Visados.porDefecto());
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
            throw new IllegalStateException("Primero elige un avión");
        }
        if (asientos.capacidad() == 0) {
            throw new IllegalStateException("El avión no tiene asientos: crea al menos una fila");
        }
        Destino destino = destinos.getDestino();
        Ruta ruta = rutas.getRuta();
        if (ruta == null) {
            throw new IllegalStateException(rutas.sinCamino(destino));
        }
        int necesarios = Economia.litrosNecesarios(asientos.getModelo(), ruta, asientos.vendidos(destino));
        if (necesarios > asientos.getModelo().tanque()) {
            int largo = ruta.tramoMasLargo();
            throw new IllegalStateException("El " + asientos.getModelo().nombre() + " no llega a "
                    + ruta.parada(largo + 1).ciudad() + (ruta.esDirecta() ? "" : " (desde " + ruta.parada(largo).ciudad()
                    + ", el tramo más largo)") + ": con los tiquetes vendidos necesita " + necesarios + " L y le caben "
                    + asientos.getModelo().tanque() + ". " + Economia.consejoNoLlega(asientos.getModelo(), ruta));
        }
        if (asientos.getLitros() == 0) {
            throw new IllegalStateException("El avión no tiene combustible: cárgalo antes de vender");
        }
        if (asientos.vendidos(destino) == 0) {
            throw new IllegalStateException("Con estos precios no se vende ni un tiquete: bájalos (nadie paga mucho más que"
                    + " el precio de referencia)");
        }
        sembrar();
        expedientes.setCiclo(numero);
        Jornada j = new Jornada(numero, fecha(), asientos, ruta, porcentajeMuestra(), configuracion.getTope(numero), expedientes,
                pasajeros, azar);
        j.anotarHorario(pista.getPedida(), pista.factorDemanda());
        j.ponerMulta(migracion.getConfiguracion().getMulta(numero));
        j.anotarConfianza(factorConfianza());
        if (indiceAveriado) {
            j.anotarIndice(destinos.getAveria(), destinos.getRotacionesAMano(), destinos.getRotacionesDelTecnico(),
                    nivelesCobrados, costoIndice);
        }
        jornada = j;
        migracion.reiniciar(fecha());
        abordaje.vaciar();
        if (encargos != null) {
            Random azarEncargos = conSemilla ? new Random(semilla + 7919L * numero + 12) : new Random();
            Arreglo<Expediente> especiales = encargos.llegan(fecha(), azarEncargos, migracion.getVisados());
            for (int k = 0; k < especiales.longitud(); k++) {
                j.colar(especiales.obtener(k), azarEncargos);
            }
        }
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
        if (etapa == Etapa.MIGRACION && encargos != null) {
            ModuloMigracion.EspecialAtendido atendido = migracion.siguienteEspecial();
            while (atendido != null) {
                encargos.resolver(atendido.expediente(), atendido.aprobado(), atendido.completo());
                atendido = migracion.siguienteEspecial();
            }
        }
        if (etapa == Etapa.MIGRACION && j.porLlegar() == 0 && migracion.personasEnFila() == 0
                && migracion.getEnVentanilla() == null) {
            j.cerrarMigracion(migracion);
            if (encargos != null) {
                j.anotarEncargos(encargos.getIngresos(), encargos.getDescuentos(), encargos.getPagosDian());
            }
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
            resumenes.agregar(new ResumenCiclo(j, negativos(), encargos));
            avisar();
            return true;
        }
        return false;
    }

    /**
     * Después del balance, pasa al siguiente ciclo o, si era el último, al
     * final de la historia.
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
     * Devuelve la dificultad de cada ciclo (la muestra de migración, el índice
     * averiado y las rutas cerradas), que se ajusta en Configuración y aplica
     * desde el próximo ciclo.
     *
     * @return la configuración de la historia
     */
    public ConfiguracionHistoria getConfiguracion() {
        return configuracion;
    }

    /**
     * Devuelve el final al que va el jugador con lo que lleva, o null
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
        return jornada;
    }

    /**
     * Devuelve los ciclos que ya terminaron, en orden (el actual está desde el balance).
     *
     * @return sus resúmenes
     */
    public Arreglo<ResumenCiclo> getResumenes() {
        return resumenes;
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
     * Devuelve true si ahora no se puede cambiar la hora de salida: en la
     * historia, solo se elige en la etapa de la pista.
     *
     * @return true si la historia está activa y no es la etapa de la pista
     */
    public boolean horarioBloqueado() {
        return activa && etapa != Etapa.PISTA;
    }

    /**
     * Devuelve true si el ciclo actual empezó con el índice averiado.
     *
     * @return true si el índice amaneció averiado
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
        if (!activa || numero < 2 || resumenes.longitud() < numero - 1) {
            return 1.0;
        }
        return resumenes.obtener(numero - 2).isEmergencia() ? 1 - Economia.MALA_PRENSA : 1.0;
    }

    /**
     * Devuelve con cuánta plata va la aerolínea: el capital inicial más lo que
     * se ganó (o perdió) en las jornadas terminadas.
     *
     * @return la caja, en pesos
     */
    public long caja() {
        long caja = Economia.CAPITAL_INICIAL;
        for (int k = 0; k < resumenes.longitud(); k++) {
            caja += resumenes.obtener(k).getGanancia();
        }
        return caja;
    }

    /**
     * Devuelve lo que hay en los libros: la caja sin la plata de Atigrardo que no
     * se ha declarado (ver Encargos). Es la que cuenta para el final.
     *
     * @return lo que hay en los libros, en pesos (negativo si están en rojo)
     */
    public long enLibros() {
        return enLibros(resumenes, resumenes.longitud());
    }

    /**
     * Devuelve lo que había en los libros después de unos ciclos (sirve también
     * para las partidas guardadas).
     *
     * @param ciclos  los ciclos terminados, en orden
     * @param cuantos cuántos se cuentan, desde el primero
     * @return el capital inicial más lo que se ganó en ellos, sin la plata que faltaba por declarar
     */
    static long enLibros(Arreglo<ResumenCiclo> ciclos, int cuantos) {
        long total = Economia.CAPITAL_INICIAL;
        for (int k = 0; k < cuantos; k++) {
            total += ciclos.obtener(k).getGanancia();
        }
        return cuantos == 0 ? total : total - ciclos.obtener(cuantos - 1).getSucia();
    }

    /**
     * Indica si los libros quedaron en rojo en el último ciclo terminado (y en el anterior no lo estaban).
     *
     * @return true si acaban de quedar en rojo
     */
    public boolean quedoEnRojo() {
        int n = resumenes.longitud();
        return n > 0 && enLibros(resumenes, n) < 0 && enLibros(resumenes, n - 1) >= 0;
    }

    /**
     * Indica si los libros salieron del rojo en el último ciclo terminado.
     *
     * @return true si antes estaban en rojo y ya no
     */
    public boolean salioDelRojo() {
        int n = resumenes.longitud();
        return n > 0 && enLibros(resumenes, n) >= 0 && enLibros(resumenes, n - 1) < 0;
    }

    /**
     * Devuelve qué hay que hacer ahora, por ejemplo "Elige el avión en Asientos y pulsa «Confirmar y seguir»".
     *
     * @return qué hay que hacer ahora
     */
    public String pendiente() {
        if (!activa) {
            return "No hay ninguna partida en curso";
        }
        return switch (etapa) {
            case INDICE -> tecnicoLlamado
                    ? "El técnico está equilibrando el índice de destinos"
                    : "Arregla el índice de destinos: rótalo a mano o llama al técnico";
            case DESTINO -> "Elige en el mapa a dónde va el vuelo";
            case PISTA -> "Elige la hora de salida";
            case ASIENTOS -> asientos.hayModelo() ? "Deja listos los precios y el combustible, y confirma el avión"
                    : "Elige el avión";
            case MIGRACION -> "Atiende a los pasajeros en migración: faltan " + faltanEnMigracion() + " de "
                    + (getJornada().tamanoMuestra() + getJornada().getEspeciales());
            case ABORDAJE -> abordaje.hayPasajeros() ? "Los pasajeros están subiendo"
                    : "Los pasajeros van a llegar y a subir solos";
            case VUELO -> "Vuela hasta " + getJornada().getDestino().ciudad() + ": esquiva lo que detecte el radar";
            case BALANCE -> numero == JORNADAS
                    ? "El último ciclo terminó: mira el balance y pasa al final"
                    : "El ciclo terminó: mira el balance y pasa al siguiente";
            case FINAL -> "La historia terminó";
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
        if (jornada != null && !jornada.isTerminada()) {
            d += jornada.getAciertos() + jornada.getErrores(); // 0 hasta que se cierra su migración
        }
        for (int k = 0; k < resumenes.longitud(); k++) {
            d += resumenes.obtener(k).getAciertos() + resumenes.obtener(k).getErrores();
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
        if (jornada != null && !jornada.isTerminada()) {
            a += jornada.getAciertos();
        }
        for (int k = 0; k < resumenes.longitud(); k++) {
            a += resumenes.obtener(k).getAciertos();
        }
        return a;
    }

    /**
     * Devuelve cuántos favores se le han hecho a Atigrardo en toda la partida,
     * contando los del ciclo en curso (ver Encargos).
     *
     * @return los recomendados que pasaron con todo
     */
    public int favores() {
        int f = encargos == null || cicloResumido() ? 0 : encargos.getFavores();
        for (int k = 0; k < resumenes.longitud(); k++) {
            f += resumenes.obtener(k).getFavores();
        }
        return f;
    }

    /**
     * Devuelve cuánto sospecha la DIAN.
     *
     * @return de 0 a Encargos.LIMITE
     */
    public int sospecha() {
        return encargos == null ? 0 : encargos.getSospecha();
    }

    /**
     * Devuelve el final que corresponde con los aciertos de todas las jornadas, la plata y los encargos.
     *
     * @return el final de la historia
     */
    public Final getFinal() {
        return finalPara(aciertos(), decisiones(), enLibros(), favores(), sospecha(), encargos == null ? Integer.MAX_VALUE
                : encargos.getParaSocio());
    }

    /**
     * Devuelve el final que corresponde a una partida (sirve también para las guardadas).
     *
     * @param aciertos   cuántas decisiones de migración fueron correctas
     * @param decisiones cuántas se tomaron
     * @param libros     lo que quedó en los libros, en pesos
     * @param favores    cuántos favores se le hicieron a Atigrardo
     * @param sospecha   cuánto sospecha la DIAN
     * @param paraSocio  cuántos favores hacen falta para el final del socio
     * @return el final
     */
    static Final finalPara(int aciertos, int decisiones, long libros, int favores, int sospecha, int paraSocio) {
        return new ArbolFinales(paraSocio).decidir(new ArbolFinales.Cuentas(aciertos, decisiones, libros, favores, sospecha));
    }

    // --- Los negativos ---

    /**
     * Devuelve lo malo que va pasando en el ciclo actual, por puesto y en
     * orden: lo que cobró el técnico, el desvío por las rutas cerradas, el
     * retraso, las sillas sin vender, los errores de migración, los tiquetes
     * devueltos, el copiloto, las maniobras sin alerta y la llegada. Se puede
     * pedir en cualquier momento: sale lo que ya se sabe.
     *
     * @return los negativos del ciclo (vacío si no hay ninguno o no hay historia)
     */
    public Arreglo<Negativo> negativos() {
        Arreglo<Negativo> lista = new Arreglo<>();
        if (!activa || etapa == Etapa.FINAL) {
            return lista;
        }
        Jornada j = jornada;
        if (tecnicoLlamado) {
            lista.agregar(new Negativo(Etapa.INDICE, "Llamaste al técnico (" + cuenta(nivelesCobrados, "nivel", "niveles")
                    + " de más)", costoIndice, 1));
        }
        // El desvío se sabe desde que se elige el destino, y lo que cuesta, desde que hay avión
        if (etapa.ordinal() > Etapa.DESTINO.ordinal()) {
            agregarDesvio(lista, j);
        }
        if (etapa.ordinal() > Etapa.PISTA.ordinal()) {
            double factor = j == null ? pista.factorDemanda() : j.getFactorDemanda();
            if (factor < 0.995) {
                lista.agregar(new Negativo(Etapa.PISTA, "Hora floja: se vendió un " + Math.round((1 - factor) * 100)
                        + " % menos", 0, 1));
            }
            if (j != null && j.getDespegue() != null && j.getDespegue().retraso() > 0) {
                lista.agregar(new Negativo(Etapa.PISTA, j.getDespegue().retraso() + " min de retraso"
                        + (j.getDespegue().llovio() ? " (llovió)" : ""), j.getCostoRetraso(), 1));
            }
        }
        if (j == null) {
            return lista;
        }
        int sinVender = j.capacidad() - j.totalVendidos();
        if (sinVender > 0) {
            lista.agregar(new Negativo(Etapa.ASIENTOS, cuenta(sinVender, "silla", "sillas") + " sin vender", 0, 1));
        }
        if (j.getConfianza() < 1) {
            lista.agregar(new Negativo(Etapa.ASIENTOS, "Mala prensa: se vendió un "
                    + Math.round((1 - j.getConfianza()) * 100) + " % menos", 0, 1));
        }
        int deMas = j.getLitrosAlLlegar() - 2 * j.getLitrosReserva();
        if (j.yaVolo() && deMas > 0) {
            lista.agregar(new Negativo(Etapa.ASIENTOS, "Cargaste " + miles(deMas) + " L de más",
                    (long) deMas * Economia.PRECIO_LITRO, 1));
        }
        agregarMigracion(lista, j);
        if (j.migracionCerrada() && j.totalVendidos() > j.totalABordo()) {
            long devuelto = 0;
            for (Grupo g : Grupo.values()) {
                devuelto += (long) (j.vendidos(g) - j.aBordo(g)) * j.precio(g);
            }
            lista.agregar(new Negativo(Etapa.ABORDAJE, cuenta(j.totalVendidos() - j.totalABordo(), "tiquete devuelto",
                    "tiquetes devueltos") + " (no viajan)", devuelto, 1));
        }
        agregarVuelo(lista, j);
        return lista;
    }

    private void agregarDesvio(Arreglo<Negativo> lista, Jornada j) {
        Ruta ruta = j == null ? rutas.getRuta() : j.getRuta();
        Ruta sinCierres = ruta == null ? null : rutas.rutaSinCierres(ruta.destino());
        if (sinCierres == null || ruta.horasTotales() - sinCierres.horasTotales() < 0.05) {
            return;
        }
        long costo = 0;
        if (j != null) {
            int viajan = j.migracionCerrada() ? j.totalABordo() : j.totalVendidos();
            int litros = Economia.litrosQueSeGastan(asientos.getModelo(), ruta.kmTotal(), viajan)
                    - Economia.litrosQueSeGastan(asientos.getModelo(), sinCierres.kmTotal(), viajan);
            costo = Math.max(0, j.costoOperacion() - Economia.costoOperacion(asientos.getModelo(), sinCierres)
                    + (long) litros * Economia.PRECIO_LITRO);
        }
        lista.agregar(new Negativo(Etapa.DESTINO, String.format("Desvío por rutas cerradas: +%.1f h",
                ruta.horasTotales() - sinCierres.horasTotales()).replace('.', ','), costo, 1));
    }

    /** Los errores de migración: mientras se atiende salen de las decisiones tomadas, y al cerrar, con sus multas. */
    private void agregarMigracion(Arreglo<Negativo> lista, Jornada j) {
        int indebidos = 0;
        int procedimiento = 0;
        int rechazos = 0;
        if (j.migracionCerrada()) {
            indebidos = j.totalIndebidos();
            procedimiento = j.getErroresDeProcedimiento();
            rechazos = j.getRechazosIndebidos();
        } else {
            for (int k = 0; k < migracion.cantidadDecisiones(); k++) {
                ResultadoDecision r = migracion.decision(k);
                if (r.aprobado() && !r.debiaPasar()) {
                    indebidos++;
                } else if (r.aprobado() && !r.acierto()) {
                    procedimiento++;
                } else if (!r.aprobado() && r.debiaPasar()) {
                    rechazos++;
                }
            }
        }
        long porProcedimiento = (long) procedimiento * Economia.MULTA_PROCEDIMIENTO;
        if (indebidos > 0) {
            lista.agregar(new Negativo(Etapa.MIGRACION, "Dejaste pasar a " + indebidos + " que no "
                    + (indebidos == 1 ? "debía" : "debían"), j.migracionCerrada() ? j.getMultas() - porProcedimiento : 0,
                    indebidos));
        }
        if (procedimiento > 0) {
            lista.agregar(new Negativo(Etapa.MIGRACION, cuenta(procedimiento, "error", "errores") + " al decomisar",
                    porProcedimiento, procedimiento));
        }
        if (rechazos > 0) {
            lista.agregar(new Negativo(Etapa.MIGRACION, "Rechazaste a " + rechazos + " que sí "
                    + (rechazos == 1 ? "podía" : "podían") + " viajar", 0, rechazos));
        }
        if (encargos == null) {
            return;
        }
        if (encargos.getDescuentos() > 0) {
            lista.agregar(new Negativo(Etapa.MIGRACION, "Atigrardo te descontó por rechazar a su gente", encargos.getDescuentos(),
                    encargos.getRechazados()));
        }
        if (encargos.getPagosDian() > 0) {
            lista.agregar(new Negativo(Etapa.MIGRACION, "La visita de la DIAN te costó", encargos.getPagosDian(), 1));
        }
    }

    /** Lo del vuelo: mientras se vuela, lo que va; al llegar, además, cómo llegó. */
    private void agregarVuelo(Arreglo<Negativo> lista, Jornada j) {
        boolean volando = etapa == Etapa.VUELO;
        if (!volando && !j.yaVolo()) {
            return;
        }
        int intervenciones = volando ? vuelo.getIntervenciones() : j.getIntervenciones();
        if (intervenciones > 0) {
            lista.agregar(new Negativo(Etapa.VUELO, "El copiloto intervino " + cuenta(intervenciones, "vez", "veces"),
                    volando ? vuelo.getCobrado() : j.getCobroCopiloto(), intervenciones));
        }
        int sinAlerta = volando ? vuelo.getManiobrasSinAlerta() : j.getManiobrasSinAlerta();
        if (sinAlerta > 0) {
            int litros = volando ? vuelo.getLitrosDeManiobras() : j.getLitrosManiobras();
            lista.agregar(new Negativo(Etapa.VUELO, cuenta(sinAlerta, "maniobra", "maniobras") + " sin alerta ("
                    + miles(litros) + " L)", (long) litros * Economia.PRECIO_LITRO, sinAlerta));
        }
        if (!volando && j.getLlegada() == Jornada.Llegada.SIN_RESERVA) {
            lista.agregar(new Negativo(Etapa.VUELO, "Llegaste sin la reserva de combustible", j.getCostoLlegada(), 1));
        }
        if (!volando && j.getLlegada() == Jornada.Llegada.EMERGENCIA) {
            lista.agregar(new Negativo(Etapa.VUELO, "Aterrizaje de emergencia a " + miles(j.getKmQueFaltaron()) + " km",
                    j.getCostoLlegada(), 1));
        }
    }

    /**
     * Devuelve cuántos negativos lleva un puesto en toda la partida, contando el ciclo actual.
     *
     * @param puesto el puesto
     * @return cuántas veces pasó algo malo
     */
    public int totalNegativos(Etapa puesto) {
        int total = 0;
        for (int k = 0; k < resumenes.longitud(); k++) {
            total += resumenes.obtener(k).negativos(puesto);
        }
        if (!cicloResumido()) {
            Arreglo<Negativo> lista = negativos();
            for (int k = 0; k < lista.longitud(); k++) {
                total += lista.obtener(k).etapa() == puesto ? lista.obtener(k).cuantos() : 0;
            }
        }
        return total;
    }

    /**
     * Devuelve lo que han costado los negativos de un puesto en toda la partida, contando el ciclo actual.
     *
     * @param puesto el puesto
     * @return en pesos
     */
    public long costoNegativos(Etapa puesto) {
        long total = 0;
        for (int k = 0; k < resumenes.longitud(); k++) {
            total += resumenes.obtener(k).costoNegativos(puesto);
        }
        if (!cicloResumido()) {
            Arreglo<Negativo> lista = negativos();
            for (int k = 0; k < lista.longitud(); k++) {
                total += lista.obtener(k).etapa() == puesto ? lista.obtener(k).costo() : 0;
            }
        }
        return total;
    }

    /** true si el ciclo actual ya está entre los resúmenes (desde el balance). */
    private boolean cicloResumido() {
        return resumenes.longitud() >= numero;
    }

    private static String cuenta(int n, String uno, String varios) {
        return n + " " + (n == 1 ? uno : varios);
    }

    private static String miles(int n) {
        return String.format("%,d", n).replace(',', '.');
    }

    // --- Ayudantes ---

    /**
     * En una partida, deja el azar de los pasajeros y del vuelo como siempre
     * empieza en este ciclo. Se llama también al confirmar el avión: así la
     * muestra no depende de cuánto se haya usado antes.
     */
    private void sembrar() {
        if (!conSemilla) {
            return;
        }
        long s = semilla + 7919L * numero;
        expedientes.sembrar(s);
        pasajeros.sembrar(s + 3);
        azar.setSeed(s + 4);
        azarVuelo.setSeed(s + 7);
        migracion.sembrar(s + 9);
        abordaje.sembrar(s + 10);
    }

    /** En qué mal orden se carga la rama del índice: cada ciclo, más difícil (ver la descripción de la clase). */
    private ModuloDestinos.Averia averiaDelCiclo() {
        ModuloDestinos.Averia[] posibles = switch (numero) {
            case 1 -> new ModuloDestinos.Averia[] {ModuloDestinos.Averia.ALFABETICA};
            case 2 -> new ModuloDestinos.Averia[] {ModuloDestinos.Averia.ALFABETICA, ModuloDestinos.Averia.INVERSA};
            case 3 -> new ModuloDestinos.Averia[] {ModuloDestinos.Averia.ZIGZAG};
            default -> new ModuloDestinos.Averia[] {ModuloDestinos.Averia.ZIGZAG, ModuloDestinos.Averia.SALTEADA,
                ModuloDestinos.Averia.AL_AZAR};
        };
        return posibles[azarIndice.nextInt(posibles.length)];
    }

    /** Empieza el ciclo número {@code numero}: un día nuevo en la pista, las rutas cerradas y el índice averiado. */
    private void empezarJornada() {
        if (conSemilla) {
            sembrar();
            long s = semilla + 7919L * numero;
            azarPista.setSeed(s + 5);
            azarIndice.setSeed(s + 6);
            azarRutas.setSeed(s + 8);
        }
        jornada = null;
        emision = noticiero == null ? null : noticiero.emision(numero, semilla);
        migracion.getVisados().poner(emision == null ? Visados.porDefecto() : emision.reglas());
        migracion.reiniciar(fecha());
        abordaje.vaciar();
        vuelo.cancelar();
        pista.nuevoDia(numero, azarPista);
        rutas.cerrarAlAzar(configuracion.getRutasCerradas(numero), azarRutas);
        tecnicoLlamado = false;
        nivelesCobrados = 0;
        costoIndice = 0;
        if (encargos != null) {
            encargos.empezarCiclo(numero, resumenes);
        }
        indiceAveriado = numero >= ConfiguracionHistoria.PRIMERA_CON_INDICE;
        if (indiceAveriado) {
            destinos.averiarIndice(averiaDelCiclo(), configuracion.getRamaMinima(numero),
                    configuracion.getRamaMaxima(numero), azarIndice);
            etapa = Etapa.INDICE;
        } else {
            etapa = Etapa.DESTINO;
        }
        avisar();
    }

    private void verificarEtapa(Etapa esperada) {
        if (!activa) {
            throw new IllegalStateException("No hay ninguna partida en curso");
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
