package estructuras.simulacion;

import estructuras.datos.Arreglo;
import estructuras.datos.ColaCircular;
import estructuras.modelo.Destino;
import estructuras.modelo.Ruta;
import estructuras.simulacion.DialogosCopiloto.Momento;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import java.util.Random;

/**
 * Módulo del vuelo (el minijuego). Estructura principal: cola circular.
 *
 * El radar del avión detecta los obstáculos que vienen (por defecto aves,
 * tormentas, turbulencia, otro avión y un globo; la lista sale de
 * recursos/textos/obstaculos.txt, ver ObstaculosDelVuelo) y los guarda en una cola circular de
 * CAPACIDAD_RADAR casillas: el que se detecta primero es el primero en llegar,
 * así que sale por el frente; el nuevo entra por el final, en la casilla que
 * dejó libre uno anterior. Si el radar está lleno, el siguiente obstáculo no
 * aparece hasta que pase el del frente.
 *
 * Cada obstáculo viene por un carril (izquierda, centro o derecha) y hay que
 * esquivarlo con la maniobra contraria: si viene por la izquierda, girar a la
 * derecha; si viene por la derecha, girar a la izquierda; si viene de frente,
 * subir. Solo se puede maniobrar cuando el obstáculo del frente ya está en la
 * distancia de reacción: desde ahí corre un tiempo (la ventana), más corto en
 * cada jornada. Si el tiempo se acaba, o la maniobra es la equivocada, el
 * copiloto interviene y esquiva él, pero cobra por cada intervención.
 *
 * Maniobrar cuando no hay alerta (nada en la distancia de reacción) es una
 * maniobra sin motivo y gasta combustible: así no sirve apretar las flechas
 * a lo loco, y con varias se puede ir la reserva. Si el tanque se vacía antes
 * de llegar, el vuelo termina ahí con un aterrizaje de emergencia en otro
 * aeropuerto (ver isEmergencia), que se cobra.
 *
 * El vuelo sigue la ruta de la jornada (ver Ruta): si tiene escalas, en cada
 * una el tanque se vuelve a llenar con lo que se cargó en Bogotá, y la cuenta
 * del combustible (y de las maniobras sin alerta) vuelve a empezar para el
 * tramo que sigue. Así, lo que importa es llegar a la próxima parada. Lo que cambia de una
 * jornada a otra (el tiempo para reaccionar, cada cuánto viene un obstáculo,
 * lo que cobra el copiloto y lo que gasta una maniobra sin alerta) está en
 * Dificultad, y se ajusta en ConfiguracionVuelo. También cambia el copiloto:
 * en cada jornada va uno distinto, con sus propias líneas (ver Copilotos).
 *
 * Cada copiloto tiene una habilidad (ver Habilidad) que se activa sola una vez
 * por vuelo, en un momento al azar entre el 25 % y el 60 % del vuelo, y dura
 * unos segundos: sus intervenciones no se cobran (prueba), el avión avanza al
 * doble por un atajo (atajo), no se gasta combustible (planeo), el radar se
 * vacía y no llega nada (despeje), o el obstáculo que se falla no se cobra y
 * vuelve al final de la cola circular (recuperación). Si el capitán le deja el
 * vuelo al copiloto antes, ya no se activa. Lo que el atajo y el planeo ahorran
 * de combustible se descuenta del tramo (ver getLitrosAhorradosEnTramo).
 *
 * El módulo no sabe de pantallas: avanza con el tiempo que le pasan (ver
 * avanzar), y con la misma semilla salen los mismos obstáculos.
 */
public class ModuloVuelo {

    /** Cuántos obstáculos caben en el radar (la cola circular). */
    public static final int CAPACIDAD_RADAR = 6;
    /** A cuántos segundos de distancia detecta el radar un obstáculo. */
    public static final double ALCANCE_RADAR = 10.0;
    /** Cuántos niveles de dificultad hay: uno por jornada. */
    public static final int NIVELES = ConfiguracionHistoria.JORNADAS;
    /**
     * Segundos después de resolver un obstáculo en que las maniobras no
     * cuentan (ni gastan): el avión todavía está maniobrando, y así un doble
     * clic o una tecla un pelo tarde no cuestan combustible.
     */
    public static final double GRACIA = 0.3;

    /**
     * Lo que cambia de una jornada a otra en el vuelo: cada jornada hay menos
     * tiempo para reaccionar, los obstáculos vienen más seguido y se ven más
     * tarde, el copiloto avisa menos, y fallar cuesta más.
     *
     * @param ventana           segundos para reaccionar desde que el obstáculo entra en la distancia de reacción
     * @param intervaloMinimo   segundos entre un obstáculo y el siguiente, como mínimo
     * @param intervaloMaximo   segundos entre un obstáculo y el siguiente, como máximo
     * @param segundosALaVista  a cuántos segundos de distancia ya se ve un obstáculo por la ventana
     * @param probabilidadAviso con qué probabilidad avisa el copiloto cada obstáculo, de 0 a 1
     * @param cobroCopiloto     lo que cobra el copiloto por cada intervención, en pesos
     * @param kmSinAlerta       cada maniobra sin alerta gasta lo que el avión gasta en estos kilómetros
     */
    public record Dificultad(double ventana, double intervaloMinimo, double intervaloMaximo, double segundosALaVista,
            double probabilidadAviso, int cobroCopiloto, int kmSinAlerta) {

        /** La de cada ciclo (del 1 al 5; el primero es el tutorial). */
        private static final Dificultad[] POR_DEFECTO = {
            new Dificultad(2.0, 3.6, 5.2, 5.0, 1.0, 500_000, 60),
            new Dificultad(1.6, 3.2, 4.8, 4.5, 0.9, 1_000_000, 80),
            new Dificultad(1.3, 2.7, 3.8, 4.1, 0.6, 1_500_000, 100),
            new Dificultad(1.1, 2.2, 3.2, 3.8, 0.45, 2_000_000, 110),
            new Dificultad(0.9, 1.7, 2.6, 3.5, 0.3, 3_000_000, 120)
        };

        /**
         * Devuelve la dificultad de una jornada con los valores por defecto (los
         * que se usan se ajustan en ConfiguracionVuelo).
         *
         * @param nivel el ciclo, de 1 a NIVELES (fuera de ese rango se usa el más cercano)
         * @return su dificultad por defecto
         */
        public static Dificultad porDefecto(int nivel) {
            return POR_DEFECTO[Math.max(1, Math.min(NIVELES, nivel)) - 1];
        }
    }

