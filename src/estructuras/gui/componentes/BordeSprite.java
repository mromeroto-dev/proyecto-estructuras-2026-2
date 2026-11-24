package estructuras.gui.componentes;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.image.BufferedImage;
import javax.swing.border.Border;

/**
 * El borde de las tarjetas: un marco en nueve trozos (ver Sprites.marco) o,
 * si el sprite no existe, una línea de Tema.BORDE. Con sprite, el borde mide
 * lo que mide un tercio del PNG a Tema.ESCALA_PIXEL, y el centro del marco
 * queda debajo de lo que tenga la tarjeta adentro.
 */
public class BordeSprite implements Border {

    /** El sprite del marco, por ejemplo "ui/tarjeta". */
    private final String sprite;

    /**
     * Crea el borde.
     *
     * @param sprite el sprite del marco
     */
    public BordeSprite(String sprite) {
        this.sprite = sprite;
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int ancho, int alto) {
        Graphics2D g2 = (Graphics2D) g.create();
        if (!Sprites.marco(g2, sprite, x, y, ancho, alto)) {
            g2.setColor(Tema.BORDE);
            g2.drawRect(x, y, ancho - 1, alto - 1);
        }
        g2.dispose();
    }

    @Override
    public Insets getBorderInsets(Component c) {
        BufferedImage img = Sprites.de(sprite);
        if (img == null) {
            return new Insets(1, 1, 1, 1);
        }
        int lado = (img.getWidth() / 3) * Tema.ESCALA_PIXEL;
        int arriba = (img.getHeight() / 3) * Tema.ESCALA_PIXEL;
        return new Insets(arriba, lado, arriba, lado);
    }

    @Override
    public boolean isBorderOpaque() {
        return false;
    }
}
