package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;

/**
 * Lo que se repite al dibujar las pantallas del juego: letras con borde,
 * textos en varios renglones, transparencias y curvas para las animaciones.
 */
final class Lapiz {

    private Lapiz() {
    }

    // --- Textos ---

    /**
     * Escribe un texto con borde, con la fuente actual del lápiz.
     *
     * @param g2      el lápiz
     * @param texto   el texto
     * @param x       x de la izquierda
     * @param base    la línea base del texto
     * @param relleno el color de las letras
     * @param borde   el color del borde
     * @param grosor  cuánto sobresale el borde, en píxeles
     */
    static void conBorde(Graphics2D g2, String texto, double x, double base, Color relleno, Color borde, double grosor) {
        if (texto.isBlank()) {
            return;
        }
        Shape letras = new TextLayout(texto, g2.getFont(), g2.getFontRenderContext())
                .getOutline(AffineTransform.getTranslateInstance(x, base));
        Stroke antes = g2.getStroke();
        g2.setStroke(new BasicStroke((float) (2 * grosor), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(borde);
        g2.draw(letras);
        g2.setStroke(antes);
        g2.setColor(relleno);
        g2.fill(letras);
    }

    /** Como conBorde, pero con el texto centrado en (cx, cy). */
    static void conBordeCentrado(Graphics2D g2, String texto, double cx, double cy, Color relleno, Color borde, double grosor) {
        FontMetrics fm = g2.getFontMetrics();
        conBorde(g2, texto, cx - fm.stringWidth(texto) / 2.0, cy - fm.getHeight() / 2.0 + fm.getAscent(), relleno, borde, grosor);
    }

    /** Escribe un texto centrado en (cx, cy), con la fuente y el color actuales. */
    static void centrado(Graphics2D g2, String texto, double cx, double cy) {
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(texto, (float) (cx - fm.stringWidth(texto) / 2.0), (float) (cy - fm.getHeight() / 2.0 + fm.getAscent()));
    }

    /**
     * Parte un texto en renglones que quepan en un ancho (por palabras; una
     * palabra más larga que el ancho queda sola).
     *
     * @param fm    la medida de la fuente
     * @param texto el texto
     * @param ancho el ancho disponible
     * @return los renglones (al menos uno)
     */
    static Arreglo<String> partir(FontMetrics fm, String texto, int ancho) {
        Arreglo<String> renglones = new Arreglo<>();
        StringBuilder actual = new StringBuilder();
        for (String palabra : texto.split(" ")) {
            String probado = actual.length() == 0 ? palabra : actual + " " + palabra;
            if (actual.length() > 0 && fm.stringWidth(probado) > ancho) {
                renglones.agregar(actual.toString());
                actual.setLength(0);
                actual.append(palabra);
            } else {
                actual.setLength(0);
                actual.append(probado);
            }
        }
        renglones.agregar(actual.toString());
        return renglones;
    }

    /** El texto, cortado con «…» si no cabe en el ancho. */
    static String recortar(FontMetrics fm, String texto, int ancho) {
        if (fm.stringWidth(texto) <= ancho) {
            return texto;
        }
        String corto = texto;
        while (corto.length() > 1 && fm.stringWidth(corto + "…") > ancho) {
            corto = corto.substring(0, corto.length() - 1);
        }
        return corto.trim() + "…";
    }

    // --- Colores y transparencia ---

    /** Dibuja algo con transparencia (0 no se ve, 1 se ve entero). */
    static void conAlfa(Graphics2D g2, double alfa, Runnable dibujo) {
        Composite antes = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) entre0y1(alfa)));
        dibujo.run();
        g2.setComposite(antes);
    }

    /** Un color entre dos: 0 es el primero y 1 el segundo. */
    static Color mezclar(Color a, Color b, double u) {
        double v = entre0y1(u);
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * v),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * v),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * v));
    }

    /** El color, más claro (u de 0 a 1). */
    static Color aclarar(Color c, double u) {
        return mezclar(c, Color.WHITE, u);
    }

    /** El color, más oscuro (u de 0 a 1). */
    static Color oscurecer(Color c, double u) {
        return mezclar(c, Color.BLACK, u);
    }

    // --- Curvas ---

    /** u, sin salirse de 0 a 1. */
    static double entre0y1(double u) {
        return Math.max(0, Math.min(1, u));
    }

    /** Arranca y termina despacio (de 0 a 1). */
    static double suave(double u) {
        return 0.5 - 0.5 * Math.cos(Math.PI * entre0y1(u));
    }

    /** Llega pasándose un poco y se devuelve (de 0 a 1). */
    static double rebote(double u) {
        double v = entre0y1(u) - 1;
        return 1 + 2.4 * v * v * v + 1.4 * v * v;
    }
}
