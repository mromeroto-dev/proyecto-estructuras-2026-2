package estructuras.gui.paneles;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * La portada de Asientos mientras no se ha elegido un modelo: un avión en
 * pixel art que vuela sobre un mar de nubes.
 *
 * Todo se dibuja en una imagen pequeña que después se agranda sin suavizar,
 * así que cada píxel de la escena es un cuadro de varios píxeles de pantalla,
 * el mismo para el avión, las nubes y el cielo. La escena depende solo del
 * tiempo: el avión sube y baja despacio, sus luces parpadean y deja una estela
 * que sigue el camino que hizo; las nubes pasan a varias velocidades (las
 * lejanas, más despacio) y el mar de nubes de abajo se corre.
 *
 * Con pixel art propio (ver recursos/LEEME.md): asientos/portada_avion y
 * asientos/portada_avion_luces (el mismo con las luces encendidas, que se
 * alterna con él), asientos/portada_nubes (el mar de nubes, que se repite a lo
 * ancho), vuelo/cielo y vuelo/nube. Lo que falte se dibuja como aquí.
 */
final class PortadaAsientos {

    /**
     * El avión de perfil, mirando a la derecha. Cada letra es un color (ver
     * colorDe) y el punto es transparente. R es la baliza roja de arriba, S el
     * estrobo blanco de la cola y r la luz roja de la punta del ala.
     */
    private static final String[] AVION = {
        "...kkkkkk...................................................",
        "..kdbaabbkk.................................................",
        "..kdbbbaabbk................................................",
        "...kdbbbaabbkk..............................................",
        "...kdbbbbbaabbk.............................................",
        "...kdbbbbbbaabbkk...........................................",
        "....kdbbbbbbbaabbk..........................................",
        "....kkkkkkkkkkkkkkkkkkkkkkkkkkkkRkkkkkkkkkkkkkkkkkkkk.......",
        "....Swwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwkk.....",
        "...kkwwwwwwwlwwwvwvwvwvwvwvwvwvwvwvwvwvwvwvwvwvwlwwchcwkk...",
        ".kkwwkwwwwwwlwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwwlwwwwwwwwk..",
        "klllllkkbbbblbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbblbbbbbbbbbk.",
        ".kkkkkkkkkklllllllllllllllllllllllllllllllllllllllllllllllk.",
        "...........kkksssssssssssssssssssssssssssssssssssssssssssk..",
        "..............kkkkkkkkkkkkkkslllllllllwkkkkkkkkkkkkkkkkkk...",
        "........................kksllllllllkkkkkkkkk................",
        "......................kkslllllllkkkwwwwwwwwwk...............",
        "....................kksllllllllkxkllllllllllwk..............",
        "..................kksllllllllwkkxksssssssssswk..............",
        ".................krllllllwkkkk..kkkmmmmmmmmmk...............",
        "..................kkkkkkkk.........kkkkkkkkk................",
    };
    /** Dónde sale la estela: la tobera del motor, en la cuadrícula del avión. */
    private static final int TOBERA_X = 32;
    private static final int TOBERA_Y = 17;

    /** Más o menos cuántos píxeles de escena caben a lo ancho y a lo alto (de ahí sale el tamaño del píxel). */
    private static final double ANCHO_ESCENA = 175;
    private static final double ALTO_ESCENA = 112;

    // Velocidades, en píxeles de escena por segundo (todo va hacia la izquierda: el avión vuela a la derecha)
    private static final double V_LEJANAS = 4;
    private static final double V_MAR_ATRAS = 9;
    private static final double V_AIRE = 24;     // las nubes de la altura del avión, y su estela
    private static final double V_MAR_FRENTE = 32;
    private static final double V_MAR_CERCA = 55;
    private static final double V_CERCANA = 70;  // la nube que pasa por delante
    private static final double V_RAYAS = 110;

    private static final Color BLANCO = Color.WHITE;
    private static final Color CONTORNO = Tema.MENU_FONDO;

    private static final BufferedImage AVION_DIBUJADO = dibujarAvion();

    private BufferedImage escena; // la imagen pequeña; se reusa mientras no cambie el tamaño