    /**
     * Lo que puede venir: un tipo de obstáculo. La lista sale de
     * recursos/textos/obstaculos.txt (ver ObstaculosDelVuelo); por defecto son
     * aves, una tormenta, turbulencia, otro avión y un globo.
     *
     * @param nombre     cómo lo nombra el copiloto, con su artículo, por ejemplo "una tormenta"
     * @param dibujo     el nombre de su sprite en sprites/obstaculos/, por ejemplo "tormenta"
     * @param frecuencia qué tan seguido sale, comparado con los demás (0 = nunca)
     */
    public record Tipo(String nombre, String dibujo, int frecuencia) {

        /**
         * Devuelve el nombre para una frase, por ejemplo "una tormenta".
         *
         * @return el nombre del obstáculo
         */
        @Override
        public String toString() {
            return nombre;
        }
    }

    /** Por dónde viene un obstáculo. */
    public enum Carril {
        /** Por la izquierda: hay que girar a la derecha. */
        IZQUIERDA("a la izquierda"),
        /** De frente: hay que subir. */
        CENTRO("al frente"),
        /** Por la derecha: hay que girar a la izquierda. */
        DERECHA("a la derecha");

        private final String nombre;

        Carril(String nombre) {
            this.nombre = nombre;
        }

        /**
         * Devuelve el lado para una frase, por ejemplo "a la izquierda".
         *
         * @return por dónde viene
         */
        @Override
        public String toString() {
            return nombre;
        }
    }

    /** Lo que puede hacer el capitán. */
    public enum Maniobra {
        /** Girar a la izquierda (esquiva lo que viene por la derecha). */
        IZQUIERDA("girar a la izquierda"),
        /** Subir (esquiva lo que viene de frente). */
        SUBIR("subir"),
        /** Girar a la derecha (esquiva lo que viene por la izquierda). */
        DERECHA("girar a la derecha");

        private final String nombre;

        Maniobra(String nombre) {
            this.nombre = nombre;
        }

        /**
         * Devuelve la maniobra que esquiva lo que viene por un carril: la contraria.
         *
         * @param carril por dónde viene el obstáculo
         * @return la maniobra correcta
         */
        public static Maniobra para(Carril carril) {
            return switch (carril) {
                case IZQUIERDA -> DERECHA;
                case CENTRO -> SUBIR;
                case DERECHA -> IZQUIERDA;
            };
        }

        /**
         * Devuelve la maniobra en una frase, por ejemplo "girar a la derecha".
         *
         * @return el nombre de la maniobra
         */
        @Override
        public String toString() {
            return nombre;
        }
    }

    /** En qué va el vuelo. */
    public enum Estado {
        /** Todavía no despega (o se canceló). */
        EN_TIERRA,
        /** En el aire: el tiempo corre mientras se llame a avanzar. */
        VOLANDO,
        /** Ya llegó. */
        TERMINADO
    }

    /** Cómo se resolvió un obstáculo. */
    public enum Resultado {
        /** El capitán hizo la maniobra correcta a tiempo. */
        ESQUIVADO,
        /** Se acabó el tiempo: esquivó el copiloto. */
        TARDE,
        /** El capitán maniobró hacia donde no era: corrigió el copiloto. */
        EQUIVOCADA
    }

    /** La cara del copiloto, para elegir su retrato. */
    public enum Gesto {
        /** Callado. */
        NORMAL,
        /** Diciendo algo. */
        HABLA,
        /** Avisando de un obstáculo o de una alerta. */
        ALERTA,
        /** Con el control del avión. */
        INTERVIENE
    }

    /** Un obstáculo en el radar. */
    public static final class Obstaculo {

        private final int numero;
        private final Tipo tipo;
        private final Carril carril;
        private double tiempo;   // segundos que faltan para que llegue al avión
        private boolean avisado;

        private Obstaculo(int numero, Tipo tipo, Carril carril, double tiempo) {
            this.numero = numero;
            this.tipo = tipo;
            this.carril = carril;
            this.tiempo = tiempo;
        }

        /**
         * Devuelve el número del obstáculo en el vuelo, desde 1.
         *
         * @return su número
         */
        public int getNumero() {
            return numero;
        }

        /**
         * Devuelve qué es.
         *
         * @return el tipo de obstáculo
         */
        public Tipo getTipo() {
            return tipo;
        }

        /**
         * Devuelve por dónde viene.
         *
         * @return su carril
         */
        public Carril getCarril() {
            return carril;
        }

        /**
         * Devuelve cuántos segundos faltan para que llegue al avión.
         *
         * @return los segundos que faltan (0 o menos si ya llegó)
         */
        public double getTiempo() {
            return tiempo;
        }
    }

    /**
     * Lo último que pasó con un obstáculo.
     *
     * @param resultado cómo se resolvió
     * @param obstaculo el obstáculo
     * @param hecha     la maniobra que hizo el capitán, o null si no hizo ninguna
     * @param reaccion  cuánto tardó en reaccionar desde que se abrió la ventana, en segundos
     * @param cuando    en qué segundo del vuelo pasó
     * @param cobro     lo que cobró el copiloto por él, en pesos (0 si se esquivó, o si por su habilidad no lo cobró)
     */
    public record Suceso(Resultado resultado, Obstaculo obstaculo, Maniobra hecha, double reaccion, double cuando, long cobro) {
    }

    private final Copilotos copilotos;
    private final ConfiguracionVuelo configuracion = new ConfiguracionVuelo();
    private final Arreglo<Runnable> oyentes = new Arreglo<>();

    private Estado estado = Estado.EN_TIERRA;
    private ColaCircular<Obstaculo> radar = new ColaCircular<>(CAPACIDAD_RADAR);
    private Random azar = new Random();
    private int nivel = 1;
    private Dificultad dificultad = Dificultad.porDefecto(1);
    private String destino = "";
    private String modelo;            // el avión (null si nunca ha despegado)
    private Ruta ruta;                // la que se vuela (null si nunca ha despegado)
    private int tramo;                // el tramo que se está volando, desde 0
    private double[] finDeTramo = {1}; // qué parte del vuelo va al terminar cada tramo (el último, 1)
    private int pasajeros;
    private double duracion;          // segundos que dura el vuelo
    private double t;                 // segundos que lleva
    private double paraElProximo;     // segundos que faltan para detectar otro obstáculo
    private int generados;
    private int esquivados;
    private int tardes;
    private int equivocadas;
    private double mejorReaccion;     // la más rápida de las esquivadas (0 si no hay)
    private double sumaReacciones;
    private Suceso ultimoSuceso;
    private Maniobra ultimaManiobra;  // la última que pulsó el capitán (sirva o no), para ladear el avión
    private double cuandoManiobra = -10;
    private boolean automatico;       // el capitán le dejó el vuelo al copiloto
    private int sinAlerta;            // maniobras sin nada a qué reaccionar (cada una gasta combustible)
    private double cuandoSinAlerta = -10;
    private long cobrado;             // lo que lleva cobrado el copiloto por sus intervenciones, en pesos

