package estructuras.gui.paneles;

import estructuras.modelo.Expediente;
import estructuras.modelo.Grupo;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Jornada;
import estructuras.simulacion.ModuloMigracion;
import estructuras.simulacion.ModuloMigracion.ResultadoDecision;
import estructuras.simulacion.Simulador;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.Timer;

/**
 * Panel del módulo de control de migración (ver docs/MIGRACION.md).
 *
 * "Llegan 5 pasajeros" se hace de a uno, para que se vea entrar a cada uno a
 * la fila; mientras tanto se puede seguir atendiendo en la ventanilla. Si se
 * pulsa otro botón de la fila antes de que terminen, los que faltaban llegan
 * de una vez.
 *
 * En el modo historia, los que llegan son la muestra de la jornada (cada uno
 * con su asiento): llegan solos al abrir la sección, así que los botones de
 * llegada se esconden, y al decidir sobre el último termina la migración del día.
 */
public class PanelMigracion extends PanelModulo {

    private static final int INTERVALO_PASOS = 100;   // cada cuánto se revisa si ya puede llegar el siguiente

    /** El módulo de migración al que llaman los botones. */
    private final ModuloMigracion migracion;
    /** El modo historia: si está activo, de ahí salen los pasajeros que llegan. */
    private final Historia historia;
    /** El lienzo, para animar las llegadas, las llamadas y las decisiones. */
    private final LienzoMigracion dibujo;
    /** Hace llegar a los que faltan de "Llegan 5 pasajeros". */
    private final Timer pasos = new Timer(INTERVALO_PASOS, e -> darPaso());
    /** Cuántos pasajeros tiene la llegada en curso. */
    private int totalLlegadas;
    /** Cuántos de ellos ya llegaron. */
    private int llegadasHechas;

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
        historia = simulador.getHistoria();
        dibujo = (LienzoMigracion) lienzo;

        agregarTitulo("Fila");
        // En la historia la muestra llega sola al abrir la sección (ver empezarLlegadasDeLaJornada)
        soloEnModoLibre(() -> {
            agregarBoton("Llega un pasajero", () -> llegan(1));
            agregarBoton("Llegan 5 pasajeros", () -> llegan(5));
        });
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

        agregarBotonHistoria("Pasar a abordaje →", () -> {
            if (historia.getEtapa() == Historia.Etapa.MIGRACION) {
                throw new IllegalStateException("Todavía faltan " + historia.faltanEnMigracion() + " de "
                        + historia.getJornada().tamanoMuestra() + " pasajeros por atender");
            }
            if (historia.getEtapa().ordinal() < Historia.Etapa.MIGRACION.ordinal()) {
                throw new IllegalStateException("La jornada todavía no llega a migración: "
                        + historia.pendiente().substring(0, 1).toLowerCase() + historia.pendiente().substring(1));
            }
            irA(PanelHistoria.seccionDe(historia.getEtapa()));
        });
        historia.alCambiar(this::alCambiarHistoria);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                empezarLlegadasDeLaJornada();
            }
        });
    }

    /**
     * En el modo historia, la primera vez que se abre la sección en una
     * jornada empiezan a llegar solos todos los de la muestra, de a uno. Si se
     * llama al siguiente antes de que terminen, los que faltan llegan de una vez.
     */
    private void empezarLlegadasDeLaJornada() {
        if (historia.getEtapa() != Historia.Etapa.MIGRACION || totalLlegadas > 0
                || historia.porLlegarAMigracion() < historia.getJornada().tamanoMuestra()) {
            return; // no es la historia, ya empezaron a llegar o ya llegaron
        }
        try {
            llegan(historia.porLlegarAMigracion());
        } catch (RuntimeException e) {
            mostrarError(e.getMessage());
        }
    }

    private void decidir(boolean aprobar) {
        dibujo.terminarVentanilla();
        ResultadoDecision r = migracion.decidir(aprobar);
        dibujo.animarDecision(r.expediente(), r.aprobado(), r.reclamo());
        // Si reclama, lo que dice sale en su globo (ver LienzoMigracion), como la frase con la que llegó
        String texto = (r.acierto() ? "Acierto. " : "Error. ")
                + (r.aprobado() ? "Aprobaste a " : "Rechazaste a ") + nombre(r.expediente()) + ": " + r.explicacion() + ".";
        if (historia.revisar()) {
            Jornada j = historia.getJornada();
            texto += " Terminó la migración: aprobaste a " + j.totalAprobados() + " de " + j.tamanoMuestra()
                    + ". Pulsa «Pasar a abordaje».";
        }
        if (r.acierto()) {
            mostrarMensaje(texto);
        } else {
            mostrarError(texto);
        }
    }

    /** Al empezar la migración de una jornada, dice cuántos vienen; si la historia vació la fila, para las llegadas. */
    private void alCambiarHistoria() {
        pasos.stop();
        totalLlegadas = 0;
        llegadasHechas = 0;
        dibujo.terminarFila();
        if (historia.getEtapa() == Historia.Etapa.MIGRACION) {
            Jornada j = historia.getJornada();
            mostrarMensaje("Jornada " + j.getNumero() + ": llegan " + j.tamanoMuestra() + " pasajeros, el "
                    + j.getPorcentaje() + " % de los " + j.capacidad() + " asientos del " + j.getModelo()
                    + ". Cada uno ya tiene su asiento.");
            if (isShowing()) {
                empezarLlegadasDeLaJornada();
            }
        } else if (migracion.personasEnFila() == 0 && migracion.getEnVentanilla() == null) {
            mostrarMensaje(" ");
        }
    }

    /** Empieza la llegada de {@code cantidad} pasajeros: el primero de una vez y los demás con el temporizador. */
    private void llegan(int cantidad) {
        completarLlegadas();
        if (historia.isActiva()) {
            // Llegan como mucho los que faltan de la muestra (si no falta nadie, el primero avisa por qué)
            cantidad = Math.max(1, Math.min(cantidad, historia.porLlegarAMigracion()));
        }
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
        Expediente e = llegaUno();
        llegadasHechas++;
        dibujo.animarLlegada(e);
        Grupo grupo = Grupo.de(e.getPasajero());
        String prefijo = totalLlegadas > 1 ? llegadasHechas + " de " + totalLlegadas + " · " : "";
        String texto = prefijo + "Llegó " + nombre(e) + " a la fila (" + grupo.toString().toLowerCase()
                + ", prioridad " + grupo.prioridad() + ").";
        if (historia.isActiva()) {
            int faltan = historia.porLlegarAMigracion();
            texto += faltan == 0 ? " Ya llegaron todos los de hoy." : " Faltan " + faltan + " por llegar.";
        }
        mostrarMensaje(texto);
        if (llegadasHechas >= totalLlegadas) {
            pasos.stop();
        }
    }

    /** Si quedaban pasajeros de "Llegan 5", llegan de una vez (sin animación). */
    private void completarLlegadas() {
        pasos.stop();
        while (llegadasHechas < totalLlegadas) {
            llegaUno();
            llegadasHechas++;
        }
        dibujo.terminarFila();
    }

    /** Un pasajero nuevo en la fila: en el modo historia, el siguiente de la muestra; si no, uno al azar. */
    private Expediente llegaUno() {
        return historia.isActiva() ? historia.llegaAMigracion() : migracion.llegaPasajero();
    }

    private static String nombre(Expediente e) {
        return e.getPasajero().getNombre();
    }
}
