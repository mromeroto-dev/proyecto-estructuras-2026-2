package estructuras.simulacion;

import estructuras.modelo.Vuelo;

/**
 * Estado compartido de la simulación: el vuelo, un módulo por etapa y el
 * modo historia, que encadena los módulos. La GUI crea una sola instancia y
 * se la pasa a cada panel.
 */
public class Simulador {

    /** El nombre de la aerolínea. */
    public static final String AEROLINEA = "奇迹祖国 Airlines";

    private final GeneradorPasajeros generador = new GeneradorPasajeros();
    private final ModuloDestinos destinos = new ModuloDestinos();
    private final ModuloRutas rutas = new ModuloRutas(destinos);
    private final ModuloPista pista = new ModuloPista();
    private final ModuloAsientos asientos = new ModuloAsientos();
    private final ModuloMigracion migracion = new ModuloMigracion();
    private final ModuloAbordaje abordaje = new ModuloAbordaje();
    private final ModuloVuelo vuelo = new ModuloVuelo();
    private final Historia historia = new Historia(destinos, rutas, pista, asientos, migracion, abordaje, vuelo);
    private final AjustesGuardados ajustes = new AjustesGuardados(migracion.getConfiguracion(), historia.getConfiguracion(),
            asientos.getVentas(), pista.getConfiguracion(), vuelo.getConfiguracion());

    /** Crea la simulación con su vuelo (a Madrid, con sus precios de referencia) y sus módulos vacíos. */
    public Simulador() {
        asientos.ponerPreciosDe(destinos.getDestino());
    }

    /**
     * Devuelve el vuelo que se simula (su destino se elige en el módulo de destinos).
     *
     * @return el vuelo que se simula
     */
    public Vuelo getVuelo() {
        return destinos.getVuelo();
    }

    /**
     * Devuelve el módulo de destinos: el catálogo y el destino del vuelo.
     *
     * @return el módulo de destinos
     */
    public ModuloDestinos getDestinos() {
        return destinos;
    }

    /**
     * Devuelve el módulo de rutas: el grafo de las rutas directas, las que
     * están cerradas y la ruta más corta del vuelo.
     *
     * @return el módulo de rutas
     */
    public ModuloRutas getRutas() {
        return rutas;
    }

    /**
     * Devuelve el módulo de la pista: el tráfico del día y la hora de salida.
     *
     * @return el módulo de la pista
     */
    public ModuloPista getPista() {
        return pista;
    }

    /**
     * Devuelve el generador de pasajeros aleatorios.
     *
     * @return el generador de pasajeros aleatorios
     */
    public GeneradorPasajeros getGenerador() {
        return generador;
    }

    /**
     * Devuelve el módulo de asientos y sobreventa.
     *
     * @return el módulo de asientos y sobreventa
     */
    public ModuloAsientos getAsientos() {
        return asientos;
    }

    /**
     * Devuelve el módulo de control de migración.
     *
     * @return el módulo de control de migración
     */
    public ModuloMigracion getMigracion() {
        return migracion;
    }

    /**
     * Devuelve el módulo de abordaje.
     *
     * @return el módulo de abordaje
     */
    public ModuloAbordaje getAbordaje() {
        return abordaje;
    }

    /**
     * Devuelve el módulo del vuelo (el minijuego de esquivar obstáculos).
     *
     * @return el módulo del vuelo
     */
    public ModuloVuelo getModuloVuelo() {
        return vuelo;
    }

    /**
     * Devuelve los ajustes de Configuración, para guardarlos y cargarlos (lo hace Main, al cerrar y al abrir).
     *
     * @return los ajustes de todas las configuraciones
     */
    public AjustesGuardados getAjustesGuardados() {
        return ajustes;
    }

    /**
     * Devuelve el modo historia (las tres jornadas que encadenan los módulos).
     *
     * @return el modo historia
     */
    public Historia getHistoria() {
        return historia;
    }
}
