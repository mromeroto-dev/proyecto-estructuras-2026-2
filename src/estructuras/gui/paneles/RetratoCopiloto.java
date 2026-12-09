package estructuras.gui.paneles;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.ModuloVuelo.Gesto;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * El retrato del copiloto en el tablero del vuelo. Cada uno tiene el suyo en
 * copiloto/ («mayari») y, si se quiere, uno por gesto («mayari_habla»,
 * «mayari_alerta» y «mayari_interviene»); si falta el del gesto se usa el
 * retrato (o «mayari_normal»), y si no hay ninguno se dibuja una cara.
 */
final class RetratoCopiloto {

    /** El lado del retrato, en píxeles. */
    static final int LADO = 112;

    private RetratoCopiloto() {
    }

    /** El sprite del copiloto con ese gesto (o su retrato), o null si no hay. */
    static BufferedImage sprite(String dibujo, Gesto gesto) {
        BufferedImage sprite = Sprites.real("copiloto/" + dibujo + "_" + gesto.name().toLowerCase());
        if (sprite == null) {
            sprite = Sprites.real("copiloto/" + dibujo);
        }
        return sprite != null ? sprite : Sprites.real("copiloto/" + dibujo + "_normal");
    }

    /**
     * Dibuja la cara, mientras no exista el sprite.
     *
     * @param g2     el lápiz
     * @param dibujo quién es
     * @param x      x de la izquierda
     * @param y      y de arriba
     * @param gesto  el gesto
     * @param t      el tiempo, para la boca
     */
    static void dibujar(Graphics2D g2, String dibujo, int x, int y, Gesto gesto, double t) {
        Shape recorte = g2.getClip();
        Stroke trazo = g2.getStroke();
        g2.clip(new RoundRectangle2D.Double(x, y, LADO, LADO, 12, 12));
        int cx = x + LADO / 2;
        switch (dibujo) {
            case "luis" -> luis(g2, cx, y, gesto, t);
            case "copilot" -> robot(g2, cx, y, gesto, t);
            case "profesor" -> profesor(g2, cx, y, gesto, t);
            default -> practicante(g2, cx, y, gesto, t);
        }
        g2.setStroke(trazo);
        g2.setClip(recorte);
    }

    /** El practicante: la gorra del uniforme, los audífonos y una gota de sudor. */
    private static void practicante(Graphics2D g2, int cx, int y, Gesto gesto, double t) {
        camisa(g2, cx, y, Tema.PANEL, Tema.MENU_FONDO);
        cara(g2, cx, y);
        gorra(g2, cx, y, Tema.MENU_FONDO, Tema.ADVERTENCIA);
        audifonos(g2, cx, y);
        ojos(g2, cx, y, gesto, 0);
        boca(g2, cx, y, gesto, t);
        if (gesto == Gesto.ALERTA || gesto == Gesto.INTERVIENE) {
            g2.setColor(Tema.CIELO_ALTO);
            g2.fillOval(cx + 15, y + 38, 5, 8);
        }
    }

    /** Don Luis: las canas, las gafas, el bigote y el chaleco del SITP. */
    private static void luis(Graphics2D g2, int cx, int y, Gesto gesto, double t) {
        camisa(g2, cx, y, Tema.PRIMARIO, Tema.ADVERTENCIA);
        cara(g2, cx, y);
        g2.setColor(Tema.BORDE);
        g2.fillArc(cx - 23, y + 20, 46, 30, 10, 160);
        audifonos(g2, cx, y);
        ojos(g2, cx, y, gesto, 0);
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(Tema.PELIGRO);
        g2.drawOval(cx - 20, y + 39, 17, 14);
        g2.drawOval(cx + 3, y + 39, 17, 14);
        g2.drawLine(cx - 3, y + 45, cx + 3, y + 45);
        boca(g2, cx, y, gesto, t);
        g2.setColor(Tema.PERSONAJE_PELO);
        g2.fillArc(cx - 14, y + 52, 14, 10, 0, 180);
        g2.fillArc(cx, y + 52, 14, 10, 0, 180);
    }