    // La habilidad del copiloto (ver Habilidad)
    private boolean conHabilidades = true;
    private double cuandoHabilidad = Double.MAX_VALUE; // en qué segundo se activa
    private double finHabilidad = -1; // hasta qué segundo dura (-1 si todavía no se activa)
    private boolean habilidadUsada;
    private double adelanto;          // los segundos de ruta que se saltó el atajo
    private double[] ahorroDelTramo = {0}; // los litros que no se gastaron en cada tramo, por el atajo o el planeo
    private int sinCobro;             // las intervenciones que no se cobraron (período de prueba)
    private int recuperados;          // los obstáculos que volvieron al final del radar (recuperación)
    private int despejados;           // los que se fueron del radar sin pasar (despeje)

    // Combustible (en litros)
    private int litrosCargados;       // con eso sale de Bogotá, y con eso sale de cada escala
    private int[] delTramo = {0};     // lo que gasta cada tramo sin maniobras
    private int[] reservaDelTramo = {0};
    private int[] maniobrasDelTramo = {0}; // lo que gastaron las maniobras sin alerta en cada tramo
    private int litrosPorManiobra;    // lo que gasta cada maniobra sin alerta
    private int litrosDeManiobras;    // lo que llevan gastado las maniobras sin alerta, en todo el vuelo
    private int litrosRecargados;     // lo que se volvió a cargar en las escalas
    private boolean avisoReserva;
    private boolean avisoSinCombustible;
    private boolean avisoRadarLleno;
    private boolean emergencia;       // el tanque se vació antes de llegar

    // El copiloto
    private String mensaje = "";
    private double mensajeHasta;
    private Gesto gesto = Gesto.NORMAL;
    private double proximaCharla;
    private double protegidoHasta;     // hasta cuándo no se tapa lo que dice (una intervención o una alerta)
    private Momento alertaPendiente;   // la alerta de combustible que falta decir, o null

    /** Crea el módulo con el avión en tierra y los copilotos leídos de sus archivos. */
    public ModuloVuelo() {
        copilotos = new Copilotos();
    }

    /**
     * Crea el módulo con unas líneas dadas, las mismas para todos los copilotos (para probar).
     *
     * @param dialogos lo que dicen
     */
    public ModuloVuelo(DialogosCopiloto dialogos) {
        copilotos = new Copilotos(dialogos);
    }

    /**
     * Registra una acción que se ejecuta cuando el vuelo empieza, termina o se resuelve un obstáculo.
     *
     * @param oyente lo que se ejecuta
     */
    public void alCambiar(Runnable oyente) {
        oyentes.agregar(oyente);
    }

    // --- Despegar, volar y maniobrar ---

    /**
     * Devuelve la dificultad de cada jornada, que se ajusta en Configuración
     * (aplica desde el próximo despegue).
     *
     * @return la configuración del vuelo
     */
    public ConfiguracionVuelo getConfiguracion() {
        return configuracion;
    }

    /**
     * Devuelve las líneas generales de los copilotos (para saber si se leyeron de su archivo).
     *
     * @return lo que dice el copiloto que no tiene una línea propia
     */
    public DialogosCopiloto getDialogos() {
        return copilotos.getGenerales();
    }

    /**
     * Devuelve los copilotos, uno por jornada.
     *
     * @return los copilotos
     */
    public Copilotos getCopilotos() {
        return copilotos;
    }

    /**
     * Devuelve el copiloto del vuelo: el de su jornada (si el avión está en
     * tierra, el del último vuelo).
     *
     * @return el copiloto
     */
    public Copilotos.Copiloto getCopiloto() {
        return copilotos.de(nivel);
    }

    /**
     * Despega en un vuelo directo de Bogotá a un destino (ver el otro empezar).
     *
     * @param nivel          la dificultad, de 1 a NIVELES (la jornada)
     * @param destino        a dónde va
     * @param modelo         el avión
     * @param pasajeros      cuántos van a bordo
     * @param capacidad      cuántos asientos tiene el avión
     * @param litrosCargados el combustible que se cargó
     * @param azar           de dónde salen los obstáculos
     */
    public void empezar(int nivel, Destino destino, ModeloAvion modelo, int pasajeros, int capacidad, int litrosCargados,
            Random azar) {
        empezar(nivel, Ruta.directa(ModuloRutas.ORIGEN, destino), modelo, pasajeros, capacidad, litrosCargados, azar);
    }

    /**
     * Despega: el vuelo dura de 30 a 60 segundos según la distancia de toda la
     * ruta; cada maniobra sin alerta gasta lo que el avión gasta en los
     * kilómetros de la dificultad de la jornada, y cada intervención del
     * copiloto se cobra (ver Dificultad y ConfiguracionVuelo). En cada escala
     * se vuelve a llenar el tanque.
     *
     * @param nivel          la dificultad, de 1 a NIVELES (la jornada): menos tiempo para reaccionar y más obstáculos
     * @param ruta           por dónde va, con sus escalas
     * @param modelo         el avión
     * @param pasajeros      cuántos van a bordo (de 0 a la capacidad)
     * @param capacidad      cuántos asientos tiene el avión
     * @param litrosCargados el combustible que se cargó (nunca más de lo que le cabe al avión)
     * @param azar           de dónde salen los obstáculos
     */
    public void empezar(int nivel, Ruta ruta, ModeloAvion modelo, int pasajeros, int capacidad, int litrosCargados,
            Random azar) {
        this.nivel = Math.max(1, Math.min(NIVELES, nivel));
        dificultad = configuracion.dificultad(this.nivel);
        this.modelo = modelo.nombre();
        this.ruta = ruta;
        this.destino = ruta.destino().ciudad();
        this.pasajeros = Math.max(0, Math.min(capacidad, pasajeros));
        this.azar = azar;
        this.litrosCargados = Math.max(0, Math.min(modelo.tanque(), litrosCargados));
        int tramos = ruta.tramos();
        delTramo = new int[tramos];
        reservaDelTramo = new int[tramos];
        maniobrasDelTramo = new int[tramos];
        ahorroDelTramo = new double[tramos];
        finDeTramo = new double[tramos];
        int recorridos = 0;
        for (int i = 0; i < tramos; i++) {
            delTramo[i] = Economia.litrosQueSeGastan(modelo, ruta.kmTramo(i), this.pasajeros);
            reservaDelTramo[i] = Economia.litrosQueSeGastan(modelo, ruta.kmTramo(i) + Economia.RESERVA_KM, this.pasajeros) - delTramo[i];
            recorridos += ruta.kmTramo(i);
            finDeTramo[i] = i == tramos - 1 ? 1.0 : recorridos / (double) ruta.kmTotal();
        }
        tramo = 0;
        litrosRecargados = 0;
        litrosPorManiobra = Economia.litrosQueSeGastan(modelo, dificultad.kmSinAlerta(), this.pasajeros);
        duracion = Math.max(30, Math.min(60, 28 + ruta.kmTotal() / 280.0)) / modelo.rapidez(); // el jet privado llega antes
        radar = new ColaCircular<>(CAPACIDAD_RADAR);
        t = 0;
        adelanto = 0;
        habilidadUsada = false;
        finHabilidad = -1;
        cuandoHabilidad = conHabilidades ? duracion * (0.25 + 0.35 * azar.nextDouble()) : Double.MAX_VALUE;
        sinCobro = 0;
        recuperados = 0;
        despejados = 0;
        paraElProximo = 0.4;
        generados = 0;
        esquivados = 0;
        tardes = 0;
        equivocadas = 0;
        mejorReaccion = 0;
        sumaReacciones = 0;
        ultimoSuceso = null;
        ultimaManiobra = null;
        cuandoManiobra = -10;
        automatico = false;
        sinAlerta = 0;
        cuandoSinAlerta = -10;
        cobrado = 0;
        litrosDeManiobras = 0;
        avisoReserva = false;
        avisoSinCombustible = false;
        avisoRadarLleno = false;
        emergencia = false;
        protegidoHasta = 0;
        alertaPendiente = null;
        estado = Estado.VOLANDO;
        decir(Momento.SALUDO, Gesto.HABLA);
        proximaCharla = 7 + azar.nextDouble() * 4;
        avisar();
    }

