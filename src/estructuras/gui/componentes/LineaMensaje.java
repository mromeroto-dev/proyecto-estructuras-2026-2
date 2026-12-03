package estructuras.gui.componentes;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.AlphaComposite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.BorderFactory;
import javax.swing.JLabel;

/**
 * La línea de mensajes de abajo de cada pantalla. Como el encabezado, si el
 * fondo de la pantalla es un sprite (ui/fondo, en pixel art) lleva detrás del
 * texto un velo claro (ver Tema.VELO), para que se lea sobre cualquier fondo.
 */
public class LineaMensaje extends JLabel {

    /** Crea la línea, vacía. */
    public LineaMensaje() {
        super(" ");
        setFont(Tema.NORMAL);
        setForeground(Tema.TEXTO_SUAVE);
        setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8)); // con aire a los lados, para el velo
    }

    /** Con un fondo de sprite, el velo detrás del texto (solo lo que ocupa). */
    @Override
    protected void paintComponent(Graphics g) {
        if (Tema.VELO > 0 && Tema.isPixelArt() && Sprites.real("ui/fondo") != null && !getText().isBlank()) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.configurar(g2);
            int ancho = Math.min(getWidth(), getPreferredSize().width);
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Tema.VELO / 100f));
            g2.setColor(Tema.PANEL);
            g2.fillRoundRect(0, 0, ancho, getHeight(), 10, 10);
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
