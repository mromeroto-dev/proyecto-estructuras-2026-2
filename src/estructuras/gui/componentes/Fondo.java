package estructuras.gui.componentes;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import javax.swing.JPanel;

/**
 * Un panel con fondo: un sprite (ver Sprites.fondo: pequeño, en mosaico;
 * grande, una escena que llena el panel) o, si no existe, un color liso. Lo
 * usan las pantallas (ui/fondo) y el menú (ui/fondo_menu).
 */
public class Fondo extends JPanel {

    /** El sprite del fondo, por ejemplo "ui/fondo". */
    private final String sprite;

    /**
     * Crea un panel con fondo.
     *
     * @param layout la distribución de sus componentes
     * @param sprite el sprite del fondo (en mosaico o como escena)
     * @param color  el color si no hay sprite
     */
    public Fondo(LayoutManager layout, String sprite, Color color) {
        super(layout);
        this.sprite = sprite;
        setBackground(color);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.configurar(g2);
        if (!Sprites.fondo(g2, sprite, 0, 0, getWidth(), getHeight())) {
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
        }
        g2.dispose();
    }
}