    /** Vuelve a dejar el avión en tierra, sin vuelo (por ejemplo, al empezar otra jornada). */
    public void cancelar() {
        estado = Estado.EN_TIERRA;
        radar = new ColaCircular<>(CAPACIDAD_RADAR);
        emergencia = false;
        cuandoSinAlerta = -10;
        mensaje = "";
        gesto = Gesto.NORMAL;
        ultimoSuceso = null;
        ultimaManiobra = null;
        avisar();
    }

    /**
     * Hace pasar el tiempo del vuelo: los obstáculos se acercan, el radar
     * detecta los nuevos (si le caben) y, si al del frente se le acaba el
     * tiempo, el copiloto interviene. Si el tanque se vacía, el vuelo termina
     * con un aterrizaje de emergencia. Lo llama la pantalla en cada cuadro.
     *
     * @param segundos cuánto tiempo pasó desde la última vez (si es mucho, se toma un cuarto de segundo)
     */
    public void avanzar(double segundos) {
        if (estado != Estado.VOLANDO) {
            return;
        }
        double dt = Math.max(0, Math.min(0.25, segundos));
        t += dt;
        // La habilidad del copiloto: se activa una vez, cuando le toca (y cuando no esté diciendo algo importante)
        if (!habilidadUsada && !automatico && t >= cuandoHabilidad && t >= protegidoHasta) {
            activarHabilidad();
        }
        if (isHabilidadActiva()) {
            double queda = Math.max(0, duracion - t - adelanto);
            if (getHabilidad() == Habilidad.ATAJO) {
                double salto = Math.min(dt, queda); // por el atajo, el avión avanza al doble
                adelanto += salto;
                ahorrar(salto);
            } else if (getHabilidad() == Habilidad.PLANEO) {
                ahorrar(Math.min(dt, queda)); // con los motores apagados, ese rato no gasta
            }
        }
        // ¿Llegó a una escala? Si el tanque se vació antes, no alcanzó a llegar
        while (tramo < finDeTramo.length - 1 && progreso() >= finDeTramo[tramo]) {
            if (litrosAlLlegar() < 0) {
                aterrizarDeEmergencia();
                return;
            }
            hacerEscala();
        }
        if (litrosEnElTanque() < 0) {
            aterrizarDeEmergencia();
            return;
        }
        for (int k = 0; k < radar.longitud(); k++) {
            radar.obtener(k).tiempo -= dt;
        }
        // Al del frente se le acabó el tiempo: esquiva el copiloto
        while (!radar.esVacia() && radar.frente().tiempo <= 0) {
            resolver(Resultado.TARDE, null);
        }
        // El radar detecta otro, si ya toca y le cabe (los últimos segundos del vuelo ya no, ni con la ruta despejada)
        boolean despejado = isHabilidadActiva() && getHabilidad() == Habilidad.DESPEJE;
        if (t + adelanto < duracion - ALCANCE_RADAR && !despejado) {
            paraElProximo -= dt;
            if (paraElProximo <= 0) {
                if (radar.esLlena()) {
                    if (!avisoRadarLleno) {
                        avisoRadarLleno = true;
                        decir(Momento.RADAR_LLENO, Gesto.ALERTA);
                    }
                } else {
                    detectar();
                }
            }
        }
        if (!radar.esLlena()) {
            avisoRadarLleno = false;
        }
        // Una alerta de combustible que quedó esperando a que el copiloto terminara de hablar
        if (alertaPendiente != null && t >= protegidoHasta) {
            Momento alerta = alertaPendiente;
            alertaPendiente = null;
            decir(alerta, Gesto.ALERTA);
            protegidoHasta = t + 2.0;
        }
        // El copiloto avisa cuando el del frente ya se ve (si no está diciendo algo más importante)
        if (!radar.esVacia()) {
            Obstaculo o = radar.frente();
            if (!o.avisado && o.tiempo <= segundosALaVista()) {
                if (t >= protegidoHasta) {
                    o.avisado = true;
                    if (!automatico && azar.nextDouble() < dificultad.probabilidadAviso()) {
                        decir(Momento.AVISO, Gesto.ALERTA, "obstaculo", o.tipo.toString(), "lado", o.carril.toString(),
                                "maniobra", Maniobra.para(o.carril).toString());
                    }
                } else if (o.tiempo <= ventana()) {
                    o.avisado = true; // ya es tarde para avisarlo
                }
            }
        }
        // Y cada tanto, si no pasa nada, dice cualquier cosa
        if (t >= proximaCharla) {
            proximaCharla = t + 7 + azar.nextDouble() * 5;
            boolean tranquilo = radar.esVacia() || radar.frente().tiempo > segundosALaVista() + 1;
            if (tranquilo && t >= mensajeHasta && !automatico) {
                decir(Momento.AL_AZAR, Gesto.HABLA);
            }
        }
        if (t >= mensajeHasta) {
            gesto = Gesto.NORMAL;
        }
        if (t + adelanto >= duracion && radar.esVacia()) {
            aterrizar();
        }
    }

    /**
     * Se activa la habilidad del copiloto: lo dice, y si es el despeje, el
     * radar se vacía (cada obstáculo sale por el frente de la cola circular).
     */
    private void activarHabilidad() {
        habilidadUsada = true;
        Habilidad h = getHabilidad();
        finHabilidad = t + h.segundos();
        if (h == Habilidad.DESPEJE) {
            while (!radar.esVacia()) {
                radar.desencolar();
                despejados++;
            }
        }
        decir(Momento.HABILIDAD, Gesto.HABLA, "habilidad", getCopiloto().poder(), "segundos",
                String.valueOf((int) Math.round(h.segundos())));
        protegidoHasta = t + 2.2;
        avisar();
    }

