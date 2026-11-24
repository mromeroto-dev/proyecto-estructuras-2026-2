package estructuras.gui.componentes;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JButton;

/**
 * Botón dibujado a mano: fondo redondeado que cambia de color al pasar
 * el mouse y al presionarlo. Sirve de ejemplo para crear otros componentes
 * propios sobrescribiendo paintComponent.
 */
public class BotonRedondeado extends JButton {

    private static final int RADIO = 14;

    /** true si va con los colores de acento (los del modo historia) en vez de los primarios. */
    private final boolean acento;

    /**
     * Crea un botón redondeado con los colores primarios.
     *
     * @param texto el texto del botón
     */
    public BotonRedondeado(String texto) {
        this(texto, false);
    }

    /**
     * Crea un botón redondeado.
     *
     * @param texto  el texto del botón
     * @param acento true para los colores de acento (Tema.ACENTO), false para los primarios
     */
    public BotonRedondeado(String texto, boolean acento) {
        super(texto);
        this.acento = acento;
        setFont(Tema.NEGRITA);
        setForeground(Tema.TEXTO_SOBRE_COLOR);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        // Se desactiva el dibujo por defecto de Swing para pintarlo nosotros
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(getText()) + 40, fm.getHeight() + 18);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.configurar(g2);

        // Con pixel art: el marco del estado (si falta el de presionado o el de encima, el normal)
        String base = acento ? "ui/boton_historia" : "ui/boton";
        String estado = getModel().isPressed() ? "_presionado" : getModel().isRollover() ? "_encima" : "";
        boolean conSprite = Sprites.marco(g2, base + estado, 0, 0, getWidth(), getHeight())
                || Sprites.marco(g2, base, 0, 0, getWidth(), getHeight());
        if (!conSprite) {
            if (getModel().isPressed()) {
                g2.setColor(acento ? Tema.ACENTO_PRESIONADO : Tema.PRIMARIO_PRESIONADO);
            } else if (getModel().isRollover()) {
                g2.setColor(acento ? Tema.ACENTO_HOVER : Tema.PRIMARIO_HOVER);
            } else {
                g2.setColor(acento ? Tema.ACENTO : Tema.PRIMARIO);
            }
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), RADIO, RADIO);
        }

        FontMetrics fm = g2.getFontMetrics();
        int x = (getWidth() - fm.stringWidth(getText())) / 2;
        int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g2.setColor(getForeground());
        g2.drawString(getText(), x, y);

        g2.dispose();
    }
}
