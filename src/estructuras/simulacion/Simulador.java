package estructuras.simulacion;

import estructuras.modelo.Vuelo;

/**
 * Estado compartido de la simulación: el vuelo y un módulo por etapa.
 * La GUI crea una sola instancia y se la pasa a cada panel.
 */
public class Simulador {

    private final Vuelo vuelo = new Vuelo("ED2026", "Bogotá (BOG)", "Madrid (MAD)");
    private final GeneradorPasajeros generador = new GeneradorPasajeros();
    private final ModuloAsientos asientos = new ModuloAsientos(30, 6);
    private final ModuloMigracion migracion = new ModuloMigracion();
    private final ModuloAbordaje abordaje = new ModuloAbordaje();

    /** Crea la simulación con su vuelo y sus módulos vacíos. */
    public Simulador() {
    }

    /**
     * Devuelve el vuelo que se simula.
     *
     * @return el vuelo que se simula
     */
    public Vuelo getVuelo() {
        return vuelo;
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
}