    /** Anota los litros que no se gastaron en tantos segundos de vuelo del tramo de ahora. */
    private void ahorrar(double segundosDeVuelo) {
        double inicio = tramo == 0 ? 0 : finDeTramo[tramo - 1];
        double segundosDelTramo = (finDeTramo[tramo] - inicio) * duracion;
        if (segundosDelTramo > 0) {
            ahorroDelTramo[tramo] = Math.min(delTramo[tramo], ahorroDelTramo[tramo] + delTramo[tramo] * segundosDeVuelo / segundosDelTramo);
        }
    }

    /** El radar detecta un obstáculo nuevo: entra por el final de la cola circular. */
    private void detectar() {
        Tipo tipo = ObstaculosDelVuelo.alAzar(azar); // según qué tan seguido sale cada uno
        Carril carril = Carril.values()[azar.nextInt(Carril.values().length)];
        radar.encolar(new Obstaculo(++generados, tipo, carril, ALCANCE_RADAR));
        paraElProximo = dificultad.intervaloMinimo()
                + azar.nextDouble() * (dificultad.intervaloMaximo() - dificultad.intervaloMinimo());
        avisar();
    }

    /**
     * El capitán maniobra. Si el obstáculo del frente ya está en la distancia
     * de reacción (hay alerta), la maniobra lo resuelve: si es la contraria a
     * su carril, lo esquiva; si no, el copiloto corrige (y cobra). Si no hay
     * alerta, es una maniobra sin motivo y gasta combustible (ver
     * getLitrosPorManiobra), salvo en los GRACIA segundos después de resolver
     * un obstáculo, en que no cuenta.
     *
     * @param maniobra lo que hace el capitán
     * @return cómo se resolvió el obstáculo, o null si no había a qué reaccionar (sin alerta o no: ver getManiobrasSinAlerta)
     */
    public Resultado maniobrar(Maniobra maniobra) {
        if (estado != Estado.VOLANDO || automatico) {
            return null;
        }
        if (!enReaccion()) {
            if (ultimoSuceso != null && t - ultimoSuceso.cuando() < GRACIA) {
                return null; // el avión todavía está en la maniobra anterior
            }
            ultimaManiobra = maniobra;
            cuandoManiobra = t;
            maniobraSinAlerta();
            return null;
        }
        ultimaManiobra = maniobra;
        cuandoManiobra = t;
        Resultado r = maniobra == Maniobra.para(radar.frente().carril) ? Resultado.ESQUIVADO : Resultado.EQUIVOCADA;
        resolver(r, maniobra);
        return r;
    }

    /**
     * Una maniobra sin alerta: gasta combustible y, si no está diciendo algo
     * más importante, el copiloto regaña (y avisa si ya se come la reserva).
     * Si con ella se vacía el tanque, aterrizaje de emergencia.
     */
    private void maniobraSinAlerta() {
        if (isHabilidadActiva() && getHabilidad() == Habilidad.PLANEO) {
            return; // planeando, con los motores apagados, la maniobra no gasta (y no hay regaño)
        }
        sinAlerta++;
        litrosDeManiobras += litrosPorManiobra;
        maniobrasDelTramo[tramo] += litrosPorManiobra;
        cuandoSinAlerta = t;
        if (litrosEnElTanque() < 0) {
            aterrizarDeEmergencia();
            return;
        }
        if (t >= protegidoHasta) {
            decir(Momento.SIN_ALERTA, Gesto.ALERTA, "litros", numero(litrosPorManiobra));
            protegidoHasta = t + 1.2;
        }
        avisarDelCombustible();
        avisar();
    }

    /**
     * Saca al del frente de la cola circular y anota cómo se resolvió. Si no
     * se esquivó y está la recuperación, no se cobra: vuelve a entrar por el
     * final de la cola, como si lo acabara de detectar el radar.
     */
    private void resolver(Resultado resultado, Maniobra hecha) {
        Obstaculo o = radar.desencolar();
        double reaccion = Math.max(0, ventana() - Math.max(0, o.tiempo));
        boolean fallo = resultado != Resultado.ESQUIVADO;
        if (fallo && isHabilidadActiva() && getHabilidad() == Habilidad.RECUPERACION) {
            recuperados++;
            ultimoSuceso = new Suceso(resultado, o, hecha, reaccion, t, 0);
            o.tiempo = ALCANCE_RADAR;
            o.avisado = false;
            radar.encolar(o); // acaba de salir uno, así que cabe
            ultimaManiobra = Maniobra.para(o.carril);
            cuandoManiobra = t;
            decir(Momento.SIN_COBRO, Gesto.INTERVIENE, "obstaculo", o.tipo.toString(), "lado", o.carril.toString(),
                    "maniobra", Maniobra.para(o.carril).toString());
            protegidoHasta = t + 1.8;
            avisar();
            return;
        }
        boolean gratis = fallo && isHabilidadActiva() && getHabilidad() == Habilidad.PRUEBA;
        ultimoSuceso = new Suceso(resultado, o, hecha, reaccion, t, fallo && !gratis ? dificultad.cobroCopiloto() : 0);
        if (resultado == Resultado.ESQUIVADO) {
            esquivados++;
            sumaReacciones += reaccion;
            mejorReaccion = esquivados == 1 ? reaccion : Math.min(mejorReaccion, reaccion);
            if (azar.nextInt(3) == 0 && t >= protegidoHasta) {
                decir(Momento.ESQUIVADO, Gesto.HABLA);
            }
        } else {
            if (resultado == Resultado.TARDE) {
                tardes++;
            } else {
                equivocadas++;
            }
            if (gratis) {
                sinCobro++;
            } else {
                cobrado += dificultad.cobroCopiloto();
            }
            // El avión se mueve como lo mueve el copiloto
            ultimaManiobra = Maniobra.para(o.carril);
            cuandoManiobra = t;
            if (!automatico) {
                decir(gratis ? Momento.SIN_COBRO : resultado == Resultado.TARDE ? Momento.TARDE : Momento.EQUIVOCADA, Gesto.INTERVIENE,
                        "obstaculo", o.tipo.toString(), "lado", o.carril.toString(),
                        "maniobra", Maniobra.para(o.carril).toString());
                protegidoHasta = t + 1.8; // que alcance a leerse antes del aviso del siguiente
            }
        }
        avisar();
    }

