package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Dinero;
import estructuras.simulacion.AjustesGuardados;
import estructuras.simulacion.Guion;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.Partida;
import estructuras.simulacion.Partidas;
import estructuras.simulacion.Simulador;
import java.awt.CardLayout;
import java.awt.Component;
import java.util.function.Consumer;
import javax.swing.JPanel;

/**
 * El juego: el menú inicial, los créditos, las escenas del guion y la partida.
 * Muestra una pantalla a la vez y decide cuál sigue: de una partida nueva, la
 * introducción; al empezar cada ciclo, su escena (si la tiene) y los puestos;
 * y al terminar el último, el final y los créditos.
 *
 * @serial exclude
 */
public final class Juego extends JPanel {

    private final CardLayout tarjetas = new CardLayout();
    private final Partidas partidas;
    private final AjustesGuardados ajustes;
    private final Consumer<Runnable> telon;
    private final PantallaMenu menu;
    private final PantallaCreditos creditos = new PantallaCreditos();
    private final PantallaDialogo dialogo = new PantallaDialogo();
    private Guion guion = new Guion();
    private PantallaJuego pantalla;   // la partida en juego, o null

    /**
     * Crea el juego, en el menú inicial.
     *
     * @param partidas  las casillas de guardado
     * @param ajustes   los ajustes de la consola: de ahí sale la dificultad de las partidas
     * @param telon     cómo se cambia de pantalla (por ejemplo, oscureciendo un momento)
     * @param alConsola qué hacer al pulsar «Consola»
     * @param alSalir   qué hacer al pulsar «Salir»
     */
    public Juego(Partidas partidas, AjustesGuardados ajustes, Consumer<Runnable> telon, Runnable alConsola, Runnable alSalir) {
        setLayout(tarjetas);
        this.partidas = partidas;
        this.ajustes = ajustes;
        this.telon = telon;
        menu = new PantallaMenu(partidas, this::jugar, () -> telon.accept(this::verCreditos), alConsola, alSalir);
        add(menu, "menu");
        add(creditos, "creditos");
        add(dialogo, "dialogo");
    }

    private void ver(String pantalla) {
        tarjetas.show(this, pantalla);
        revalidate();
        repaint();
    }

    /** Vuelve al menú inicial (deja la partida que haya: ya está guardada). */
    public void verMenu() {
        quitarPartida();
        menu.refrescar();
        ver("menu");
    }

    private void verCreditos() {
        creditos.empezar(() -> telon.accept(this::verMenu));
        ver("creditos");
    }

    private void quitarPartida() {
        if (pantalla != null) {
            pantalla.cerrar();
            remove(pantalla);
            pantalla = null;
        }
    }

    /** La partida en juego, o null (para las pruebas). */
    PantallaJuego getPantalla() {
        return pantalla;
    }

    // --- Jugar ---

    /** Empieza o retoma una partida; si ya terminó, muestra su final. */
    private void jugar(Partida partida) {
        guion = new Guion(); // se vuelve a leer: así los cambios del archivo se ven sin cerrar el programa
        if (partida.isTerminada()) {
            Partidas.Casilla c = partidas.ver(partida.getCasilla());
            telon.accept(() -> verFinal(partida, c.fin(), c.aciertos(), c.decisiones(), c.caja()));
            return;
        }
        telon.accept(() -> {
            partida.empezar(ajustes);
            quitarPartida();
            pantalla = new PantallaJuego(partida, guion, new PantallaJuego.Afuera() {
                @Override
                public void salir() {
                    telon.accept(Juego.this::verMenu);
                }

                @Override
                public void siguienteCiclo() {
                    Juego.this.siguienteCiclo(partida);
                }

                @Override
                public void cicloReiniciado() {
                    partida.guardar();
                }
            });
            add(pantalla, "juego");
            if (partida.isIntroVista()) {
                empezarCiclo(partida);
            } else {
                escena("intro", partida, () -> {
                    partida.verIntro();
                    telon.accept(() -> empezarCiclo(partida));
                });
            }
        });
    }

    /** Muestra la escena con que empieza el ciclo (si la tiene) y luego los puestos. */
    private void empezarCiclo(Partida partida) {
        int ciclo = partida.getSimulador().getHistoria().getNumero();
        Runnable puestos = () -> {
            if (pantalla != null) {
                ver("juego");
                pantalla.empezarCiclo();
            }
        };
        if (!escena("ciclo " + ciclo, partida, () -> telon.accept(puestos))) {
            puestos.run();
        }
    }

    private void siguienteCiclo(Partida partida) {
        Historia historia = partida.getSimulador().getHistoria();
        telon.accept(() -> {
            historia.siguienteJornada();
            partida.guardar();
            if (historia.getEtapa() == Etapa.FINAL) {
                verFinal(partida, historia.getFinal(), historia.aciertos(), historia.decisiones(), historia.caja());
            } else {
                empezarCiclo(partida);
            }
        });
    }

    /** La escena del final y, después, los créditos. */
    private void verFinal(Partida partida, Historia.Final fin, int aciertos, int decisiones, long caja) {
        Arreglo<Guion.Linea> lineas = guion.escena("final " + fin.name().toLowerCase(), "jugador", partida.getJugador(),
                "aerolinea", Simulador.AEROLINEA, "ciclo", String.valueOf(Historia.JORNADAS), "caja", Dinero.corto(caja),
                "aciertos", (decisiones == 0 ? 0 : Math.round(100f * aciertos / decisiones)) + " %", "final", fin.getDescripcion());
        if (lineas.esVacio()) {
            verCreditos();
            return;
        }
        ver("dialogo");
        dialogo.mostrar(lineas, () -> telon.accept(this::verCreditos));
    }

    /** Muestra una escena del guion. Devuelve false (y no hace nada) si el guion no la tiene. */
    private boolean escena(String nombre, Partida partida, Runnable despues) {
        Historia historia = partida.getSimulador().getHistoria();
        Arreglo<Guion.Linea> lineas = guion.escena(nombre, "jugador", partida.getJugador(), "aerolinea", Simulador.AEROLINEA,
                "ciclo", String.valueOf(historia.getNumero()), "caja", Dinero.corto(historia.caja()), "aciertos",
                (historia.decisiones() == 0 ? 0 : Math.round(100f * historia.aciertos() / historia.decisiones())) + " %");
        if (lineas.esVacio()) {
            if (nombre.equals("intro")) {
                despues.run(); // sin introducción se pasa derecho al primer ciclo
                return true;
            }
            return false;
        }
        ver("dialogo");
        dialogo.mostrar(lineas, despues);
        return true;
    }

    /** Las pantallas que se están viendo (para las pruebas). */
    Component visible() {
        for (Component c : getComponents()) {
            if (c.isVisible()) {
                return c;
            }
        }
        return null;
    }
}
