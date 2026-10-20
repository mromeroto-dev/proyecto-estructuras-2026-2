package estructuras.gui.componentes;

import estructuras.gui.Tema;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JButton;

/**
 * Botón dibujado a mano: fondo redondeado que cambia de color al pasar
 * el mouse y al presionarlo. Sirve de ejemplo para crear otros componentes
 * propios sobrescribiendo paintComponent.
 */
public class BotonRedondeado extends JButton {

    private static final int RADIO = 14;

    public BotonRedondeado(String texto) {
        super(texto);
        setFont(Tema.NEGRITA);
        setForeground(java.awt.Color.WHITE);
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
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (getModel().isPressed()) {
            g2.setColor(Tema.PRIMARIO_PRESIONADO);
        } else if (getModel().isRollover()) {
            g2.setColor(Tema.PRIMARIO_HOVER);
        } else {
            g2.setColor(Tema.PRIMARIO);
        }
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), RADIO, RADIO);

        FontMetrics fm = g2.getFontMetrics();
        int x = (getWidth() - fm.stringWidth(getText())) / 2;
        int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g2.setColor(getForeground());
        g2.drawString(getText(), x, y);

        g2.dispose();
    }
}