    /**
     * Escala: el avión aterriza en la parada que sigue, vuelve a llenar el
     * tanque (lo que gastó el tramo) y sale al siguiente tramo. El copiloto lo
     * dice, y las alertas de combustible vuelven a empezar.
     */
    private void hacerEscala() {
        int recarga = delTramo[tramo] + maniobrasDelTramo[tramo] - getLitrosAhorradosEnTramo(tramo);
        litrosRecargados += recarga;
        tramo++;
        avisoReserva = false;
        avisoSinCombustible = false;
        alertaPendiente = null;
        decir(Momento.ESCALA, Gesto.HABLA, "escala", ruta.parada(tramo).ciudad(), "litros", numero(recarga));
        protegidoHasta = t + 2.0;
        avisar();
    }

    /**
     * La primera vez que las maniobras sin alerta se comen la reserva, y la
     * primera vez que ya no alcanza, el copiloto lo dice (cuando termine la frase que está diciendo).
     */
    private void avisarDelCombustible() {
        if (!avisoSinCombustible && litrosAlLlegar() < 0) {
            avisoSinCombustible = true;
            avisoReserva = true;
            alertaPendiente = Momento.SIN_COMBUSTIBLE;
        } else if (!avisoReserva && litrosAlLlegar() < getLitrosDeReserva()) {
            avisoReserva = true;
            alertaPendiente = Momento.RESERVA;
        }
    }

    /**
     * El capitán le deja el resto del vuelo al copiloto: el vuelo termina de
     * una vez, y cada obstáculo que faltaba lo esquiva él (y cobra cada uno).
     */
    public void dejarAlCopiloto() {
        if (estado != Estado.VOLANDO) {
            return;
        }
        automatico = true;
        while (estado == Estado.VOLANDO) {
            avanzar(0.05);
        }
    }

    private void aterrizar() {
        estado = Estado.TERMINADO;
        String antes = "";
        if (automatico) {
            decir(Momento.PILOTO_AUTOMATICO, Gesto.HABLA);
            antes = mensaje + " ";
        }
        decir(getIntervenciones() == 0 ? Momento.LLEGADA_BIEN : Momento.LLEGADA_REGULAR, Gesto.HABLA);
        antes = antes + mensaje;
        if (sinAlerta > 0) {
            decir(Momento.SIN_ALERTA_AL_LLEGAR, Gesto.HABLA);
            antes = antes + " " + mensaje;
        }
        mensaje = antes;
        mensajeHasta = Double.MAX_VALUE; // la última línea se queda
        avisar();
    }

    /**
     * Se vació el tanque antes de llegar: el copiloto toma el control y baja
     * en el aeropuerto más cercano. El vuelo termina ahí; lo que quedaba en el
     * radar ya no importa.
     */
    private void aterrizarDeEmergencia() {
        estado = Estado.TERMINADO;
        emergencia = true;
        radar = new ColaCircular<>(CAPACIDAD_RADAR);
        alertaPendiente = null;
        decir(Momento.EMERGENCIA, Gesto.INTERVIENE, "km", numero(getKmQueFaltaron()), "destino", getProximaParada());
        mensajeHasta = Double.MAX_VALUE; // la última línea se queda
        avisar();
    }

    private void decir(Momento momento, Gesto cara, String... reemplazos) {
        String[] generales = {
            "destino", destino,
            "parada", getProximaParada(),
            "intervenciones", String.valueOf(getIntervenciones()),
            "litros", numero(litrosDeManiobras),
            "cobro", "$" + numero(dificultad.cobroCopiloto()),
            "cobrado", "$" + numero(cobrado),
            "sinalerta", String.valueOf(sinAlerta)
        };
        // Estos sirven en cualquier línea (si la línea trae sus propios litros, esos van primero)
        String[] todos = new String[reemplazos.length + generales.length];
        System.arraycopy(reemplazos, 0, todos, 0, reemplazos.length);
        System.arraycopy(generales, 0, todos, reemplazos.length, generales.length);
        mensaje = getCopiloto().dialogos().decir(momento, azar, todos);
        mensajeHasta = t + 2.4 + mensaje.length() * 0.035;
        gesto = cara;
    }

    private static String numero(long n) {
        return String.format("%,d", n).replace(',', '.');
    }

    // --- Consultas: el vuelo ---

    /**
     * Devuelve el modelo del avión que vuela (o que voló por última vez).
     *
     * @return su nombre, o null si nunca ha despegado
     */
    public String getModelo() {
        return modelo;
    }

    /**
     * Devuelve en qué va el vuelo.
     *
     * @return el estado
     */
    public Estado getEstado() {
        return estado;
    }

    /**
     * Devuelve true si el vuelo ya llegó.
     *
     * @return true si el vuelo terminó
     */
    public boolean isTerminado() {
        return estado == Estado.TERMINADO;
    }

    /**
     * Devuelve la dificultad del vuelo.
     *
     * @return de 1 a NIVELES
     */
    public int getNivel() {
        return nivel;
    }

    /**
     * Devuelve a qué ciudad va el vuelo.
     *
     * @return la ciudad de destino ("" si nunca ha despegado)
     */
    public String getDestino() {
        return destino;
    }

    /**
     * Devuelve la ruta que se vuela.
     *
     * @return la ruta, o null si nunca ha despegado
     */
    public Ruta getRuta() {
        return ruta;
    }

    /**
     * Devuelve el tramo que se está volando (o en el que terminó el vuelo).
     *
     * @return el tramo, desde 0
     */
    public int getTramo() {
        return tramo;
    }

    /**
     * Devuelve qué parte del vuelo va cuando termina un tramo (para marcar las escalas).
     *
     * @param i el tramo
     * @return de 0 a 1 (el último tramo termina en 1)
     */
    public double finDeTramo(int i) {
        return finDeTramo[i];
    }

    /**
     * Devuelve a qué ciudad va el tramo de ahora: la próxima escala o el destino.
     *
     * @return la ciudad ("" si nunca ha despegado)
     */
    public String getProximaParada() {
        return ruta == null ? "" : ruta.parada(tramo + 1).ciudad();
    }

    /**
     * Devuelve qué parte del vuelo va.
     *
     * @return de 0 (recién despega) a 1 (llegó)
     */
    public double progreso() {
        return duracion <= 0 ? 0 : Math.max(0, Math.min(1, (t + adelanto) / duracion));
    }

    /**
     * Devuelve cuántos segundos faltan para llegar (el atajo los acorta).
     *
     * @return los segundos que faltan, o 0 si ya llegó
     */
    public double getSegundosQueFaltan() {
        return Math.max(0, duracion - t - adelanto);
    }

    /**
     * Devuelve cuántos segundos lleva el vuelo.
     *
     * @return los segundos de vuelo
     */
    public double getTiempo() {
        return t;
    }

    /**
     * Devuelve cuántos segundos dura el vuelo.
     *
     * @return de 30 a 60, según la distancia
     */
    public double getDuracion() {
        return duracion;
    }

