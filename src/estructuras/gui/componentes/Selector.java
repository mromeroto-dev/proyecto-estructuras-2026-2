package estructuras.gui.componentes;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.IntConsumer;
import javax.swing.JComponent;

/**
 * Selector dibujado a mano: una fila de opciones pegadas en la que siempre
 * hay una elegida (por ejemplo «Jornada 1 | Jornada 2 | Jornada 3»). Se
 * elige con un clic o con las flechas del teclado.
 *
 * Como en Deslizador, alCambiar se llama solo cuando el usuario elige, no
 * cuando el programa llama a setElegida.
 */
public class Selector extends JComponent {

    private static final int RELLENO = 16;   // a cada lado del texto de una opción
    private static final int RADIO = 12;

    /** Los textos de las opciones, en orden. */
    private final String[] opciones;
    /** La posición de la opción elegida, desde 0. */
    private int elegida;
    /** Qué hacer cuando el usuario elige otra opción. */
    private IntConsumer alCambiar = i -> { };

    /**
     * Crea un selector con la primera opción elegida.
     *
     * @param opciones los textos de las opciones, en orden
     * @throws IllegalArgumentException si no hay opciones
     */
    public Selector(String... opciones) {
        if (opciones.length == 0) {
            throw new IllegalArgumentException("El selector necesita al menos una opción");
        }
        this.opciones = opciones.clone();
        setFont(Tema.NEGRITA);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFocusable(true);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                elegirPorUsuario(opcionEn(e.getX()));
            }
        });
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_LEFT -> elegirPorUsuario(elegida - 1);
                    case KeyEvent.VK_RIGHT -> elegirPorUsuario(elegida + 1);
                    default -> { }
                }
            }
        });
    }

    /**
     * Define qué hacer cuando el usuario elige otra opción.
     *
     * @param alCambiar recibe la posición de la opción elegida, desde 0
     */
    public void setAlCambiar(IntConsumer alCambiar) {
        this.alCambiar = alCambiar;
    }

    /**
     * Devuelve la opción elegida.
     *
     * @return su posición, desde 0
     */
    public int getElegida() {
        return elegida;
    }

    /**
     * Elige una opción desde el programa (no llama a alCambiar).
     *
     * @param posicion la posición, desde 0 (se ajusta si está fuera del rango)
     */
    public void setElegida(int posicion) {
        elegida = Math.max(0, Math.min(opciones.length - 1, posicion));
        repaint();
    }

    private void elegirPorUsuario(int posicion) {
        int nueva = Math.max(0, Math.min(opciones.length - 1, posicion));
        if (nueva != elegida) {
            elegida = nueva;
            repaint();
            alCambiar.accept(nueva);
        }
    }

    /** El ancho de cada opción: todas iguales, las de la más larga. */
    private int anchoOpcion() {
        FontMetrics fm = getFontMetrics(getFont());
        int mayor = 0;
        for (String o : opciones) {
            mayor = Math.max(mayor, fm.stringWidth(o));
        }
        return mayor + 2 * RELLENO;
    }

    private int opcionEn(int x) {
        return Math.max(0, Math.min(opciones.length - 1, x / Math.max(1, anchoOpcion())));
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(anchoOpcion() * opciones.length + 1, getFontMetrics(getFont()).getHeight() + 14);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.configurar(g2);
        int ancho = anchoOpcion();
        int alto = getHeight() - 1;
        int total = ancho * opciones.length;

        if (!Sprites.marco(g2, "ui/selector", 0, 0, total + 1, alto + 1)) {
            g2.setColor(Tema.FONDO);
            g2.fillRoundRect(0, 0, total, alto, RADIO, RADIO);
            g2.setColor(Tema.BORDE);
            g2.drawRoundRect(0, 0, total, alto, RADIO, RADIO);
        }
        if (!Sprites.marco(g2, "ui/selector_elegido", elegida * ancho, 0, ancho, alto + 1)) {
            g2.setColor(isFocusOwner() ? Tema.PRIMARIO_PRESIONADO : Tema.PRIMARIO);
            g2.fillRoundRect(elegida * ancho, 0, ancho, alto, RADIO, RADIO);
        }

        FontMetrics fm = g2.getFontMetrics(getFont());
        g2.setFont(getFont());
        int y = (alto - fm.getHeight()) / 2 + fm.getAscent();
        for (int i = 0; i < opciones.length; i++) {
            g2.setColor(i == elegida ? Tema.TEXTO_SOBRE_COLOR : Tema.TEXTO);
            g2.drawString(opciones[i], i * ancho + (ancho - fm.stringWidth(opciones[i])) / 2, y);
        }
        g2.dispose();
    }
}
