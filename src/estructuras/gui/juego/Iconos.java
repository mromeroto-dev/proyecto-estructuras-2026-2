package estructuras.gui.juego;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.Historia.Etapa;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * Los íconos del juego. Si existe el sprite (juego/icono_ y su nombre) se usa
 * ese; si no, se dibuja uno de un solo color, pensado en una cuadrícula de 24 × 24.
 */
final class Iconos {

    private Iconos() {
    }

    /**
     * Devuelve el nombre del ícono de un puesto.
     *
     * @param puesto la etapa
     * @return por ejemplo "migracion" (su sprite es juego/icono_migracion)
     */
    static String de(Etapa puesto) {
        return switch (puesto) {
            case INDICE -> "indice";
            case DESTINO -> "rutas";
            case PISTA -> "pista";
            case ASIENTOS -> "asientos";
            case MIGRACION -> "migracion";
            case ABORDAJE -> "abordaje";
            case VUELO -> "vuelo";
            case BALANCE, FINAL -> "historia";
        };
    }

    /**
     * Devuelve el color de un puesto mientras se está haciendo.
     *
     * @param puesto la etapa
     * @return su color, de Tema
     */
    static Color colorDe(Etapa puesto) {
        return switch (puesto) {
            case INDICE -> Tema.PUESTO_INDICE;
            case DESTINO -> Tema.PUESTO_RUTAS;
            case PISTA -> Tema.PUESTO_PISTA;
            case ASIENTOS -> Tema.PUESTO_ASIENTOS;
            case MIGRACION -> Tema.PUESTO_MIGRACION;
            case ABORDAJE -> Tema.PUESTO_ABORDAJE;
            case VUELO -> Tema.PUESTO_VUELO;
            case BALANCE, FINAL -> Tema.JUEGO_ORO;
        };
    }

