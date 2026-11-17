package estructuras.gui.paneles;

import estructuras.modelo.Grupo;
import estructuras.simulacion.Historia;
import estructuras.simulacion.ModuloAbordaje;
import estructuras.simulacion.ModuloAbordaje.PasajeroAbordaje;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.Simulador;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.Timer;

/**
 * Panel del módulo de abordaje, basado en el código de abordaje del grupo:
 * llenar el avión elegido en Asientos, hacer llegar a los pasajeros a la
 * sala (cada uno entra a la cola con prioridad en su lugar) y subirlos por
 * prioridad.
 *
 * En el modo historia no hay que pulsar nada: al abrir la sección, el avión
 * se llena con los que viajan en la jornada, y llegan y suben solos en unos
 * 13 segundos. "Despegar" lo termina de una vez si no se quiere esperar, y lleva al vuelo.
 *
 * "Llegan 10" y "Subir 10" se hacen de a uno, con un momento entre uno y
 * otro, para que se vea cada movimiento en el lienzo. Si se pulsa otro botón
 * antes de que terminen, lo que faltaba se hace de una vez.
 */
public class PanelAbordaje extends PanelModulo {

    private static final int INTERVALO_PASOS = 100;   // cada cuánto se revisa si ya se puede dar el siguiente paso
    private static final int ESPERA_ABORDAJE = 350;   // entre un pasajero que sube y el siguiente

    // Abordaje automático del modo historia: en total unos 13 segundos, sea cual sea el avión
    private static final int INTERVALO_AUTOMATICO = 40;
    private static final int DURACION_LLEGADAS = 4000;    // en lo que llegan todos a la sala
    private static final int PAUSA_ANTES_DE_SUBIR = 400;
    private static final int DURACION_SUBIDA = 8000;      // en lo que salen todos de la cola (más lo que camina el último)

