package estructuras.gui.paneles;

import estructuras.modelo.Expediente;
import estructuras.modelo.Grupo;
import estructuras.simulacion.ConfiguracionMigracion;
import estructuras.simulacion.ModuloMigracion;
import estructuras.simulacion.ModuloMigracion.ResultadoDecision;
import estructuras.simulacion.Simulador;
import javax.swing.Timer;

/**
 * Panel del módulo de control de migración (ver docs/MIGRACION.md).
 *
 * "Llegan 5 pasajeros" se hace de a uno, para que se vea entrar a cada uno a
 * la fila; mientras tanto se puede seguir atendiendo en la ventanilla. Si se
 * pulsa otro botón de la fila antes de que terminen, los que faltaban llegan
 * de una vez.
 */
public class PanelMigracion extends PanelModulo {

    private static final int INTERVALO_PASOS = 100;   // cada cuánto se revisa si ya puede llegar el siguiente

    /** El módulo de migración al que llaman los botones. */
    private final ModuloMigracion migracion;

    /** El lienzo, para animar las llegadas, las llamadas y las decisiones. */
    private final LienzoMigracion dibujo;
    /** Hace llegar a los que faltan de "Llegan 5 pasajeros". */
    private final Timer pasos = new Timer(INTERVALO_PASOS, e -> darPaso());
    /** Cuántos pasajeros tiene la llegada en curso. */
    private int totalLlegadas;
    /** Cuántos de ellos ya llegaron. */
    private int llegadasHechas;
    /** De qué ciclo es la dificultad de los que llegan. */
    private int ciclo = ConfiguracionMigracion.LIBRE;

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
        dibujo = (LienzoMigracion) lienzo;

        agregarTitulo("Fila");
        agregarContador("Dificultad", () -> ciclo, v -> {
            ciclo = Math.max(1, Math.min(ConfiguracionMigracion.JORNADAS, v));
            migracion.setCiclo(ciclo);
            return ciclo;
        }, () -> 1, v -> "ciclo " + v);
        agregarBoton("Llega un pasajero", () -> llegan(1));
        agregarBoton("Llegan 5 pasajeros", () -> llegan(5));
        agregarBoton("Llamar siguiente", () -> {
            completarLlegadas();
            Expediente e = migracion.llamarSiguiente();
            dibujo.animarLlamada(e);
            mostrarMensaje("En ventanilla: " + nombre(e) + (e.tieneMaleta() ? " (lleva maleta)" : " (sin maleta)"));
        });

        agregarTitulo("Maleta");
        agregarBoton("Sacar objeto", () -> {
            dibujo.terminarVentanilla();
            mostrarMensaje("Sacaste: " + migracion.sacarObjeto());
        });
        agregarBoton("Guardar objeto", () -> {
            dibujo.terminarVentanilla();
            mostrarMensaje("Guardaste en la maleta: " + migracion.guardarObjeto());
        });
        agregarBoton("Decomisar", () -> {
            dibujo.terminarVentanilla();
            mostrarMensaje("Decomisaste: " + migracion.decomisar());
        });

        agregarTitulo("Decisión");
        agregarBoton("Aprobar", () -> decidir(true));
        agregarBoton("Rechazar", () -> decidir(false));

    }

    private void decidir(boolean aprobar) {
        dibujo.terminarVentanilla();
        ResultadoDecision r = migracion.decidir(aprobar);
        dibujo.animarDecision(r.expediente(), r.aprobado(), r.reclamo());
        // Si reclama, lo que dice sale en su globo (ver LienzoMigracion), como la frase con la que llegó
        String texto = (r.acierto() ? "Acierto. " : "Error. ")
                + (r.aprobado() ? "Aprobaste a " : "Rechazaste a ") + nombre(r.expediente()) + ": " + r.explicacion() + ".";
        if (r.acierto()) {
            mostrarMensaje(texto);
        } else {
            mostrarError(texto);
        }
    }

    /** Empieza la llegada de {@code cantidad} pasajeros: el primero de una vez y los demás con el temporizador. */
    private void llegan(int cantidad) {
        completarLlegadas();
        totalLlegadas = cantidad;
        llegadasHechas = 0;
        try {
            llega();
        } catch (RuntimeException e) {
            totalLlegadas = 0;
            throw e;
        }
        if (llegadasHechas < totalLlegadas) {
            pasos.start();
        }
    }

    /** Lo llama el temporizador: hace llegar al siguiente cuando el anterior ya entró a la fila. */
    private void darPaso() {
        if (llegadasHechas >= totalLlegadas) {
            pasos.stop();
            return;
        }
        if (!dibujo.hayLlegadaEnCurso()) {
            try {
                llega();
            } catch (RuntimeException e) {
                pasos.stop();
                totalLlegadas = 0;
                mostrarError(e.getMessage());
            }
        }
    }

    /** Llega un pasajero, con su animación y su mensaje. */
    private void llega() {
        Expediente e = migracion.llegaPasajero();
        llegadasHechas++;
        dibujo.animarLlegada(e);
        Grupo grupo = Grupo.de(e.getPasajero());
        String prefijo = totalLlegadas > 1 ? llegadasHechas + " de " + totalLlegadas + " · " : "";
        String texto = prefijo + "Llegó " + nombre(e) + " a la fila (" + grupo.toString().toLowerCase()
                + ", prioridad " + grupo.prioridad() + ").";
        mostrarMensaje(texto);
        if (llegadasHechas >= totalLlegadas) {
            pasos.stop();
        }
    }

    /** Si quedaban pasajeros de "Llegan 5", llegan de una vez (sin animación). */
    private void completarLlegadas() {
        pasos.stop();
        while (llegadasHechas < totalLlegadas) {
            migracion.llegaPasajero();
            llegadasHechas++;
        }
        dibujo.terminarFila();
    }

    private static String nombre(Expediente e) {
        return e.getPasajero().getNombre();
    }
}
