package estructuras.gui.paneles;

import estructuras.simulacion.Historia;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.Simulador;
import javax.swing.JOptionPane;

/**
 * Panel del modo historia: empezar o dejar la historia y pasar a la siguiente
 * jornada. El lienzo muestra en qué etapa va la jornada, qué hay que hacer
 * ahora y el balance.
 *
 * Lo demás se hace en cada sección: cada una tiene arriba, en naranja, el
 * botón que lleva a la siguiente etapa, y el menú marca con un punto dónde
 * sigue la jornada.
 */
public class PanelHistoria extends PanelModulo {

    /** El modo historia al que llaman los botones. */
    private final Historia historia;

    /**
     * Crea la pantalla del modo historia con sus botones y su lienzo.
     *
     * @param simulador la simulación (de ella sale el modo historia)
     */
    public PanelHistoria(Simulador simulador) {
        super(simulador, "Modo historia",
                "Tres jornadas en " + Simulador.AEROLINEA + ": lo que decides en migración define quién viaja.",
                new LienzoHistoria(simulador));

        historia = simulador.getHistoria();

        agregarTitulo("Historia");
        agregarBoton("Empezar historia", this::empezar);

        // Mientras se juega: pasar de jornada o salir (lo demás se hace en cada sección)
        agregarBotonHistoria("Siguiente jornada →", () -> {
            historia.siguienteJornada();
            if (historia.getEtapa() == Etapa.FINAL) {
                mostrarMensaje("Terminaron las " + Historia.JORNADAS + " jornadas. Final: "
                        + historia.getFinal().getTitulo() + ".");
            } else {
                irA(seccionDe(historia.getEtapa()));
            }
        });
        agregarBotonHistoria("Volver al modo libre", this::salir);

        historia.alCambiar(lienzo::repaint);
    }

    /**
     * Devuelve la sección de la ventana donde se hace una etapa.
     *
     * @param etapa la etapa de la jornada
     * @return el nombre de la sección, por ejemplo "Migración"
     */
    public static String seccionDe(Etapa etapa) {
        return switch (etapa) {
            case INDICE -> "Índice";
            case DESTINO -> "Destinos";
            case PISTA -> "Pista";
            case ASIENTOS -> "Asientos";
            case MIGRACION -> "Migración";
            case ABORDAJE -> "Abordaje";
            case VUELO -> "Vuelo";
            case BALANCE, FINAL -> "Historia";
        };
    }

    private void empezar() {
        if (enCurso() && !confirmar("¿Empezar la historia de nuevo? Se pierde lo que llevas.")) {
            return;
        }
        historia.empezar();
        irA(seccionDe(historia.getEtapa()));
    }

    private void salir() {
        if (!historia.isActiva()) {
            throw new IllegalStateException("Ya estás en el modo libre");
        }
        if (enCurso() && !confirmar("¿Volver al modo libre? Se pierde lo que llevas de la historia.")) {
            return;
        }
        historia.salir();
        mostrarMensaje("Volviste al modo libre: cada sección funciona por su cuenta.");
    }

    /** true si hay una historia empezada y sin terminar (dejarla pierde el avance). */
    private boolean enCurso() {
        return historia.isActiva() && historia.getEtapa() != Etapa.FINAL;
    }

    private boolean confirmar(String pregunta) {
        return JOptionPane.showConfirmDialog(this, pregunta, "Modo historia", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }
}
