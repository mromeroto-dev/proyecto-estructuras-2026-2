package estructuras.gui.paneles;

import estructuras.modelo.Expediente;
import estructuras.simulacion.ModuloMigracion;
import estructuras.simulacion.ModuloMigracion.ResultadoDecision;
import estructuras.simulacion.Simulador;

/**
 * Panel del módulo de control de migración (ver docs/MIGRACION.md).
 */
public class PanelMigracion extends PanelModulo {

    /** El módulo de migración al que llaman los botones. */
    private final ModuloMigracion migracion;

    /**
     * Crea la pantalla de migración con sus botones y su lienzo.
     *
     * @param simulador la simulación (de ella sale el módulo de migración)
     */
    public PanelMigracion(Simulador simulador) {
        super(simulador, "Control de migración",
                "Revisa el pasaporte y la maleta de cada pasajero, y decide si pasa o no. Las probabilidades se ajustan en Configuración.",
                new LienzoMigracion(simulador.getMigracion()));

        migracion = simulador.getMigracion();

        agregarTitulo("Fila");
        agregarBoton("Llega un pasajero", () -> mostrarMensaje("Llegó " + migracion.llegaPasajero() + " a la fila"));
        agregarBoton("Llegan 5 pasajeros", () -> {
            for (int i = 0; i < 5; i++) {
                migracion.llegaPasajero();
            }
            mostrarMensaje("Llegaron 5 pasajeros a la fila");
        });
        agregarBoton("Llamar siguiente", () -> {
            Expediente e = migracion.llamarSiguiente();
            mostrarMensaje("En ventanilla: " + e + (e.tieneMaleta() ? " (lleva maleta)" : " (sin maleta)"));
        });

        agregarTitulo("Maleta");
        agregarBoton("Sacar objeto", () -> mostrarMensaje("Sacaste: " + migracion.sacarObjeto()));
        agregarBoton("Guardar objeto", () -> mostrarMensaje("Guardaste en la maleta: " + migracion.guardarObjeto()));
        agregarBoton("Decomisar", () -> mostrarMensaje("Decomisaste: " + migracion.decomisar()));

        agregarTitulo("Decisión");
        agregarBoton("Aprobar", () -> decidir(true));
        agregarBoton("Rechazar", () -> decidir(false));
    }

    private void decidir(boolean aprobar) {
        ResultadoDecision r = migracion.decidir(aprobar);
        String texto = (r.acierto() ? "Acierto. " : "Error. ")
                + (r.aprobado() ? "Aprobaste a " : "Rechazaste a ") + r.expediente() + ": " + r.explicacion() + ".";
        if (r.acierto()) {
            mostrarMensaje(texto);
        } else {
            mostrarError(texto);
        }
    }
}