    /**
     * Devuelve el radar: la cola circular de los obstáculos detectados, con el próximo en llegar al frente.
     *
     * @return el radar
     */
    public ColaCircular<Obstaculo> getRadar() {
        return radar;
    }

    /**
     * Devuelve cuántos segundos hay para reaccionar a cada obstáculo en este nivel.
     *
     * @return la ventana de reacción, en segundos
     */
    public double ventana() {
        return dificultad.ventana();
    }

    /**
     * Devuelve a cuántos segundos de distancia ya se ve un obstáculo por la ventana.
     *
     * @return los segundos a la vista de este nivel
     */
    public double segundosALaVista() {
        return dificultad.segundosALaVista();
    }

    /**
     * Devuelve todo lo que depende de la jornada en este vuelo.
     *
     * @return la dificultad del vuelo
     */
    public Dificultad getDificultad() {
        return dificultad;
    }

    /**
     * Indica si el obstáculo del frente ya está en la distancia de reacción (ya se puede maniobrar).
     *
     * @return true si le quedan menos segundos que la ventana
     */
    public boolean enReaccion() {
        return estado == Estado.VOLANDO && !radar.esVacia() && radar.frente().tiempo <= ventana();
    }

    /**
     * Devuelve qué parte de la ventana de reacción queda.
     *
     * @return de 1 (se acaba de abrir) a 0 (se acabó); 0 si no hay a qué reaccionar
     */
    public double ventanaRestante() {
        return enReaccion() ? Math.max(0, radar.frente().tiempo / ventana()) : 0;
    }

    /**
     * Devuelve cuántos obstáculos ha detectado el radar en este vuelo.
     *
     * @return los detectados, contando los que siguen en el radar
     */
    public int getDetectados() {
        return generados;
    }

    /**
     * Devuelve cuántos obstáculos ya pasaron (esquivados o no).
     *
     * @return los resueltos
     */
    public int getResueltos() {
        return esquivados + tardes + equivocadas;
    }

    /**
     * Devuelve cuántos esquivó el capitán.
     *
     * @return los esquivados
     */
    public int getEsquivados() {
        return esquivados;
    }

    /**
     * Devuelve cuántas veces intervino el copiloto.
     *
     * @return las intervenciones: por tardar y por maniobrar mal
     */
    public int getIntervenciones() {
        return tardes + equivocadas;
    }

    /**
     * Devuelve cuántas veces intervino el copiloto porque el capitán no reaccionó a tiempo.
     *
     * @return las intervenciones por tardar
     */
    public int getTardes() {
        return tardes;
    }

    /**
     * Devuelve cuántas veces intervino el copiloto porque el capitán maniobró hacia donde no era.
     *
     * @return las intervenciones por equivocarse
     */
    public int getEquivocadas() {
        return equivocadas;
    }

    /**
     * Devuelve la reacción más rápida de las esquivadas.
     *
     * @return los segundos de la mejor reacción (0 si no ha esquivado ninguno)
     */
    public double getMejorReaccion() {
        return mejorReaccion;
    }

    /**
     * Devuelve el promedio de las reacciones de las esquivadas.
     *
     * @return los segundos promedio (0 si no ha esquivado ninguno)
     */
    public double getReaccionPromedio() {
        return esquivados == 0 ? 0 : sumaReacciones / esquivados;
    }

    /**
     * Devuelve lo último que pasó con un obstáculo.
     *
     * @return el último suceso, o null si todavía no pasa ninguno
     */
    public Suceso getUltimoSuceso() {
        return ultimoSuceso;
    }

    /**
     * Devuelve la última maniobra del avión (del capitán o del copiloto), para ladearlo en el dibujo.
     *
     * @return la maniobra, o null si no ha habido
     */
    public Maniobra getUltimaManiobra() {
        return ultimaManiobra;
    }

    /**
     * Devuelve en qué segundo del vuelo fue la última maniobra.
     *
     * @return el segundo de la última maniobra
     */
    public double getCuandoManiobra() {
        return cuandoManiobra;
    }

    /**
     * Indica si el capitán le dejó el vuelo al copiloto.
     *
     * @return true si se usó dejarAlCopiloto
     */
    public boolean isAutomatico() {
        return automatico;
    }

    // --- Consultas: lo que cobra el copiloto y las maniobras sin alerta ---

    /**
     * Devuelve cuántas veces maniobró el capitán sin alerta (cada una gastó combustible).
     *
     * @return las maniobras sin alerta
     */
    public int getManiobrasSinAlerta() {
        return sinAlerta;
    }

    /**
     * Devuelve lo que lleva cobrado el copiloto por sus intervenciones en este vuelo.
     *
     * @return lo cobrado, en pesos
     */
    public long getCobrado() {
        return cobrado;
    }

    /**
     * Devuelve lo que cobra el copiloto por cada intervención en este vuelo (depende de la jornada).
     *
     * @return el cobro, en pesos
     */
    public int getCobroPorIntervencion() {
        return dificultad.cobroCopiloto();
    }

    /**
     * Devuelve en qué segundo del vuelo fue la última maniobra sin alerta, para mostrarla un momento.
     *
     * @return ese segundo (negativo si no ha habido)
     */
    public double getCuandoSinAlerta() {
        return cuandoSinAlerta;
    }

    // --- Consultas: la habilidad del copiloto ---

    /**
     * Prende o apaga las habilidades de los copilotos (por defecto, prendidas).
     * Vale desde el próximo despegue.
     *
     * @param prendidas false para que ningún copiloto use su habilidad
     */
    public void setHabilidades(boolean prendidas) {
        conHabilidades = prendidas;
    }

    /**
     * Devuelve la habilidad del copiloto de este vuelo.
     *
     * @return su habilidad
     */
    public Habilidad getHabilidad() {
        return getCopiloto().habilidad();
    }

    /**
     * Indica si la habilidad del copiloto está funcionando ahora.
     *
     * @return true mientras dura
     */
    public boolean isHabilidadActiva() {
        return estado == Estado.VOLANDO && t < finHabilidad;
    }

    /**
     * Indica si en este vuelo ya se activó la habilidad (dure aún o no).
     *
     * @return true si ya se activó
     */
    public boolean isHabilidadUsada() {
        return habilidadUsada;
    }

    /**
     * Devuelve qué parte de la habilidad queda.
     *
     * @return de 1 (se acaba de activar) a 0 (se acabó o no se ha activado)
     */
    public double habilidadRestante() {
        return isHabilidadActiva() ? (finHabilidad - t) / getHabilidad().segundos() : 0;
    }

    /**
     * Devuelve cuántos segundos le quedan a la habilidad.
     *
     * @return los segundos, o 0 si no está activa
     */
    public double getSegundosDeHabilidad() {
        return isHabilidadActiva() ? finHabilidad - t : 0;
    }