    /** La IA: una pantalla con ojos, la antena y una boca de barras. */
    private static void robot(Graphics2D g2, int cx, int y, Gesto gesto, double t) {
        g2.setColor(Tema.TORMENTA);
        g2.fillRoundRect(cx - 34, y + 74, 68, 30, 16, 16);
        g2.fillRect(cx - 5, y + 66, 10, 12);
        g2.setStroke(new BasicStroke(3f));
        g2.drawLine(cx, y + 20, cx, y + 10);
        g2.setColor(gesto == Gesto.NORMAL || Math.sin(t * 9) < 0 ? Tema.PUESTO_INDICE : Tema.JUEGO_ORO);
        g2.fillOval(cx - 5, y + 4, 10, 10);
        g2.setColor(Tema.BORDE);
        g2.fillRoundRect(cx - 32, y + 18, 64, 50, 16, 16);
        g2.setColor(Tema.JUEGO_BORDE);
        g2.fillRoundRect(cx - 27, y + 23, 54, 40, 10, 10);
        Color luz = gesto == Gesto.INTERVIENE ? Tema.PELIGRO : gesto == Gesto.ALERTA ? Tema.JUEGO_ORO : Tema.CIELO_BAJO;
        g2.setColor(luz);
        boolean parpadea = t % 3 < 0.12;
        g2.fillRoundRect(cx - 18, y + 32 + (parpadea ? 5 : 0), 12, parpadea ? 3 : 12, 6, 6);
        g2.fillRoundRect(cx + 6, y + 32 + (parpadea ? 5 : 0), 12, parpadea ? 3 : 12, 6, 6);
        for (int k = 0; k < 7; k++) {
            int alto = gesto == Gesto.NORMAL ? 2 : 2 + (int) (6 * Math.abs(Math.sin(t * 12 + k * 1.7)));
            g2.fillRect(cx - 17 + 5 * k, y + 55 - alto / 2, 3, alto);
        }
    }

    /** El profe Jonatan: las gafas, el pelo, el saco y los audífonos puestos a la fuerza. */
    private static void profesor(Graphics2D g2, int cx, int y, Gesto gesto, double t) {
        camisa(g2, cx, y, Tema.MESA_BORDE, Color.WHITE);
        cara(g2, cx, y);
        g2.setColor(Tema.PERSONAJE_PELO);
        g2.fillArc(cx - 24, y + 16, 48, 42, 0, 180);
        g2.fillRect(cx - 24, y + 34, 5, 12);
        g2.fillRect(cx + 19, y + 34, 5, 12);
        audifonos(g2, cx, y);
        ojos(g2, cx, y, gesto, 1);
        g2.setColor(Tema.JUEGO_BORDE);
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(cx - 19, y + 40, 15, 12, 5, 5);
        g2.drawRoundRect(cx + 4, y + 40, 15, 12, 5, 5);
        g2.drawLine(cx - 4, y + 45, cx + 4, y + 45);
        if (gesto == Gesto.INTERVIENE) {
            g2.drawLine(cx - 19, y + 34, cx - 6, y + 38);
            g2.drawLine(cx + 19, y + 34, cx + 6, y + 38);
        }
        boca(g2, cx, y, gesto, t);
    }

    // --- Partes que se repiten ---

    private static void camisa(Graphics2D g2, int cx, int y, Color camisa, Color corbata) {
        g2.setColor(camisa);
        g2.fillRoundRect(cx - 34, y + 70, 68, 34, 22, 22);
        g2.setColor(corbata);
        g2.fillRect(cx - 3, y + 74, 6, 22);
    }

    private static void cara(Graphics2D g2, int cx, int y) {
        g2.setColor(Tema.PERSONAJE_PIEL);
        g2.fillOval(cx - 22, y + 24, 44, 50);
    }

    private static void gorra(Graphics2D g2, int cx, int y, Color color, Color escudo) {
        g2.setColor(color);
        g2.fillRoundRect(cx - 26, y + 14, 52, 20, 14, 14);
        g2.fillRect(cx - 30, y + 30, 60, 5);
        g2.setColor(escudo);
        g2.fillOval(cx - 5, y + 18, 10, 10);
    }

    private static void audifonos(Graphics2D g2, int cx, int y) {
        g2.setStroke(new BasicStroke(3f));
        g2.setColor(Tema.TORMENTA);
        g2.fillRoundRect(cx - 28, y + 42, 8, 16, 6, 6);
        g2.fillRoundRect(cx + 20, y + 42, 8, 16, 6, 6);
        g2.drawLine(cx + 22, y + 56, cx + 8, y + 66);
    }

    private static void ojos(Graphics2D g2, int cx, int y, Gesto gesto, int baja) {
        g2.setColor(Tema.TEXTO);
        int ojo = gesto == Gesto.ALERTA || gesto == Gesto.INTERVIENE ? 6 : 4;
        g2.fillOval(cx - 11 - ojo / 2, y + 46 + baja - ojo / 2, ojo, ojo);
        g2.fillOval(cx + 11 - ojo / 2, y + 46 + baja - ojo / 2, ojo, ojo);
    }

    private static void boca(Graphics2D g2, int cx, int y, Gesto gesto, double t) {
        g2.setColor(Tema.TEXTO);
        g2.setStroke(new BasicStroke(1.4f));
        if (gesto == Gesto.NORMAL) {
            g2.drawArc(cx - 7, y + 56, 14, 8, 200, 140);
        } else if (gesto == Gesto.INTERVIENE) {
            g2.fillRect(cx - 7, y + 62, 14, 3);
        } else {
            boolean abierta = Math.sin(t * 14) > 0;
            g2.fillOval(cx - 5, y + 59, 10, abierta ? 9 : 4);
        }
    }
}