    /** Dibuja la escena en el tiempo t (en segundos), cubriendo el área. */
    void dibujar(Graphics2D g2, Rectangle area, double t) {
        int px = tamPixel(area.width, area.height);
        int w = (area.width + px - 1) / px;
        int h = (area.height + px - 1) / px;
        if (escena == null || escena.getWidth() != w || escena.getHeight() != h) {
            escena = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        }
        Graphics2D g = escena.createGraphics();
        try {
            pintar(g, w, h, t);
        } finally {
            g.dispose();
        }
        Object antes = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2.drawImage(escena, area.x, area.y, w * px, h * px, null);
        if (antes != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, antes);
        }
    }

    /** Cuántos píxeles de pantalla mide cada píxel de la escena. */
    static int tamPixel(int ancho, int alto) {
        return Math.max(2, (int) Math.round(Math.min(ancho / ANCHO_ESCENA, alto / ALTO_ESCENA)));
    }

    // --- La escena, de atrás para adelante ---

    private void pintar(Graphics2D g, int w, int h, double t) {
        int horizonte = h * 3 / 4; // donde empieza el mar de nubes
        cielo(g, w, h, horizonte);
        nubesLejanas(g, w, horizonte, t);
        mar(g, w, h, horizonte - 6, t * V_MAR_ATRAS, 4, 1.7,
                mezcla(BLANCO, Tema.CIELO_BAJO, 0.45), mezcla(Tema.CIELO_BAJO, Tema.CIELO_ALTO, 0.18), 0.65);
        nubesDelAire(g, w, horizonte, t);

        BufferedImage avion = Sprites.de("asientos/portada_avion");
        boolean propio = avion != null;
        if (!propio) {
            avion = AVION_DIBUJADO;
        }
        int xAvion = (int) Math.round(xAvion(w, avion.getWidth(), t));
        int yAvion = (int) Math.round(yAvion(h, avion.getHeight(), t));
        rayas(g, w, h, t);
        estela(g, w, h, horizonte, avion, propio, t);
        boolean baliza = (t % 1.1) < 0.12;
        double fase = t % 1.5;
        boolean estrobo = fase < 0.06 || (fase > 0.16 && fase < 0.22);
        if (propio) {
            BufferedImage luces = Sprites.de("asientos/portada_avion_luces");
            g.drawImage(baliza && luces != null ? luces : avion, xAvion, yAvion, null);
        } else {
            g.drawImage(avion, xAvion, yAvion, null);
            luces(g, xAvion, yAvion, baliza, estrobo);
        }

        mar(g, w, h, horizonte + 5, t * V_MAR_FRENTE, 6, 0.4,
                BLANCO, mezcla(BLANCO, Tema.CIELO_BAJO, 0.55), 1);
        mar(g, w, h, horizonte + 19, t * V_MAR_CERCA, 8, 2.9,
                BLANCO, mezcla(BLANCO, Tema.CIELO_BAJO, 0.75), 1);
        nubeCercana(g, w, h, t);
    }

    /** El avión se adelanta y se atrasa un poco (muy despacio). */
    private static double xAvion(int w, int ancho, double t) {
        return w * 0.5 - ancho / 2.0 + 5 * Math.sin(t * 2 * Math.PI / 11);
    }

    /** Y sube y baja un poco más rápido. */
    private static double yAvion(int h, int alto, double t) {
        return h * 0.40 - alto / 2.0 + 2.4 * Math.sin(t * 2 * Math.PI / 3.4);
    }

    /** El cielo en franjas, del CIELO_ALTO al CIELO_BAJO, con un renglón tramado entre una y otra; y el sol. */
    private static void cielo(Graphics2D g, int w, int h, int horizonte) {
        if (Sprites.imagen(g, "vuelo/cielo", 0, 0, w, h)) {
            return;
        }
        for (int y = 0; y < h; y++) {
            int franja = franja(y, horizonte);
            int siguiente = franja(y + 1, horizonte);
            g.setColor(colorFranja(franja));
            g.fillRect(0, y, w, 1);
            if (siguiente != franja) {
                g.setColor(colorFranja(siguiente));
                for (int x = y % 2; x < w; x += 2) {
                    g.fillRect(x, y, 1, 1);
                }
            }
        }
        // El sol, arriba a la derecha, con dos anillos de luz
        int cx = (int) (w * 0.83);
        int cy = (int) (h * 0.17);
        int r = 6;
        g.setColor(mezcla(colorFranja(franja(cy, horizonte)), BLANCO, 0.22));
        g.fillOval(cx - r - 5, cy - r - 5, 2 * (r + 5) + 1, 2 * (r + 5) + 1);
        g.setColor(mezcla(colorFranja(franja(cy, horizonte)), BLANCO, 0.5));
        g.fillOval(cx - r - 2, cy - r - 2, 2 * (r + 2) + 1, 2 * (r + 2) + 1);
        g.setColor(mezcla(BLANCO, Tema.ACENTO, 0.12));
        g.fillOval(cx - r, cy - r, 2 * r + 1, 2 * r + 1);
    }

    private static final int FRANJAS = 7;

    private static int franja(int y, int horizonte) {
        return Math.min(FRANJAS, (int) (FRANJAS * y / (double) horizonte));
    }

    private static Color colorFranja(int franja) {
        return mezcla(Tema.CIELO_ALTO, Tema.CIELO_BAJO, franja / (double) FRANJAS);
    }

    /** Del color del cielo a la altura y (para que lo lejano se funda con él). */
    private static Color cieloEn(int y, int horizonte) {
        return colorFranja(franja(y, horizonte));
    }

    /** Nubes chicas y pálidas, arriba, que casi no se mueven. */
    private static void nubesLejanas(Graphics2D g, int w, int horizonte, double t) {
        for (int i = 0; i < 5; i++) {
            int ancho = 16 + (i * 7) % 12;
            double x = pasar(w, ancho, i * 0.41 + 0.1, t * V_LEJANAS * (1 + 0.15 * (i % 3)));
            int y = (int) (horizonte * (0.08 + 0.13 * ((i * 3) % 5)));
            Color fondo = cieloEn(y, horizonte);
            if (!nubeConSprite(g, (int) x, y, 0.55)) {
                nube(g, (int) x, y, ancho, mezcla(fondo, BLANCO, 0.55), mezcla(fondo, BLANCO, 0.3));
            }
        }
    }

    /** Nubes medianas a la altura del avión, detrás de él. */
    private static void nubesDelAire(Graphics2D g, int w, int horizonte, double t) {
        for (int i = 0; i < 3; i++) {
            int ancho = 30 + (i * 11) % 18;
            double x = pasar(w, ancho, i * 0.37 + 0.55, t * V_AIRE * (0.9 + 0.1 * i));
            int y = (int) (horizonte * (0.18 + 0.24 * i));
            if (!nubeConSprite(g, (int) x, y, 0.9)) {
                nube(g, (int) x, y, ancho, BLANCO, mezcla(BLANCO, Tema.CIELO_BAJO, 0.6));
            }
        }
    }

    /** Una nube grande que de vez en cuando pasa rápido por delante de todo, abajo. */
    private static void nubeCercana(Graphics2D g, int w, int h, double t) {
        int ancho = 64;
        double recorrido = w + ancho + 4 * w; // pasa una vez y tarda en volver
        double x = w - ((t * V_CERCANA + w * 0.8) % recorrido);
        if (x < -ancho || x > w) {
            return;
        }
        int y = h - 18;
        if (!nubeConSprite(g, (int) x, y, 1)) {
            nube(g, (int) x, y, ancho, BLANCO, mezcla(BLANCO, Tema.CIELO_BAJO, 0.5));
        }
    }

    /** x de algo que entra por la derecha y sale por la izquierda, una y otra vez. */
    private static double pasar(int w, int ancho, double desfase, double corrido) {
        double recorrido = w + ancho;
        double x = (desfase * recorrido - corrido) % recorrido;
        if (x < 0) {
            x += recorrido;
        }
        return x - ancho;
    }

    /** Una nube de pixel art: una base plana en sombra y tres bultos claros encima. */
    private static void nube(Graphics2D g, int x, int y, int ancho, Color claro, Color sombra) {
        int alto = Math.max(5, ancho / 3);
        g.setColor(sombra);
        g.fillRoundRect(x, y + alto / 3, ancho, alto - alto / 3, alto / 2, alto / 2);
        g.setColor(claro);
        g.fillOval(x + ancho / 10, y + alto / 4, ancho * 2 / 5, alto * 2 / 3);
        g.fillOval(x + ancho * 3 / 10, y, ancho * 2 / 5, alto * 3 / 4);
        g.fillOval(x + ancho * 11 / 20, y + alto / 5, ancho * 2 / 5, alto * 2 / 3);
        g.fillRect(x + alto / 4, y + alto / 2, ancho - alto / 2, Math.max(1, alto / 4));
    }

    /** La nube de vuelo/nube, si hay, a su tamaño (con algo de transparencia si es lejana). */
    private static boolean nubeConSprite(Graphics2D g, int x, int y, double opacidad) {
        BufferedImage nube = Sprites.de("vuelo/nube");
        if (nube == null) {
            return false;
        }
        Composite antes = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) opacidad));
        g.drawImage(nube, x, y, null);
        g.setComposite(antes);
        return true;
    }

    /**
     * El mar de nubes: un borde de bultos (la suma de dos ondas) que se corre a
     * la izquierda; arriba más claro y abajo en sombra.
     */
    private static void mar(Graphics2D g, int w, int h, int base, double corrido, int altura, double fase,
            Color claro, Color sombra, double opacidad) {
        BufferedImage propio = Sprites.de("asientos/portada_nubes");
        Composite antes = g.getComposite();
        if (opacidad < 1) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) opacidad));
        }
        if (propio != null) {
            int ancho = propio.getWidth();
            int desde = -(int) Math.floor(corrido % ancho) - ancho;
            int y = Math.min(base - altura, h - propio.getHeight());
            for (int x = desde; x < w; x += ancho) {
                g.drawImage(propio, x, y, null);
            }
            if (y + propio.getHeight() < h) {
                g.setColor(sombra);
                g.fillRect(0, y + propio.getHeight(), w, h - y - propio.getHeight());
            }
        } else {
            Color medio = mezcla(claro, sombra, 0.45);
            for (int x = 0; x < w; x++) {
                double u = x + Math.floor(corrido);
                double bulto = 0.6 * Math.abs(Math.sin(u / 7.0 + fase)) + 0.4 * Math.abs(Math.sin(u / 17.0 + 2 * fase));
                int arriba = base - (int) Math.round(altura * bulto);
                g.setColor(claro);
                g.fillRect(x, arriba, 1, 3);
                g.setColor(medio);
                g.fillRect(x, arriba + 3, 1, 3);
                g.setColor(sombra);
                g.fillRect(x, arriba + 6, 1, h - arriba - 6);
            }
        }
        g.setComposite(antes);
    }

    /** Rayitas que pasan rápido cerca del avión: se nota la velocidad. */
    private static void rayas(Graphics2D g, int w, int h, double t) {
        for (int i = 0; i < 4; i++) {
            int largo = 5 + (i * 3) % 6;
            double x = pasar(w, largo, i * 0.29 + 0.13, t * V_RAYAS * (1 + 0.2 * i));
            int y = (int) (h * (0.22 + 0.11 * i));
            g.setColor(mezcla(cieloEn(y, h * 3 / 4), BLANCO, 0.45));
            g.fillRect((int) x, y, largo, 1);
        }
    }

    /**
     * La estela: cada punto salió de la tobera hace un rato y desde entonces
     * se corrió con el aire, así que dibuja el camino que hizo el avión. Se
     * va ensanchando y apagando con la distancia (tramada al final).
     */
    private static void estela(Graphics2D g, int w, int h, int horizonte, BufferedImage avion, boolean propio, double t) {
        int toberaX = propio ? avion.getWidth() / 2 : TOBERA_X;
        int toberaY = propio ? avion.getHeight() * 3 / 4 : TOBERA_Y;
        double largo = w * 0.55;
        double paso = 1 / V_AIRE;
        for (int k = 0; ; k++) {
            double antes = t - k * paso;
            double x = xAvion(w, avion.getWidth(), antes) + toberaX - V_AIRE * (t - antes);
            double d = (xAvion(w, avion.getWidth(), t) + toberaX) - x; // qué tan lejos de la tobera
            if (x < -2 || d > largo) {
                break;
            }
            int y = (int) Math.round(yAvion(h, avion.getHeight(), antes)) + toberaY;
            double f = d / largo; // 0 en la tobera, 1 donde se acaba
            int xi = (int) Math.round(x);
            if (f > 0.6 && (xi + y) % 2 == 0 || f > 0.85 && (xi + y) % 3 != 0) {
                continue; // al final se va deshaciendo
            }
            g.setColor(mezcla(BLANCO, cieloEn(y, horizonte), 0.15 + 0.55 * f));
            g.fillRect(xi, y, 1, d < 14 ? 1 : 2);
        }
    }

    /** Las luces del avión dibujado: la baliza, el estrobo de la cola y la punta del ala (con un brillo alrededor). */
    private static void luces(Graphics2D g, int x, int y, boolean baliza, boolean estrobo) {
        for (int fila = 0; fila < AVION.length; fila++) {
            for (int col = 0; col < AVION[fila].length(); col++) {
                char c = AVION[fila].charAt(col);
                if (c == 'R' && baliza) {
                    brillo(g, x + col, y + fila, Tema.PELIGRO);
                } else if ((c == 'S' || c == 'r') && estrobo) {
                    brillo(g, x + col, y + fila, BLANCO);
                }
            }
        }
    }

    private static void brillo(Graphics2D g, int x, int y, Color color) {
        Composite antes = g.getComposite();
        g.setColor(color);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.25f));
        g.fillRect(x - 1, y - 1, 3, 3);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f));
        g.fillRect(x - 1, y, 3, 1);
        g.fillRect(x, y - 1, 1, 3);
        g.setComposite(antes);
        g.fillRect(x, y, 1, 1);
    }

    // --- El avión ---

    /** Pasa la cuadrícula a una imagen (con las luces apagadas). */
    private static BufferedImage dibujarAvion() {
        BufferedImage img = new BufferedImage(AVION[0].length(), AVION.length, BufferedImage.TYPE_INT_ARGB);
        for (int fila = 0; fila < AVION.length; fila++) {
            for (int col = 0; col < AVION[fila].length(); col++) {
                Color c = colorDe(AVION[fila].charAt(col));
                if (c != null) {
                    img.setRGB(col, fila, c.getRGB());
                }
            }
        }
        return img;
    }

    /** El color de cada letra de la cuadrícula (null: transparente). El blanco es blanco con cualquier tema. */
    private static Color colorDe(char letra) {
        return switch (letra) {
            case 'k' -> CONTORNO;
            case 'w' -> BLANCO;
            case 'l' -> mezcla(BLANCO, CONTORNO, 0.14);
            case 's' -> mezcla(BLANCO, CONTORNO, 0.33);
            case 'm' -> mezcla(BLANCO, CONTORNO, 0.55);
            case 'x' -> mezcla(BLANCO, CONTORNO, 0.85);
            case 'v' -> mezcla(Tema.CIELO_ALTO, CONTORNO, 0.7);
            case 'c' -> Tema.CIELO_ALTO;
            case 'h' -> Tema.CIELO_BAJO;
            case 'b' -> Tema.PRIMARIO;
            case 'd' -> mezcla(Tema.PRIMARIO, CONTORNO, 0.35);
            case 'a' -> Tema.ACENTO;
            case 'r' -> Tema.PELIGRO;
            case 'R' -> mezcla(Tema.PELIGRO, CONTORNO, 0.45); // la baliza apagada
            case 'S' -> mezcla(BLANCO, CONTORNO, 0.14);       // el estrobo apagado
            default -> null;
        };
    }

    /** De a (f = 0) a b (f = 1). */
    private static Color mezcla(Color a, Color b, double f) {
        double g = Math.max(0, Math.min(1, f));
        return new Color(
                (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * g),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * g),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * g));
    }
}
