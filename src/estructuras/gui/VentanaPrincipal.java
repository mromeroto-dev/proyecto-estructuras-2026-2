package estructuras.gui;

import estructuras.gui.componentes.BarraDesplazamiento;
import estructuras.gui.componentes.Zoom;
import estructuras.gui.juego.Juego;
import estructuras.simulacion.Partidas;
import estructuras.simulacion.Simulador;
import java.awt.AlphaComposite;
import java.awt.CardLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.UIManager;

/**
 * La ventana: arranca en el juego (con su menú inicial) y desde ahí se abre la
 * vista de consola, que tiene cada módulo por su cuenta. Al cambiar de
 * pantalla baja un telón: se oscurece un momento y vuelve a aclarar.
 *
 * @serial exclude
 */
public class VentanaPrincipal extends JFrame {

    /** El tamaño para el que está pensado el juego: en una ventana más grande, se amplía. */
    private static final Dimension TAMANO_JUEGO = new Dimension(1300, 780);
    private static final double ZOOM_MAXIMO = 2.5;

    private final CardLayout tarjetas = new CardLayout();
    private final JPanel raiz = new JPanel(tarjetas);
    private final Telon telon = new Telon();
    private final Juego juego;
    private final Consola consola;

    /**
     * Crea la ventana en el menú del juego, con las casillas de guardado de siempre.
     *
     * @param simulador la simulación de la consola (sus ajustes son también la dificultad del juego)
     */
    public VentanaPrincipal(Simulador simulador) {
        this(simulador, new Partidas());
    }

    /**
     * Crea la ventana en el menú del juego.
     *
     * @param simulador la simulación de la consola (sus ajustes son también la dificultad del juego)
     * @param partidas  las casillas de guardado
     */
    public VentanaPrincipal(Simulador simulador, Partidas partidas) {
        super(Simulador.AEROLINEA + " · Simulador de aerolínea");
        estiloDeSwing();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 680));
        // Arranca más grande si la pantalla lo permite, para que los aviones de 9 columnas
        // quepan junto a la cola de abordaje sin barra de desplazamiento horizontal
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.max(1100, Math.min(1320, pantalla.width - 40)), Math.max(680, Math.min(820, pantalla.height - 40)));
        setLocationRelativeTo(null);

        juego = new Juego(partidas, simulador.getAjustesGuardados(), telon::cambiar, () -> telon.cambiar(this::mostrarConsola),
                () -> dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING)));
        consola = new Consola(simulador, partidas.getProgreso(), () -> telon.cambiar(this::mostrarJuego));
        consola.alAbrir(seccion -> {
            if (seccion.equals("Historia")) {
                juego.vioLaHistoria();
            }
        });
        // El juego se amplía con la ventana (en una pantalla grande, todo se vería muy chiquito)
        raiz.add(new Zoom(juego, TAMANO_JUEGO, ZOOM_MAXIMO), "juego");
        raiz.add(consola, "consola");
        setContentPane(raiz);
        setGlassPane(telon);
    }

    /** Pasa al menú del juego. */
    public void mostrarJuego() {
        juego.verMenu();
        tarjetas.show(raiz, "juego");
    }

    /** Pasa a la vista de consola. */
    public void mostrarConsola() {
        tarjetas.show(raiz, "consola");
    }

    /**
     * Devuelve la vista de consola (para abrir una de sus secciones, por ejemplo).
     *
     * @return la consola
     */
    public Consola getConsola() {
        return consola;
    }

    /**
     * Devuelve el juego.
     *
     * @return el juego
     */
    public Juego getJuego() {
        return juego;
    }

    /**
     * Lo que Swing dibuja por su cuenta también sigue a Tema: las barras de
     * desplazamiento (BarraDesplazamiento, con sus sprites), los mensajes que
     * aparecen al pasar el mouse y las ventanas de aviso. Se llama antes de
     * crear las pantallas, porque solo afecta a lo que se cree después.
     */
    private static void estiloDeSwing() {
        UIManager.put("ScrollBarUI", BarraDesplazamiento.class.getName());
        UIManager.put("ToolTip.background", Tema.PANEL);
        UIManager.put("ToolTip.foreground", Tema.TEXTO);
        UIManager.put("ToolTip.font", Tema.PEQUENA);
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Tema.BORDE),
                BorderFactory.createEmptyBorder(3, 6, 3, 6)));
        UIManager.put("OptionPane.messageFont", Tema.NORMAL);
        UIManager.put("OptionPane.buttonFont", Tema.NEGRITA);
    }

    /** El telón: tapa la ventana, hace el cambio cuando está negra y se vuelve a abrir. */
    private static final class Telon extends JComponent {

        private static final double PASO = 0.14;
        private double tapado;
        private boolean bajando;
        private Runnable cambio = () -> { };
        private final Timer reloj = new Timer(25, e -> avanzar());

        Telon() {
            addMouseListener(new MouseAdapter() { }); // mientras cambia, los clics no hacen nada
            setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
        }

        /** Hace un cambio de pantalla detrás del telón (si la ventana no se ve, de una vez). */
        void cambiar(Runnable cambio) {
            if (!getRootPane().isShowing()) {
                cambio.run();
                return;
            }
            if (bajando) {
                return; // ya hay un cambio en camino
            }
            this.cambio = cambio;
            bajando = true;
            setVisible(true);
            reloj.start();
        }

        private void avanzar() {
            tapado += bajando ? PASO : -PASO;
            if (bajando && tapado >= 1) {
                tapado = 1;
                bajando = false;
                Runnable hacer = cambio;
                cambio = () -> { };
                hacer.run();
            } else if (!bajando && tapado <= 0) {
                tapado = 0;
                reloj.stop();
                setVisible(false);
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, tapado))));
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }
}