    /**
     * Dibuja un ícono centrado y del color dado, también si tiene sprite: el
     * sprite se tiñe (lo blanco queda del color y lo demás se oscurece igual).
     * Sirve para un ícono blanco sobre un fondo claro.
     *
     * @param g2     el lápiz
     * @param nombre el ícono (ver dibujar)
     * @param cx     x del centro
     * @param cy     y del centro
     * @param tam    el lado
     * @param color  el color
     */
    static void dibujarTenido(Graphics2D g2, String nombre, double cx, double cy, double tam, Color color) {
        BufferedImage img = Sprites.de("juego/icono_" + nombre);
        if (img == null) {
            dibujar(g2, nombre, cx, cy, tam, color);
            return;
        }
        BufferedImage tenido = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int p = img.getRGB(x, y);
                int r = (p >> 16 & 255) * color.getRed() / 255;
                int v = (p >> 8 & 255) * color.getGreen() / 255;
                int a = (p & 255) * color.getBlue() / 255;
                tenido.setRGB(x, y, p & 0xFF000000 | r << 16 | v << 8 | a);
            }
        }
        Object antes = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int lado = (int) Math.round(tam);
        g2.drawImage(tenido, (int) Math.round(cx - tam / 2), (int) Math.round(cy - tam / 2), lado, lado, null);
        if (antes != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, antes);
        }
    }

    /**
     * Dibuja un ícono centrado.
     *
     * @param g2     el lápiz
     * @param nombre el ícono (de un puesto, o "candado", "chulo", "pausa", "negativos", "celular" o "basura")
     * @param cx     x del centro
     * @param cy     y del centro
     * @param tam    el lado
     * @param color  el color, si no hay sprite
     */
    static void dibujar(Graphics2D g2, String nombre, double cx, double cy, double tam, Color color) {
        if (Sprites.centrado(g2, "juego/icono_" + nombre, cx, cy, tam, tam)) {
            return;
        }
        AffineTransform antes = g2.getTransform();
        Stroke trazo = g2.getStroke();
        g2.translate(cx - tam / 2, cy - tam / 2);
        g2.scale(tam / 24, tam / 24);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (nombre) {
            case "indice" -> indice(g2);
            case "rutas" -> rutas(g2);
            case "pista" -> pista(g2);
            case "asientos" -> asientos(g2);
            case "migracion" -> migracion(g2);
            case "abordaje" -> abordaje(g2);
            case "vuelo" -> avion(g2);
            case "candado" -> candado(g2);
            case "chulo" -> {
                g2.setStroke(new BasicStroke(3.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                linea(g2, 5, 13, 10, 18, 19, 7);
            }
            case "pausa" -> {
                g2.fill(new RoundRectangle2D.Double(5, 4, 5, 16, 2, 2));
                g2.fill(new RoundRectangle2D.Double(14, 4, 5, 16, 2, 2));
            }
            case "negativos" -> {
                linea(g2, 4, 6, 14, 6);
                linea(g2, 4, 12, 14, 12);
                linea(g2, 4, 18, 14, 18);
                g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                linea(g2, 19, 5, 19, 13);
                g2.fill(new Ellipse2D.Double(17.4, 17, 3.2, 3.2));
            }
            case "celular" -> {
                g2.draw(new RoundRectangle2D.Double(7, 2, 10, 20, 3, 3));
                g2.fill(new Ellipse2D.Double(11, 18, 2, 2));
                linea(g2, 10, 5, 14, 5);
            }
            case "basura" -> {
                linea(g2, 4, 6, 20, 6);
                linea(g2, 9, 6, 10, 3, 14, 3, 15, 6);
                linea(g2, 6, 6, 7, 21, 17, 21, 18, 6);
                linea(g2, 10, 10, 10, 17);
                linea(g2, 14, 10, 14, 17);
            }
            default -> g2.fill(new Ellipse2D.Double(6, 6, 12, 12));
        }
        g2.setStroke(trazo);
        g2.setTransform(antes);
    }

    /** Un árbol: la raíz y dos hijos. */
    private static void indice(Graphics2D g2) {
        linea(g2, 12, 6, 6, 17);
        linea(g2, 12, 6, 18, 17);
        punto(g2, 12, 6, 3.6);
        punto(g2, 6, 17, 3.6);
        punto(g2, 18, 17, 3.6);
    }

    /** Un grafo: cuatro vértices unidos. */
    private static void rutas(Graphics2D g2) {
        linea(g2, 5, 17, 10, 6, 19, 9, 16, 19, 5, 17);
        linea(g2, 10, 6, 16, 19);
        punto(g2, 5, 17, 2.8);
        punto(g2, 10, 6, 2.8);
        punto(g2, 19, 9, 2.8);
        punto(g2, 16, 19, 2.8);
    }

    /** Una pista en perspectiva, con su línea del medio. */
    private static void pista(Graphics2D g2) {
        linea(g2, 9, 3, 3, 21);
        linea(g2, 15, 3, 21, 21);
        linea(g2, 12, 4, 12, 7);
        linea(g2, 12, 11, 12, 14);
        linea(g2, 12, 18, 12, 21);
    }

    /** Una silla de avión de lado. */
    private static void asientos(Graphics2D g2) {
        g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        linea(g2, 7, 4, 9, 15, 18, 15);
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        linea(g2, 11, 10, 17, 10);
        linea(g2, 10, 18, 9, 21);
        linea(g2, 17, 18, 18, 21);
    }

    /** Un pasaporte con su escudo. */
    private static void migracion(Graphics2D g2) {
        g2.draw(new RoundRectangle2D.Double(5, 2.5, 14, 19, 3, 3));
        g2.draw(new Ellipse2D.Double(8.5, 6.5, 7, 7));
        linea(g2, 8.5, 10, 15.5, 10);
        linea(g2, 8.5, 17.5, 15.5, 17.5);
    }

    /** Tres personas en fila. */
    private static void abordaje(Graphics2D g2) {
        for (int k = 0; k < 3; k++) {
            double x = 5 + k * 7;
            double y = 9 - k * 1.2;
            punto(g2, x, y, 2.6);
            g2.fill(new Arc2D.Double(x - 3.6, y + 3.4, 7.2, 14, 0, 180, Arc2D.PIE));
        }
    }

    /** Un avión visto desde arriba, hacia la derecha y arriba. */
    static void avion(Graphics2D g2) {
        AffineTransform antes = g2.getTransform();
        g2.rotate(Math.PI / 4, 12, 12);
        Path2D p = new Path2D.Double();
        p.moveTo(12, 0.5);
        p.curveTo(14, 2, 14, 5, 14, 8.5);
        p.lineTo(23, 14);
        p.lineTo(23, 16.5);
        p.lineTo(14, 14);
        p.lineTo(13.6, 19);
        p.lineTo(16.5, 21.5);
        p.lineTo(16.5, 23.2);
        p.lineTo(12, 22);
        p.lineTo(7.5, 23.2);
        p.lineTo(7.5, 21.5);
        p.lineTo(10.4, 19);
        p.lineTo(10, 14);
        p.lineTo(1, 16.5);
        p.lineTo(1, 14);
        p.lineTo(10, 8.5);
        p.curveTo(10, 5, 10, 2, 12, 0.5);
        p.closePath();
        g2.fill(p);
        g2.setTransform(antes);
    }

    private static void candado(Graphics2D g2) {
        g2.draw(new Arc2D.Double(7.5, 3, 9, 12, 0, 180, Arc2D.OPEN));
        g2.fill(new RoundRectangle2D.Double(5, 10, 14, 11, 3, 3));
    }

    private static void linea(Graphics2D g2, double... xy) {
        if (xy.length == 4) {
            g2.draw(new Line2D.Double(xy[0], xy[1], xy[2], xy[3]));
            return;
        }
        Path2D p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i + 1 < xy.length; i += 2) {
            p.lineTo(xy[i], xy[i + 1]);
        }
        g2.draw(p);
    }

    private static void punto(Graphics2D g2, double x, double y, double r) {
        g2.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
    }
}
