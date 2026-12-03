package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Aviones;
import estructuras.gui.Dinero;
import estructuras.simulacion.AjustesGuardados;
import estructuras.simulacion.Flota;
import estructuras.simulacion.Guion;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.Historia.Final;
import estructuras.simulacion.Logro;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import estructuras.simulacion.Partida;
import estructuras.simulacion.Partidas;
import estructuras.simulacion.Progreso;
import estructuras.simulacion.Simulador;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.function.Consumer;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;

/**
 * El juego: el menú inicial, los créditos, los logros, las escenas del guion y
 * la partida. Muestra una pantalla a la vez y decide cuál sigue: de una
 * partida nueva, la introducción; al empezar cada ciclo, su escena (si la
 * tiene) y los puestos; y al terminar el último, el final, el avión que
 * desbloquea (si es nuevo) y los créditos. Encima de todo salen los logros que
 * se van consiguiendo.
 *
 * @serial exclude
 */
public final class Juego extends JLayeredPane {

    private final CardLayout tarjetas = new CardLayout();
    private final JPanel pantallas = new JPanel(tarjetas);
    private final AvisoLogro aviso = new AvisoLogro();
    private final Partidas partidas;
    private final Progreso progreso;
    private final AjustesGuardados ajustes;
    private final Consumer<Runnable> telon;
    private final PantallaMenu menu;
    private final PantallaCreditos creditos;
    private final PantallaLogros logros;
    private final PantallaDesbloqueo desbloqueo = new PantallaDesbloqueo();
    private final PantallaDialogo dialogo = new PantallaDialogo();
    private Guion guion = new Guion();
    private PantallaJuego pantalla;   // la partida en juego, o null
    private boolean fueALaConsola;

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
        this.partidas = partidas;
        this.ajustes = ajustes;
        this.telon = telon;
        progreso = partidas.getProgreso();
        progreso.alLograr(aviso::agregar);
        creditos = new PantallaCreditos(() -> progreso.lograr(Logro.LECTOR));
        logros = new PantallaLogros(progreso);
        ponerInsignia();
        menu = new PantallaMenu(partidas, this::jugar, () -> telon.accept(this::verCreditos), () -> telon.accept(this::verLogros),
                () -> {
                    fueALaConsola = true;
                    alConsola.run();
                }, alSalir);
        pantallas.add(menu, "menu");
        pantallas.add(creditos, "creditos");
        pantallas.add(logros, "logros");
        pantallas.add(desbloqueo, "desbloqueo");
        pantallas.add(dialogo, "dialogo");
        add(pantallas, Integer.valueOf(0));
        add(aviso, Integer.valueOf(100));
    }

    @Override
    public void doLayout() {
        pantallas.setBounds(0, 0, getWidth(), getHeight());
        aviso.setBounds(0, 0, getWidth(), getHeight());
    }

    @Override
    public Dimension getPreferredSize() {
        return pantallas.getPreferredSize();
    }

    private void ver(String pantalla) {
        aviso.setDetenido(pantalla.equals("desbloqueo") || pantalla.equals("logros"));
        tarjetas.show(pantallas, pantalla);
        pantallas.revalidate();
        pantallas.repaint();
    }

    /** El avión del menú es el último que se desbloqueó. */
    private void ponerInsignia() {
        Arreglo<Final> finales = progreso.getFinales();
        for (int k = 0; k < finales.longitud(); k++) {
            Arreglo<ModeloAvion> suyos = Flota.desbloquea(finales.obtener(k));
            if (!suyos.esVacio()) {
                Aviones.setInsignia(suyos.obtener(suyos.longitud() - 1).nombre());
            }
        }
    }

    /** Vuelve al menú inicial (deja la partida que haya: ya está guardada). */
    public void verMenu() {
        quitarPartida();
        menu.refrescar();
        ver("menu");
        if (fueALaConsola) {
            fueALaConsola = false;
            progreso.lograr(Logro.HACKER); // al volver: allá no se vería
        }
    }

    private void verCreditos() {
        creditos.empezar(() -> telon.accept(this::verMenu));
        ver("creditos");
    }

    private void verLogros() {
        logros.empezar(() -> telon.accept(this::verMenu));
        ver("logros");
    }

    private void quitarPartida() {
        if (pantalla != null) {
            pantalla.cerrar();
            pantallas.remove(pantalla);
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
            pantallas.add(pantalla, "juego");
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

    /** La escena del final y, después, el avión que desbloquea (la primera vez) y los créditos. */
    private void verFinal(Partida partida, Final fin, int aciertos, int decisiones, long caja) {
        Runnable despues = this::verCreditos;
        if (progreso.agregarFinal(fin) && !Flota.desbloquea(fin).esVacio()) {
            ModeloAvion modelo = Flota.desbloquea(fin).obtener(0);
            ponerInsignia();
            despues = () -> {
                desbloqueo.mostrar(modelo, fin, () -> telon.accept(this::verCreditos));
                ver("desbloqueo");
            };
        }
        Runnable alTerminar = despues;
        Arreglo<Guion.Linea> lineas = guion.escena("final " + fin.name().toLowerCase(), "jugador", partida.getJugador(),
                "aerolinea", Simulador.AEROLINEA, "ciclo", String.valueOf(Historia.JORNADAS), "caja", Dinero.corto(caja),
                "aciertos", (decisiones == 0 ? 0 : Math.round(100f * aciertos / decisiones)) + " %", "final", fin.getDescripcion());
        if (lineas.esVacio()) {
            alTerminar.run();
            return;
        }
        ver("dialogo");
        dialogo.mostrar(lineas, () -> telon.accept(alTerminar));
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
        for (Component c : pantallas.getComponents()) {
            if (c.isVisible()) {
                return c;
            }
        }
        return null;
    }
}
