package estructuras.gui.componentes;

import estructuras.gui.Tema;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JToggleButton;

/**
 * Botón del menú lateral, dibujado a mano. Queda resaltado (con una barra
 * de color a la izquierda) mientras su sección está seleccionada.
 * Se agrupa con un ButtonGroup para que solo uno esté activo.
 */
public class BotonMenu extends JToggleButton {

    private static final int RADIO = 10;
    private static final int MARGEN_TEXTO = 16;

    /**
     * Crea un botón del menú.
     *
     * @param texto el nombre de la sección
     */
    public BotonMenu(String texto) {
        super(texto);
        setFont(Tema.NEGRITA);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(getText()) + MARGEN_TEXTO * 2, fm.getHeight() + 20);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.configurar(g2);

        if (isSelected()) {
            g2.setColor(Tema.MENU_SELECCION);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), RADIO, RADIO);
            g2.setColor(Tema.PRIMARIO);
            g2.fillRoundRect(0, 6, 4, getHeight() - 12, 4, 4);
        } else if (getModel().isRollover()) {
            g2.setColor(Tema.MENU_HOVER);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), RADIO, RADIO);
        }

        FontMetrics fm = g2.getFontMetrics();
        int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g2.setColor(isSelected() ? Color.WHITE : Tema.MENU_TEXTO);
        g2.drawString(getText(), MARGEN_TEXTO, y);

        g2.dispose();
    }
}
