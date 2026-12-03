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
 * El retrato del copiloto en el tablero del vuelo. Cada uno tiene sus sprites
 * en copiloto/ («gladys_normal», «gladys_habla», «gladys_alerta» y
 * «gladys_interviene»); si falta el del gesto se usa el normal, y si no hay
 * ninguno se dibuja: cada uno de los de siempre tiene su cara, y los demás, la
 * del primero.
 */
final class RetratoCopiloto {

    /** El lado del retrato: un sprite de 32 px a escala 3. */
    static final int LADO = 96;

    private RetratoCopiloto() {
    }

    /** El sprite del copiloto con ese gesto, o null si no hay. */
    static BufferedImage sprite(String dibujo, Gesto gesto) {
        BufferedImage sprite = Sprites.de("copiloto/" + dibujo + "_" + gesto.name().toLowerCase());
        return sprite != null ? sprite : Sprites.de("copiloto/" + dibujo + "_normal");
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
            case "gladys" -> gladys(g2, cx, y, gesto, t);
            case "capi" -> capi(g2, cx, y, gesto, t);
            case "robot" -> robot(g2, cx, y, gesto, t);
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

    /** Doña Gladys: el pelo crespo, las gafas, los aretes y el chaleco del SITP. */
    private static void gladys(Graphics2D g2, int cx, int y, Gesto gesto, double t) {
        g2.setColor(Tema.PERSONAJE_PELO);
        for (int k = 0; k < 9; k++) {
            double a = Math.PI * (0.95 + 1.1 * k / 8.0);
            g2.fillOval((int) (cx + 25 * Math.cos(a)) - 11, (int) (y + 44 + 25 * Math.sin(a)) - 11, 22, 22);
        }
        g2.fillOval(cx - 33, y + 44, 18, 26);
        g2.fillOval(cx + 15, y + 44, 18, 26);
        camisa(g2, cx, y, Tema.PRIMARIO, Tema.ADVERTENCIA);
        cara(g2, cx, y);
        g2.setColor(Tema.PERSONAJE_PELO);
        g2.fillArc(cx - 23, y + 20, 46, 30, 10, 160);
        audifonos(g2, cx, y);
        ojos(g2, cx, y, gesto, 0);
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(Tema.PELIGRO);
        g2.drawOval(cx - 20, y + 39, 17, 14);
        g2.drawOval(cx + 3, y + 39, 17, 14);
        g2.drawLine(cx - 3, y + 45, cx + 3, y + 45);
        g2.setColor(Tema.JUEGO_ORO);
        g2.fillOval(cx - 26, y + 60, 6, 6);
        g2.fillOval(cx + 20, y + 60, 6, 6);
        boca(g2, cx, y, gesto, t);
    }

    /** El capi Bermúdez: la gorra de capitán, el bigote blanco y los ojos que se le cierran. */
    private static void capi(Graphics2D g2, int cx, int y, Gesto gesto, double t) {
        camisa(g2, cx, y, Tema.MENU_FONDO, Tema.JUEGO_ORO);
        g2.setColor(Tema.JUEGO_ORO);
        for (int k = 0; k < 3; k++) {
            g2.fillRect(cx - 30, y + 78 + 5 * k, 12, 2);
            g2.fillRect(cx + 18, y + 78 + 5 * k, 12, 2);
        }
        g2.setColor(Tema.BORDE);
        g2.fillOval(cx - 26, y + 34, 12, 22); // las canas
        g2.fillOval(cx + 14, y + 34, 12, 22);
        cara(g2, cx, y);
        gorra(g2, cx, y, Tema.PANEL, Tema.JUEGO_ORO);
        g2.setColor(Tema.MENU_FONDO);
        g2.fillRect(cx - 30, y + 30, 60, 5);
        boolean dormido = gesto == Gesto.NORMAL;
        if (dormido) {
            g2.setColor(Tema.TEXTO);
            g2.setStroke(new BasicStroke(2f));
            g2.drawArc(cx - 16, y + 42, 10, 6, 180, 180);
            g2.drawArc(cx + 6, y + 42, 10, 6, 180, 180);
            g2.setFont(Tema.NEGRITA);
            g2.setColor(Tema.MENU_TEXTO);
            double u = (t / 2) % 1;
            g2.drawString("z", cx + 30, (int) (y + 30 - 14 * u));
        } else {
            ojos(g2, cx, y, gesto, 0);
        }
        boca(g2, cx, y, gesto, t);
        g2.setColor(Color.WHITE);
        g2.fillArc(cx - 15, y + 51, 16, 12, 0, 180);
        g2.fillArc(cx - 1, y + 51, 16, 12, 0, 180);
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