    /**
     * Devuelve en qué segundo del vuelo se activó la habilidad.
     *
     * @return el segundo, o -10 si todavía no se ha activado
     */
    public double getCuandoHabilidad() {
        return habilidadUsada ? finHabilidad - getHabilidad().segundos() : -10;
    }

    /**
     * Devuelve cuántas intervenciones no se cobraron por el período de prueba.
     *
     * @return las intervenciones gratis
     */
    public int getSinCobro() {
        return sinCobro;
    }

    /**
     * Devuelve cuántas veces un obstáculo fallado volvió al final del radar (recuperación).
     *
     * @return los recuperados
     */
    public int getRecuperados() {
        return recuperados;
    }

    /**
     * Devuelve cuántos obstáculos se fueron del radar sin pasar (despeje).
     *
     * @return los despejados
     */
    public int getDespejados() {
        return despejados;
    }

    /**
     * Devuelve los litros que no se gastaron en un tramo por la habilidad (el atajo o el planeo).
     *
     * @param i el tramo, desde 0
     * @return los litros ahorrados (0 si el tramo no existe)
     */
    public int getLitrosAhorradosEnTramo(int i) {
        return i >= 0 && i < ahorroDelTramo.length ? (int) Math.round(ahorroDelTramo[i]) : 0;
    }

    /**
     * Devuelve los litros que no se gastaron en todo el vuelo por la habilidad.
     *
     * @return los litros ahorrados
     */
    public int getLitrosAhorrados() {
        int total = 0;
        for (int i = 0; i < ahorroDelTramo.length; i++) {
            total += getLitrosAhorradosEnTramo(i);
        }
        return total;
    }

    // --- Consultas: el combustible y las alertas ---

    /**
     * Devuelve los litros que quedan en el tanque ahora.
     *
     * @return lo cargado menos lo que ya gastó el viaje y las maniobras (nunca negativo)
     */
    public int litrosAhora() {
        return (int) Math.max(0, Math.round(litrosEnElTanque()));
    }

    /** Lo cargado menos lo que ya gastó este tramo y sus maniobras: negativo si ya se vació el tanque. */
    private double litrosEnElTanque() {
        return litrosCargados - delTramo[tramo] * progresoDelTramo() - maniobrasDelTramo[tramo] + ahorroDelTramo[tramo];
    }

    /** Qué parte del tramo de ahora va, de 0 a 1. */
    private double progresoDelTramo() {
        double inicio = tramo == 0 ? 0 : finDeTramo[tramo - 1];
        double fin = finDeTramo[tramo];
        return fin <= inicio ? 1 : Math.max(0, Math.min(1, (progreso() - inicio) / (fin - inicio)));
    }

    /**
     * Indica si el vuelo terminó con un aterrizaje de emergencia: el tanque se
     * vació antes de llegar y el avión bajó en otro aeropuerto.
     *
     * @return true si no alcanzó el combustible
     */
    public boolean isEmergencia() {
        return emergencia;
    }

    /**
     * Devuelve cuántos kilómetros le faltaban para llegar cuando se vació el
     * tanque (o, si sigue volando, cuántos le faltan).
     *
     * @return los kilómetros que faltaban para la próxima parada (la escala o el destino)
     */
    public int getKmQueFaltaron() {
        return ruta == null ? 0 : (int) Math.round(ruta.kmTramo(tramo) * (1 - progresoDelTramo()));
    }

    /**
     * Devuelve lo que cuesta un aterrizaje de emergencia con los que van a
     * bordo: aterrizar en otro aeropuerto, volver a cargar y atender a los
     * pasajeros (ver Economia.costoEmergencia).
     *
     * @return el costo, en pesos
     */
    public long getCostoEmergencia() {
        return Economia.costoEmergencia(pasajeros);
    }

    /**
     * Devuelve los litros con que llegaría, como va.
     *
     * @return lo cargado menos todo el viaje y las maniobras hasta ahora (negativo si no alcanza)
     */
    public int litrosAlLlegar() {
        return litrosCargados - delTramo[tramo] - maniobrasDelTramo[tramo] + getLitrosAhorradosEnTramo(tramo);
    }

    /**
     * Devuelve el combustible que se cargó.
     *
     * @return los litros cargados
     */
    public int getLitrosCargados() {
        return litrosCargados;
    }

    /**
     * Devuelve la reserva con que hay que llegar.
     *
     * @return los litros de la reserva de media hora
     */
    public int getLitrosDeReserva() {
        return reservaDelTramo[tramo];
    }

    /**
     * Devuelve lo que se volvió a cargar en las escalas.
     *
     * @return los litros recargados (0 si no ha hecho escalas)
     */
    public int getLitrosRecargados() {
        return litrosRecargados;
    }

    /**
     * Devuelve lo que gastaron las maniobras sin alerta en un tramo.
     *
     * @param i el tramo
     * @return los litros de más de ese tramo
     */
    public int getLitrosDeManiobrasEnTramo(int i) {
        return i >= 0 && i < maniobrasDelTramo.length ? maniobrasDelTramo[i] : 0;
    }

    /**
     * Devuelve lo que gasta cada maniobra sin alerta.
     *
     * @return los litros por maniobra
     */
    public int getLitrosPorManiobra() {
        return litrosPorManiobra;
    }

    /**
     * Devuelve lo que han gastado las maniobras sin alerta en este vuelo.
     *
     * @return los litros de más
     */
    public int getLitrosDeManiobras() {
        return litrosDeManiobras;
    }

    /**
     * Alerta de reserva: como va, llegaría gastando parte de la reserva.
     *
     * @return true si llegaría con menos que la reserva
     */
    public boolean alertaReserva() {
        return estado != Estado.EN_TIERRA && litrosAlLlegar() < getLitrosDeReserva();
    }

    /**
     * Alerta de combustible: como va, no alcanza para llegar.
     *
     * @return true si llegaría con menos de cero
     */
    public boolean alertaCombustible() {
        return estado != Estado.EN_TIERRA && litrosAlLlegar() < 0;
    }

    /**
     * Alerta del radar: está lleno y hay un obstáculo esperando a que le quepa.
     *
     * @return true si el radar no deja entrar al siguiente
     */
    public boolean alertaRadarLleno() {
        return estado == Estado.VOLANDO && radar.esLlena();
    }

    // --- Consultas: el copiloto ---

    /**
     * Devuelve lo que está diciendo el copiloto.
     *
     * @return la línea, o "" si está callado
     */
    public String getMensaje() {
        return t < mensajeHasta ? mensaje : "";
    }

    /**
     * Devuelve la cara del copiloto ahora.
     *
     * @return el gesto
     */
    public Gesto getGesto() {
        return t < mensajeHasta ? gesto : Gesto.NORMAL;
    }

    private void avisar() {
        for (int k = 0; k < oyentes.longitud(); k++) {
            oyentes.obtener(k).run();
        }
    }
}
