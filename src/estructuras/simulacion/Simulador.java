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

    public Vuelo getVuelo() {
        return vuelo;
    }

    public GeneradorPasajeros getGenerador() {
        return generador;
    }

    public ModuloAsientos getAsientos() {
        return asientos;
    }

    public ModuloMigracion getMigracion() {
        return migracion;
    }

    public ModuloAbordaje getAbordaje() {
        return abordaje;
    }
}