    /** El módulo de abordaje al que llaman los botones. */
    private final ModuloAbordaje abordaje;
    /** El modo historia: si está activo, el avión se llena con los que viajan en la jornada. */
    private final Historia historia;
    /** El lienzo, para animar cada llegada y cada abordaje. */
    private final LienzoAbordaje dibujo;
    /** Da los pasos que faltan de "Llegan 10" o "Subir 10". */
    private final Timer pasos = new Timer(INTERVALO_PASOS, e -> darPaso());
    /** Lleva el abordaje automático del modo historia. */
    private final Timer automatico = new Timer(INTERVALO_AUTOMATICO, e -> pasoAutomatico());
    /** Cuándo empezó el abordaje automático, en milisegundos. */
    private long inicioAutomatico;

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
                new LienzoAbordaje(simulador.getAbordaje(), simulador.getAsientos(), simulador.getHistoria()));

        abordaje = simulador.getAbordaje();
        historia = simulador.getHistoria();
        dibujo = (LienzoAbordaje) lienzo;
        ModuloAsientos asientos = simulador.getAsientos();

        // En la historia no hay que pulsar nada: los pasajeros llegan y suben solos
        soloEnModoLibre(() -> {
            agregarTitulo("Pasajeros");
            agregarBoton("Llenar el avión", () -> {
                verificarModoLibre();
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
                verificarModoLibre();
                completarPendientes();
                int llegaron = abordaje.llegar(abordaje.porLlegar());
                mostrarMensaje("Llegaron " + llegaron + " pasajeros y cada uno quedó en la cola según su prioridad: "
                        + abordaje.enEspera() + " esperan en la sala.");
            });

            agregarTitulo("Abordar");
            agregarBoton("Subir 1 pasajero", () -> empezar(false, 1));
            agregarBoton("Subir 10 pasajeros", () -> empezar(false, 10));
        });

        agregarBotonHistoria("Despegar →", () -> {
            if (historia.getEtapa().ordinal() < Historia.Etapa.ABORDAJE.ordinal()) {
                throw new IllegalStateException("Ahora no: " + minuscula(historia.pendiente()));
            }
            if (historia.getEtapa() == Historia.Etapa.ABORDAJE) {
                terminarAutomatico(); // si no quiere esperar a que suban todos
            }
            irA(PanelHistoria.seccionDe(historia.getEtapa())); // al vuelo (o al balance, si ya voló)
        });
        historia.alCambiar(this::alCambiarHistoria);
        // En el modo historia, al abrir la sección los pasajeros llegan y suben solos
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                empezarAutomatico();
            }
        });
    }

    /** Si la historia vació el avión, lo que faltaba de "Llegan 10", "Subir 10" o del abordaje automático ya no aplica. */
    private void alCambiarHistoria() {
        if (abordaje.hayPasajeros()) {
            return; // por ejemplo, terminó la jornada con el último que subió: su animación sigue
        }
        pasos.stop();
        automatico.stop();
        totalPasos = 0;
        pasosHechos = 0;
        dibujo.reiniciar();
        lienzo.revalidate(); // sin avión el dibujo vuelve a caber en la pantalla
        lienzo.repaint();
        mostrarMensaje(" ");
        if (isShowing()) {
            empezarAutomatico();
        }
    }

    // --- Abordaje automático (modo historia) ---

    /**
     * Si es la etapa de abordaje y el avión todavía no se ha llenado, lo llena
     * con los que viajan y arranca el abordaje automático: primero llegan todos
     * a la sala y luego suben por prioridad, en unos 13 segundos en total.
     */
    private void empezarAutomatico() {
        if (!historia.isActiva() || historia.getEtapa() != Historia.Etapa.ABORDAJE || abordaje.hayPasajeros()) {
            return;
        }
        int total = historia.llenarAvion();
        dibujo.reiniciar();
        lienzo.revalidate(); // el avión lleno cambia el tamaño del dibujo
        lienzo.repaint();
        if (historia.revisar()) {
            mostrarMensaje("Migración no aprobó a nadie: el avión sale vacío. Pulsa «Despegar».");
            return;
        }
        mostrarMensaje("Viajan " + total + " pasajeros (" + porGrupo() + "): los que aprobaste en migración y la"
                + " misma proporción del resto, al azar entre todas las clases.");
        inicioAutomatico = System.currentTimeMillis();
        automatico.start();
    }

    /** Cada tic del abordaje automático: llegan o suben los que ya deberían, según el tiempo que pasó. */
    private void pasoAutomatico() {
        long t = System.currentTimeMillis() - inicioAutomatico;
        int total = abordaje.total();
        int llegados = total - abordaje.porLlegar();
        int deberianHaberLlegado = hastaAhora(total, t, DURACION_LLEGADAS);
        if (deberianHaberLlegado > llegados) {
            abordaje.llegar(deberianHaberLlegado - llegados);
        }
        int deberianHaberSubido = hastaAhora(total, t - DURACION_LLEGADAS - PAUSA_ANTES_DE_SUBIR, DURACION_SUBIDA);
        while (abordaje.cantidadAbordados() < deberianHaberSubido && abordaje.enEspera() > 0) {
            abordaje.abordar(1);
            dibujo.animarAbordajeRapido(abordaje.ultimoAbordado());
        }

        if (abordaje.porLlegar() > 0) {
            mostrarMensaje("Llegan a la sala y cada uno entra a la cola de su grupo: " + (total - abordaje.porLlegar())
                    + " de " + total + ".");
        } else if (abordaje.enEspera() > 0) {
            mostrarMensaje("Suben por prioridad (asistencia, lujo y económica): " + abordaje.cantidadAbordados()
                    + " de " + total + " a bordo.");
        } else {
            automatico.stop();
            if (historia.revisar()) {
                mostrarMensaje("¡Todos a bordo! El avión ya salió a la pista. Pulsa «Despegar»: ahora vuelas tú.");
            }
        }
        lienzo.repaint();
    }

    /** Si el abordaje automático va por la mitad, lo termina de una vez. */
    private void terminarAutomatico() {
        automatico.stop();
        if (abordaje.porLlegar() > 0) {
            abordaje.llegar(abordaje.porLlegar());
        }
        if (abordaje.enEspera() > 0) {
            abordaje.abordar(abordaje.enEspera());
        }
        dibujo.reiniciar();
        historia.revisar();
    }

    /** Cuántos de {@code total} deberían ir, si se reparten parejos en {@code duracion} milisegundos. */
    private static int hastaAhora(int total, long transcurrido, int duracion) {
        if (transcurrido <= 0) {
            return 0;
        }
        return (int) Math.min(total, Math.ceil(total * transcurrido / (double) duracion));
    }

    /** En el modo historia los botones de siempre no se usan: el abordaje va solo. */
    private void verificarModoLibre() {
        if (historia.isActiva()) {
            throw new IllegalStateException("En el modo historia los pasajeros llegan y suben solos");
        }
    }

    private String porGrupo() {
        return abordaje.contar(Grupo.ASISTENCIA) + " necesitan asistencia, " + abordaje.contar(Grupo.LUJO)
                + " de lujo y " + abordaje.contar(Grupo.ECONOMICA) + " de económica";
    }

    private static String minuscula(String texto) {
        return texto.substring(0, 1).toLowerCase() + texto.substring(1);
    }

    /**
     * Empieza una acción de {@code cantidad} pasos: el primero de una vez (si
     * no se puede, el módulo avisa por qué) y los demás con el temporizador.
     */
    private void empezar(boolean llegadas, int cantidad) {
        verificarModoLibre();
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
