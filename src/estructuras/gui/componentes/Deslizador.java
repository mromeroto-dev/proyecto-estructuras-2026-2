package estructuras.gui.componentes;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.IntConsumer;
import javax.swing.JComponent;

/**
 * Deslizador dibujado a mano para elegir un número entre un mínimo y un
 * máximo. Se mueve arrastrando con el mouse o con las flechas del teclado.
 *
 * alCambiar se llama solo cuando el usuario lo mueve, no cuando el programa
 * llama a setValor (así se puede corregir el valor sin entrar en un ciclo).
 */
public class Deslizador extends JComponent {

    private static final int RADIO_PERILLA = 9;
    private static final int ALTO_RIEL = 6;

    /** Valor más pequeño que se puede elegir. */
    private final int minimo;
    /** Valor más grande que se puede elegir. */
    private final int maximo;
    /** Valor actual. */
    private int valor;
    /** Qué hacer cuando el usuario cambia el valor. */
    private IntConsumer alCambiar = v -> { };

    /**
     * Crea un deslizador.
     *
     * @param minimo valor más pequeño
     * @param maximo valor más grande
     * @param valor  valor inicial (se ajusta si está fuera del rango)
     */
    public Deslizador(int minimo, int maximo, int valor) {
        this.minimo = minimo;
        this.maximo = maximo;
        this.valor = limitar(valor);
        setPreferredSize(new Dimension(260, 28));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFocusable(true);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                cambiarPorUsuario(valorEn(e.getX()));
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                cambiarPorUsuario(valorEn(e.getX()));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                repaint();
            }
        });

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_LEFT, KeyEvent.VK_DOWN -> cambiarPorUsuario(Deslizador.this.valor - 1);
                    case KeyEvent.VK_RIGHT, KeyEvent.VK_UP -> cambiarPorUsuario(Deslizador.this.valor + 1);
                    default -> { }
                }
            }
        });
    }

    /**
     * Define qué hacer cuando el usuario cambia el valor.
     *
     * @param alCambiar qué hacer cuando el usuario cambia el valor (recibe el valor nuevo)
     */
    public void setAlCambiar(IntConsumer alCambiar) {
        this.alCambiar = alCambiar;
    }

    /**
     * Devuelve el valor actual.
     *
     * @return el valor actual
     */
    public int getValor() {
        return valor;
    }

    /**
     * Cambia el valor desde el programa (no llama a alCambiar).
     *
     * @param valor el valor nuevo (se ajusta si está fuera del rango)
     */
    public void setValor(int valor) {
        this.valor = limitar(valor);
        repaint();
    }

    private void cambiarPorUsuario(int nuevo) {
        nuevo = limitar(nuevo);
        if (nuevo != valor) {
            valor = nuevo;
            repaint();
            alCambiar.accept(nuevo);
        }
    }

    /** Convierte una posición x del mouse en un valor. */
    private int valorEn(int x) {
        int ancho = getWidth() - 2 * RADIO_PERILLA;
        double fraccion = (double) (x - RADIO_PERILLA) / Math.max(1, ancho);
        return minimo + (int) Math.round(fraccion * (maximo - minimo));
    }

    private int limitar(int v) {
        return Math.max(minimo, Math.min(maximo, v));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.configurar(g2);

        int ancho = getWidth() - 2 * RADIO_PERILLA;
        int xPerilla = RADIO_PERILLA + (int) Math.round((double) (valor - minimo) / Math.max(1, maximo - minimo) * ancho);
        int yCentro = getHeight() / 2;

        // Riel: gris completo y azul hasta la perilla (o sus sprites)
        int yRiel = yCentro - ALTO_RIEL / 2;
        if (!Sprites.marco(g2, "ui/deslizador_riel", RADIO_PERILLA, yRiel, ancho, ALTO_RIEL)) {
            g2.setColor(Tema.BORDE);
            g2.fillRoundRect(RADIO_PERILLA, yRiel, ancho, ALTO_RIEL, ALTO_RIEL, ALTO_RIEL);
        }
        if (xPerilla > RADIO_PERILLA
                && !Sprites.marco(g2, "ui/deslizador_lleno", RADIO_PERILLA, yRiel, xPerilla - RADIO_PERILLA, ALTO_RIEL)) {
            g2.setColor(Tema.PRIMARIO);
            g2.fillRoundRect(RADIO_PERILLA, yRiel, xPerilla - RADIO_PERILLA, ALTO_RIEL, ALTO_RIEL, ALTO_RIEL);
        }

        // Perilla
        if (!Sprites.imagen(g2, "ui/deslizador_perilla", xPerilla - RADIO_PERILLA, yCentro - RADIO_PERILLA, RADIO_PERILLA * 2,
                RADIO_PERILLA * 2)) {
            g2.setColor(Tema.PANEL);
            g2.fillOval(xPerilla - RADIO_PERILLA, yCentro - RADIO_PERILLA, RADIO_PERILLA * 2, RADIO_PERILLA * 2);
            g2.setColor(isFocusOwner() ? Tema.PRIMARIO_PRESIONADO : Tema.PRIMARIO);
            g2.setStroke(new BasicStroke(3f));
            g2.drawOval(xPerilla - RADIO_PERILLA + 1, yCentro - RADIO_PERILLA + 1, RADIO_PERILLA * 2 - 2, RADIO_PERILLA * 2 - 2);
        }

        g2.dispose();
    }
}
