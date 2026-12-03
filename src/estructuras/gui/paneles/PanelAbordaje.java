package estructuras.gui.paneles;

import estructuras.modelo.Grupo;
import estructuras.simulacion.ModuloAbordaje;
import estructuras.simulacion.ModuloAbordaje.PasajeroAbordaje;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.Simulador;
import javax.swing.Timer;

/**
 * Panel del módulo de abordaje, basado en el código de abordaje del grupo:
 * llenar el avión elegido en Asientos, hacer llegar a los pasajeros a la
 * sala (cada uno entra a la cola con prioridad en su lugar) y subirlos por
 * prioridad.
 *
 * "Llegan 10" y "Subir 10" se hacen de a uno, con un momento entre uno y
 * otro, para que se vea cada movimiento en el lienzo. Si se pulsa otro botón
 * antes de que terminen, lo que faltaba se hace de una vez.
 */
public class PanelAbordaje extends PanelModulo {

    private static final int INTERVALO_PASOS = 100;   // cada cuánto se revisa si ya se puede dar el siguiente paso
    private static final int ESPERA_ABORDAJE = 350;   // entre un pasajero que sube y el siguiente

    /** El módulo de abordaje al que llaman los botones. */
    private final ModuloAbordaje abordaje;
    /** El lienzo, para animar cada llegada y cada abordaje. */
    private final LienzoAbordaje dibujo;
    /** Da los pasos que faltan de "Llegan 10" o "Subir 10". */
    private final Timer pasos = new Timer(INTERVALO_PASOS, e -> darPaso());

    /** Si los pasos en curso son llegadas (true) o abordajes (false). */
    private boolean sonLlegadas;
    /** Cuántos pasos tiene la acción en curso. */
    private int totalPasos;
    /** Cuántos pasos de la acción en curso ya se dieron. */
    private int pasosHechos;
    /** Hora del último paso, en milisegundos. */
    private long ultimoPaso;

    /**
     * Crea la pantalla de abordaje con sus botones y su lienzo.
     *
     * @param simulador la simulación (de ella salen los módulos de abordaje y de asientos)
     */
    public PanelAbordaje(Simulador simulador) {
        super(simulador, "Abordaje",
                "Cola con prioridad: suben primero quienes necesitan asistencia, luego clase de lujo y por último económica.",
                new LienzoAbordaje(simulador.getAbordaje(), () -> simulador.getAsientos().hayModelo()
                        ? "Pulsa «Llenar el avión» para darle un pasajero a cada asiento"
                        : "Primero elige un modelo de avión en la sección Asientos"));

        abordaje = simulador.getAbordaje();
        dibujo = (LienzoAbordaje) lienzo;
        ModuloAsientos asientos = simulador.getAsientos();

        agregarTitulo("Pasajeros");
        agregarBoton("Llenar el avión", () -> {
            int total = abordaje.llenarAvion(asientos);
            pasos.stop();
            totalPasos = 0;
            dibujo.reiniciar();
            mostrarMensaje("El " + abordaje.getModelo() + " se llenó con " + total + " pasajeros: " + porGrupo()
                    + ". Ahora tienen que llegar a la sala.");
        });

        agregarTitulo("Llegada a la sala");
        agregarBoton("Llega 1 pasajero", () -> empezar(true, 1));
        agregarBoton("Llegan 10 pasajeros", () -> empezar(true, 10));
        agregarBoton("Llegan todos", () -> {
            completarPendientes();
            int llegaron = abordaje.llegar(abordaje.porLlegar());
            mostrarMensaje("Llegaron " + llegaron + " pasajeros y cada uno quedó en la cola según su prioridad: "
                    + abordaje.enEspera() + " esperan en la sala.");
        });

        agregarTitulo("Abordar");
        agregarBoton("Subir 1 pasajero", () -> empezar(false, 1));
        agregarBoton("Subir 10 pasajeros", () -> empezar(false, 10));
    }

    private String porGrupo() {
        return abordaje.contar(Grupo.ASISTENCIA) + " necesitan asistencia, " + abordaje.contar(Grupo.LUJO)
                + " de lujo y " + abordaje.contar(Grupo.ECONOMICA) + " de económica";
    }

    /**
     * Empieza una acción de {@code cantidad} pasos: el primero de una vez (si
     * no se puede, el módulo avisa por qué) y los demás con el temporizador.
     */
    private void empezar(boolean llegadas, int cantidad) {
        completarPendientes();
        int disponibles = llegadas ? abordaje.porLlegar() : abordaje.enEspera();
        sonLlegadas = llegadas;
        totalPasos = Math.max(1, Math.min(cantidad, disponibles));
        pasosHechos = 0;
        try {
            paso();
        } catch (RuntimeException e) {
            totalPasos = 0;
            throw e;
        }
        if (pasosHechos < totalPasos) {
            pasos.start();
        }
    }

    /** Lo llama el temporizador: da el siguiente paso cuando el anterior ya se vio. */
    private void darPaso() {
        if (pasosHechos >= totalPasos) {
            pasos.stop();
            return;
        }
        boolean listo = sonLlegadas
                ? !dibujo.hayLlegadaEnCurso()
                : System.currentTimeMillis() - ultimoPaso >= ESPERA_ABORDAJE;
        if (!listo) {
            return;
        }
        try {
            paso();
        } catch (RuntimeException e) {
            totalPasos = 0;
            mostrarError(e.getMessage());
        }
        if (pasosHechos >= totalPasos) {
            pasos.stop();
        }
    }

    /** Un paso: llega o sube un pasajero, con su animación y su mensaje. */
    private void paso() {
        String prefijo = totalPasos > 1 ? (pasosHechos + 1) + " de " + totalPasos + " · " : "";
        if (sonLlegadas) {
            abordaje.llegar(1);
            PasajeroAbordaje p = abordaje.ultimoEnLlegar();
            dibujo.animarLlegada(p);
            mostrarMensaje(prefijo + "Llegó " + p + ": con prioridad " + p.getGrupo().prioridad()
                    + " queda en el puesto " + (abordaje.posicionEnCola(p) + 1)
                    + " de " + abordaje.enEspera() + " de la cola.");
        } else {
            abordaje.abordar(1);
            PasajeroAbordaje p = abordaje.ultimoAbordado();
            dibujo.animarAbordaje(p);
            String texto = prefijo + "Subió " + p + " (prioridad " + p.getGrupo().prioridad()
                    + "): sale del frente de la cola y va a su asiento.";
            if (abordaje.enEspera() == 0 && abordaje.porLlegar() == 0) {
                texto += " ¡Todos abordaron!";
            }
            mostrarMensaje(texto);
        }
        pasosHechos++;
        ultimoPaso = System.currentTimeMillis();
    }

    /** Si quedaban pasos de "Llegan 10" o "Subir 10", los hace de una vez (sin animación). */
    private void completarPendientes() {
        pasos.stop();
        int faltan = totalPasos - pasosHechos;
        if (faltan > 0) {
            if (sonLlegadas) {
                abordaje.llegar(faltan);
            } else {
                abordaje.abordar(faltan);
            }
        }
        totalPasos = 0;
        pasosHechos = 0;
        dibujo.terminarMovimientosDeCola();
    }
}
