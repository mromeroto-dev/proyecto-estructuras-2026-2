package estructuras.gui.juego;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * Los personajes de la historia. Cada uno tiene sus sprites en personajes/
 * («millonario_normal», «millonario_contento»...); si falta el del gesto se
 * usa el normal, y si no hay ninguno se dibuja uno de cuerpo entero. El
 * jugador no se ve: la escena es lo que él ve (ver seVe).
 *
 * Un sprite puede ser de cuerpo entero o de busto (de la cintura para arriba,
 * como los de los copilotos: casi tan ancho como alto, ver esBusto). Los de
 * busto se ven como en las novelas visuales: grandes, con la cintura detrás
 * del cuadro de diálogo. Los de cuerpo entero se apoyan en el piso. Ninguno
 * se deforma: se agranda lo mismo a lo ancho que a lo alto hasta llenar el
 * alto que se le da, y los de una misma escena se agrandan igual, así que uno
 * que se dibujó más alto se ve más alto que los demás.
 */
final class Personajes {

    /** Si al agrandar todos igual alguno queda más bajo que esta parte del alto, se agranda por su cuenta. */
    private static final double MINIMO = 0.4;
    /** El alto (parte del alto disponible) de uno que se agranda por su cuenta. */
    private static final double SOLO = 0.72;

    private Personajes() {
    }

    /** El dibujo del jugador, que no se ve. */
    static final String JUGADOR = "jugador";

    /**
     * Indica si un personaje se ve en escena. El jugador no: la escena es lo
     * que él ve, y lo que dice sale solo en el cuadro de diálogo.
     *
     * @param dibujo quién es («» si es el narrador)
     * @return true si hay que dibujarlo
     */
    static boolean seVe(String dibujo) {
        return !dibujo.isEmpty() && !dibujo.equals(JUGADOR);
    }

    /** El sprite de un personaje con un gesto, a su tamaño real, o null si no hay. */
    static BufferedImage sprite(String dibujo, String gesto) {
        if (dibujo.isEmpty()) {
            return null;
        }
        BufferedImage img = gesto.isEmpty() ? null : Sprites.real("personajes/" + dibujo + "_" + gesto);
        return img != null ? img : Sprites.real("personajes/" + dibujo + "_normal");
    }

    /**
     * Indica si el sprite de un personaje es de busto (de la cintura para
     * arriba): si no es más de una vez y media tan alto como ancho. Los de
     * cuerpo entero son mucho más altos que anchos.
     *
     * @param dibujo quién es
     * @return true si tiene sprite y es de busto
     */
    static boolean esBusto(String dibujo) {
        BufferedImage img = sprite(dibujo, "");
        return img != null && img.getHeight() <= img.getWidth() * 1.5;
    }

    /**
     * Cuánto se agrandan los sprites de una escena: lo que necesita el más
     * alto para llenar el alto. Si da, es un número entero (los píxeles
     * quedan parejos).
     *
     * @param dibujos los personajes de la escena
     * @param alto    el alto disponible, en píxeles
     * @return el factor, o 0 si ninguno tiene sprite
     */
    static double escala(String[] dibujos, int alto) {
        int masAlto = 0;
        for (String d : dibujos) {
            BufferedImage img = sprite(d, "");
            masAlto = Math.max(masAlto, img == null ? 0 : img.getHeight());
        }
        return masAlto == 0 ? 0 : redondear(alto / (double) masAlto);
    }

    /** El mayor entero que cabe, si no se pierde mucho; si no (o si hay que achicar), justo. */
    private static double redondear(double f) {
        double entero = Math.floor(f);
        return entero >= 1 && entero / f >= 0.75 ? entero : f;
    }

    /** El alto, en píxeles, con el que se ve un personaje. */
    static int alto(String dibujo, String gesto, double escala, int altoDisponible) {
        BufferedImage img = sprite(dibujo, gesto);
        if (img == null) {
            return (int) Math.round(altoDisponible * altura(dibujo));
        }
        double f = escala > 0 ? escala : redondear(altoDisponible / (double) img.getHeight());
        if (img.getHeight() * f < altoDisponible * MINIMO) {
            f = redondear(altoDisponible * SOLO / img.getHeight());
        }
        return (int) Math.round(Math.min(img.getHeight() * f, altoDisponible));
    }

    /** El ancho, en píxeles, con el que se ve un personaje de ese alto. */
    static int ancho(String dibujo, String gesto, int alto) {
        BufferedImage img = sprite(dibujo, gesto);
        return img == null ? (int) Math.round(alto * grosor(dibujo)) : (int) Math.round(alto * img.getWidth() / (double) img.getHeight());
    }

    /**
     * Dibuja un personaje de pie.
     *
     * @param g2     el lápiz
     * @param dibujo quién es («millonario», «tecnico», «profesor», «dian» o «presentadora»; otro, sin sprite, se
     *               dibuja como un estudiante cualquiera)
     * @param gesto  el gesto («» = normal)
     * @param cx     x del centro
     * @param piso   y de los pies
     * @param alto   el alto con que se ve (ver alto)
     * @param habla  true si está hablando (mueve la boca)
     * @param t      el tiempo, para lo que se mueve
     */
    static void dibujar(Graphics2D g2, String dibujo, String gesto, double cx, double piso, int alto, boolean habla, double t) {
        dibujar(g2, dibujo, gesto, cx, piso, alto, habla, t, 0);
    }

    /** Como el otro dibujar, pero apagado: {@code sombra} va de 0 (normal) a 1 (negro). */
    static void dibujar(Graphics2D g2, String dibujo, String gesto, double cx, double piso, int alto, boolean habla, double t,
            double sombra) {
        if (sombra > 0) {
            // Se dibuja aparte y se oscurece solo lo dibujado: así no se transparenta el fondo
            int w = ancho(dibujo, gesto, alto) + alto / 4;
            BufferedImage aparte = new BufferedImage(Math.max(1, w), Math.max(1, alto), BufferedImage.TYPE_INT_ARGB);
            Graphics2D a = aparte.createGraphics();
            Tema.configurar(a);
            dibujar(a, dibujo, gesto, w / 2.0, alto, alto, habla, t);
            a.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_ATOP, (float) sombra));
            a.setColor(Tema.JUEGO_BORDE);
            a.fillRect(0, 0, w, alto);
            a.dispose();
            g2.drawImage(aparte, (int) Math.round(cx - w / 2.0), (int) Math.round(piso - alto), null);
            return;
        }
        BufferedImage img = sprite(dibujo, gesto);
        int ancho = ancho(dibujo, gesto, alto);
        if (img != null) {
            Object antes = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, alto < img.getHeight()
                    ? RenderingHints.VALUE_INTERPOLATION_BILINEAR : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2.drawImage(img, (int) Math.round(cx - ancho / 2.0), (int) Math.round(piso - alto), ancho, alto, null);
            if (antes != null) {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, antes);
            }
            return;
        }
        AffineTransform antes = g2.getTransform();
        Stroke trazo = g2.getStroke();
        g2.translate(cx, piso);
        g2.scale(alto / 100.0, alto / 100.0); // se dibuja en una figura de 100 de alto, con los pies en (0, 0)
        figura(g2, dibujo, gesto, habla, t);
        g2.setStroke(trazo);
        g2.setTransform(antes);
    }

    /**
     * Dibuja solo la cara de un personaje, en un círculo (para los globos del
     * tutorial y del balance): la parte de arriba de su sprite.
     */
    static void cara(Graphics2D g2, String dibujo, String gesto, double cx, double cy, double diametro, boolean habla, double t) {
        Shape recorte = g2.getClip();
        Ellipse2D circulo = new Ellipse2D.Double(cx - diametro / 2, cy - diametro / 2, diametro, diametro);
        g2.setColor(Tema.JUEGO_BORDE);
        g2.fill(new Ellipse2D.Double(cx - diametro / 2 - 3, cy - diametro / 2 - 3, diametro + 6, diametro + 6));
        g2.setColor(Tema.CIELO_BAJO);
        g2.fill(circulo);
        g2.clip(circulo);
        BufferedImage img = sprite(dibujo, gesto);
        if (img != null) {
            // De cuerpo entero, el cuadrado de arriba; de busto, la cara (más o menos la mitad de arriba, al centro)
            boolean busto = img.getHeight() <= img.getWidth() * 1.5;
            int lado = busto ? (int) (Math.min(img.getWidth(), img.getHeight()) * 0.55) : Math.min(img.getWidth(), img.getHeight());
            int arriba = busto ? (int) (img.getHeight() * 0.06) : 0;
            Object antes = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, diametro < lado
                    ? RenderingHints.VALUE_INTERPOLATION_BILINEAR : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2.drawImage(img, (int) (cx - diametro / 2), (int) (cy - diametro / 2), (int) (cx + diametro / 2),
                    (int) (cy + diametro / 2), (img.getWidth() - lado) / 2, arriba, (img.getWidth() + lado) / 2, arriba + lado, null);
            if (antes != null) {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, antes);
            }
        } else {
            double alto = diametro / 0.32; // la cabeza y los hombros son más o menos el tercio de arriba
            dibujar(g2, dibujo, gesto, cx, cy - diametro / 2 + alto * 1.02, (int) alto, habla, t);
        }
        g2.setClip(recorte);
    }

    /** Qué parte del alto disponible ocupa cada personaje dibujado. */
    private static double altura(String dibujo) {
        return switch (dibujo) {
            case "millonario" -> 1.0;
            case "profesor" -> 0.78;
            case "tecnico" -> 0.75;
            case "dian", "presentadora" -> 0.76;
            default -> 0.72;
        };
    }

    /** El ancho de cada personaje dibujado, comparado con su alto. */
    private static double grosor(String dibujo) {
        return dibujo.equals("millonario") ? 0.3 : 0.42;
    }

    // --- Los que se dibujan mientras no hay sprite (100 de alto, los pies en (0, 0)) ---

    private static void figura(Graphics2D g2, String dibujo, String gesto, boolean habla, double t) {
        boolean boca = habla && Math.sin(t * 16) > 0;
        switch (dibujo) {
            case "millonario" -> millonario(g2, gesto, boca);
            case "profesor" -> profesor(g2, boca);
            case "tecnico" -> tecnico(g2, gesto, boca);
            case "dian" -> dian(g2, boca);
            case "presentadora" -> presentadora(g2, gesto, boca);
            default -> estudiante(g2, boca);
        }
    }

    /** Atigrardo: muy alto y flaco, de traje y sombrero de copa. */
    private static void millonario(Graphics2D g2, String gesto, boolean boca) {
        Color traje = Tema.PERSONAJE_TRAJE;
        rect(g2, Tema.JUEGO_BORDE, -6.6, -3, 6.4, 3, 1);
        rect(g2, Tema.JUEGO_BORDE, 0.4, -3, 6.4, 3, 1);
        rect(g2, Lapiz.oscurecer(traje, 0.25), -5.6, -42, 5, 40, 1);
        rect(g2, Lapiz.oscurecer(traje, 0.25), 0.6, -42, 5, 40, 1);
        rect(g2, traje, -8, -72, 16, 36, 5);
        // La camisa y el corbatín
        poligono(g2, Color.WHITE, -2.6, -72, 2.6, -72, 0, -56);
        poligono(g2, Tema.PELIGRO, -2.8, -71.6, 0, -70, -2.8, -68.4);
        poligono(g2, Tema.PELIGRO, 2.8, -71.6, 0, -70, 2.8, -68.4);
        rect(g2, Tema.JUEGO_ORO, -0.7, -55, 1.4, 1.4, 1);
        rect(g2, Tema.JUEGO_ORO, -0.7, -50, 1.4, 1.4, 1);
        boolean telefono = gesto.equals("telefono");
        // Los brazos
        rect(g2, Lapiz.aclarar(traje, 0.08), -11, -71, 4, 30, 2);
        circulo(g2, Tema.PERSONAJE_PIEL, -9, -40, 2.1);
        if (telefono) {
            poligono(g2, Lapiz.aclarar(traje, 0.08), 7, -71, 11, -69, 13.5, -62, 9, -60);
            poligono(g2, Lapiz.aclarar(traje, 0.08), 9.4, -60, 13.6, -62, 9, -79, 5.8, -78);
            rect(g2, Tema.JUEGO_BORDE, 4.4, -84, 2.4, 7, 1);
            circulo(g2, Tema.PERSONAJE_PIEL, 6.8, -79, 1.9);
        } else {
            rect(g2, Lapiz.aclarar(traje, 0.08), 7, -71, 4, 30, 2);
            circulo(g2, Tema.PERSONAJE_PIEL, 9, -40, 2.1);
        }
        // La cabeza, larga, con bigote
        rect(g2, Tema.PERSONAJE_PIEL, -1.6, -75, 3.2, 4, 1);
        g2.setColor(Tema.PERSONAJE_PIEL);
        g2.fill(new RoundRectangle2D.Double(-4.6, -88, 9.2, 14, 8, 9));
        ojos(g2, 0, -82.4, 1.9, 0.75);
        g2.setColor(Tema.PERSONAJE_PELO);
        g2.setStroke(new BasicStroke(0.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (gesto.equals("enojado")) {
            linea(g2, -3.2, -85, -1, -84);
            linea(g2, 3.2, -85, 1, -84);
        } else {
            linea(g2, -3, -84.6, -1.2, -84.8);
            linea(g2, 3, -84.6, 1.2, -84.8);
        }
        g2.fill(new Arc2D.Double(-3.6, -80.4, 3.6, 2.6, 0, 180, Arc2D.CHORD));
        g2.fill(new Arc2D.Double(0, -80.4, 3.6, 2.6, 0, 180, Arc2D.CHORD));
        g2.setColor(Lapiz.oscurecer(Tema.PELIGRO, 0.4));
        if (boca) {
            g2.fill(new Ellipse2D.Double(-1.1, -78.4, 2.2, 1.8));
        } else if (gesto.equals("contento")) {
            g2.fill(new Arc2D.Double(-2, -79.6, 4, 3, 180, 180, Arc2D.CHORD));
        } else if (gesto.equals("enojado")) {
            g2.draw(new Arc2D.Double(-1.6, -78, 3.2, 2, 0, 180, Arc2D.OPEN));
        } else {
            linea(g2, -1.2, -77.8, 1.2, -77.8);
        }
        // El sombrero de copa
        rect(g2, Tema.JUEGO_BORDE, -7, -89, 14, 2, 1);
        rect(g2, Tema.JUEGO_BORDE, -4.4, -100, 8.8, 12, 1);
        rect(g2, Tema.PELIGRO, -4.4, -91, 8.8, 2, 0);
    }

    /** El profesor: gafas, saco y una tiza. */
    private static void profesor(Graphics2D g2, boolean boca) {
        Color saco = Tema.MESA_BORDE;
        rect(g2, Tema.JUEGO_BORDE, -8.6, -3.4, 8, 3.4, 2);
        rect(g2, Tema.JUEGO_BORDE, 0.6, -3.4, 8, 3.4, 2);
        rect(g2, Lapiz.oscurecer(Tema.PERSONAJE_ROPA, 0.5), -7.6, -40, 7, 38, 2);
        rect(g2, Lapiz.oscurecer(Tema.PERSONAJE_ROPA, 0.5), 0.6, -40, 7, 38, 2);
        rect(g2, saco, -12, -72, 24, 38, 8);
        poligono(g2, Color.WHITE, -4, -72, 4, -72, 0, -58);
        rect(g2, Lapiz.oscurecer(saco, 0.12), -16, -71, 6, 28, 4);
        circulo(g2, Tema.PERSONAJE_PIEL, -13, -42, 3);
        // El otro brazo señala, con la tiza
        poligono(g2, Lapiz.oscurecer(saco, 0.12), 9, -71, 14, -70, 22, -56, 17.5, -53);
        circulo(g2, Tema.PERSONAJE_PIEL, 20.4, -54, 3);
        rect(g2, Color.WHITE, 22, -58.5, 1.6, 5, 1);
        rect(g2, Tema.PERSONAJE_PIEL, -2.6, -76, 5.2, 6, 2);
        g2.setColor(Tema.PERSONAJE_PIEL);
        g2.fill(new Ellipse2D.Double(-9, -96, 18, 22));
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.fill(new Arc2D.Double(-9.6, -98, 19.2, 18, 0, 180, Arc2D.CHORD));
        ojos(g2, 0, -85, 3.6, 1.2);
        g2.setColor(Tema.JUEGO_BORDE);
        g2.setStroke(new BasicStroke(0.8f));
        g2.draw(new Ellipse2D.Double(-7, -88.4, 6.4, 6.4));
        g2.draw(new Ellipse2D.Double(0.6, -88.4, 6.4, 6.4));
        linea(g2, -0.6, -85.4, 0.6, -85.4);
        g2.setColor(Lapiz.oscurecer(Tema.PELIGRO, 0.4));
        if (boca) {
            g2.fill(new Ellipse2D.Double(-2, -80, 4, 3));
        } else {
            linea(g2, -2, -78.6, 2, -78.6);
        }
    }

    /** El técnico: overol, gorra y una llave inglesa. */
    private static void tecnico(Graphics2D g2, String gesto, boolean boca) {
        Color overol = Tema.PERSONAJE_OVEROL;
        Color camisa = Lapiz.mezclar(Tema.PERSONAJE_ROPA, Tema.JUEGO_BORDE, 0.35);
        rect(g2, Tema.JUEGO_BORDE, -9, -4, 8.6, 4, 2);
        rect(g2, Tema.JUEGO_BORDE, 0.6, -4, 8.6, 4, 2);
        rect(g2, Lapiz.oscurecer(overol, 0.12), -8, -40, 7.4, 38, 2);
        rect(g2, Lapiz.oscurecer(overol, 0.12), 0.8, -40, 7.4, 38, 2);
        rect(g2, camisa, -12, -71, 24, 34, 8);
        // La pechera del overol, con sus tirantas y su bolsillo
        rect(g2, overol, -9, -60, 18, 26, 4);
        rect(g2, overol, -9, -71, 4, 14, 1);
        rect(g2, overol, 5, -71, 4, 14, 1);
        rect(g2, Lapiz.oscurecer(overol, 0.2), -4, -55, 8, 6, 2);
        rect(g2, Tema.JUEGO_ORO, -8, -60, 2.2, 2.2, 2);
        rect(g2, Tema.JUEGO_ORO, 5.8, -60, 2.2, 2.2, 2);
        // El cinturón de herramientas
        rect(g2, Tema.MALETA, -12, -40, 24, 4, 1);
        rect(g2, Lapiz.oscurecer(Tema.MALETA, 0.3), 6, -40, 5, 9, 2);
        // Los brazos: uno levanta la llave
        rect(g2, camisa, -16, -70, 6, 27, 4);
        circulo(g2, Tema.PERSONAJE_PIEL, -13, -42, 3);
        poligono(g2, camisa, 9, -70, 14.5, -69, 21, -60, 16, -56.5);
        poligono(g2, camisa, 16, -56.5, 21, -60, 22.5, -73, 18, -73.5);
        circulo(g2, Tema.PERSONAJE_PIEL, 20.2, -75, 3);
        rect(g2, Tema.BORDE, 19.1, -92, 2.4, 18, 1);
        g2.setColor(Tema.BORDE);
        g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.draw(new Arc2D.Double(16.7, -99, 7.2, 7.2, 130, 280, Arc2D.OPEN));
        // La cabeza, con gorra y barba de tres días
        rect(g2, Tema.PERSONAJE_PIEL, -2.6, -75, 5.2, 6, 2);
        g2.setColor(Tema.PERSONAJE_PIEL);
        g2.fill(new Ellipse2D.Double(-9.5, -95, 19, 22));
        Lapiz.conAlfa(g2, 0.25, () -> {
            g2.setColor(Tema.PERSONAJE_PELO);
            g2.fill(new Arc2D.Double(-9.5, -95, 19, 22, 195, 150, Arc2D.CHORD));
        });
        g2.setColor(overol);
        g2.fill(new Arc2D.Double(-10.4, -99, 20.8, 20, 0, 180, Arc2D.CHORD));
        rect(g2, Lapiz.oscurecer(overol, 0.25), -13.5, -90.4, 20, 3, 3);
        circulo(g2, Tema.JUEGO_TEXTO, 0, -94.6, 2.2);
        ojos(g2, 0, -84.4, 3.6, 1.2);
        g2.setColor(Lapiz.oscurecer(Tema.PELIGRO, 0.4));
        g2.setStroke(new BasicStroke(0.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (boca) {
            g2.fill(new Ellipse2D.Double(-1.8, -79.6, 3.6, 2.8));
        } else if (gesto.equals("contento")) {
            g2.fill(new Arc2D.Double(-3, -81.6, 6, 5, 180, 180, Arc2D.CHORD));
        } else {
            g2.draw(new Arc2D.Double(-2.4, -80.6, 4.8, 2.6, 200, 140, Arc2D.OPEN));
        }
    }

    /** La inspectora de la DIAN: chaleco, moño, gafas, el carné y una carpeta gorda. */
    private static void dian(Graphics2D g2, boolean boca) {
        Color chaleco = Tema.ESPECIAL_DIAN;
        rect(g2, Tema.JUEGO_BORDE, -8.6, -3.4, 8, 3.4, 2);
        rect(g2, Tema.JUEGO_BORDE, 0.6, -3.4, 8, 3.4, 2);
        rect(g2, Lapiz.oscurecer(chaleco, 0.45), -8, -42, 16, 40, 3);
        rect(g2, Color.WHITE, -12, -71, 24, 34, 8);
        rect(g2, chaleco, -12, -70, 9, 32, 4);
        rect(g2, chaleco, 3, -70, 9, 32, 4);
        g2.setColor(Tema.JUEGO_ORO);
        g2.setFont(Tema.DIMINUTA.deriveFont(2.9f));
        g2.drawString("DIAN", -11.2f, -58);
        // El carné
        g2.setStroke(new BasicStroke(0.8f));
        g2.setColor(Tema.PELIGRO);
        linea(g2, -3, -70, 0, -57);
        linea(g2, 3, -70, 0, -57);
        rect(g2, Tema.PANEL, -2.6, -57, 5.2, 6.4, 1);
        rect(g2, chaleco, -1.4, -55.4, 2.8, 2.4, 1);
        rect(g2, Color.WHITE, -16, -70, 6, 27, 4);
        circulo(g2, Tema.PERSONAJE_PIEL, -13, -42, 3);
        // El otro brazo, con la carpeta
        poligono(g2, Color.WHITE, 9, -70, 14.5, -69, 17, -50, 11.5, -49);
        rect(g2, Tema.ADVERTENCIA, 4, -56, 17, 13, 1);
        rect(g2, Color.WHITE, 5.4, -57.6, 14, 3, 0);
        rect(g2, Lapiz.oscurecer(Tema.ADVERTENCIA, 0.15), 4, -54, 17, 11, 1);
        circulo(g2, Tema.PERSONAJE_PIEL, 13, -44, 2.8);
        // La cabeza, con el moño
        rect(g2, Tema.PERSONAJE_PIEL, -2.6, -75, 5.2, 6, 2);
        circulo(g2, Tema.PERSONAJE_PELO, 0, -97, 5);
        g2.setColor(Tema.PERSONAJE_PELO);
        g2.fill(new Ellipse2D.Double(-10.4, -97, 20.8, 22));
        g2.setColor(Tema.PERSONAJE_PIEL);
        g2.fill(new Ellipse2D.Double(-9, -93, 18, 20));
        g2.setColor(Tema.PERSONAJE_PELO);
        g2.fill(new Arc2D.Double(-9.6, -96, 19.2, 14, 0, 180, Arc2D.CHORD));
        ojos(g2, 0, -84, 3.6, 1.1);
        g2.setColor(Tema.JUEGO_BORDE);
        g2.setStroke(new BasicStroke(0.9f));
        g2.draw(new RoundRectangle2D.Double(-7.2, -87, 6.2, 5, 2, 2));
        g2.draw(new RoundRectangle2D.Double(1, -87, 6.2, 5, 2, 2));
        linea(g2, -1, -85, 1, -85);
        linea(g2, -6.4, -89, -2, -88);
        linea(g2, 6.4, -89, 2, -88);
        g2.setColor(Lapiz.oscurecer(Tema.PELIGRO, 0.3));
        if (boca) {
            g2.fill(new Ellipse2D.Double(-1.8, -79.6, 3.6, 2.8));
        } else {
            linea(g2, -2, -78, 2, -78.4);
        }
    }

    /** La presentadora del noticiero: blazer rojo, pelo largo, el micrófono de solapa y las hojas. */
    private static void presentadora(Graphics2D g2, String gesto, boolean boca) {
        Color blazer = Tema.PELIGRO;
        Color sombra = Lapiz.oscurecer(blazer, 0.15);
        rect(g2, Tema.JUEGO_BORDE, -8.6, -3.4, 8, 3.4, 2);
        rect(g2, Tema.JUEGO_BORDE, 0.6, -3.4, 8, 3.4, 2);
        rect(g2, Tema.PERSONAJE_TRAJE, -8, -42, 16, 40, 3);
        // El pelo, por detrás de los hombros
        g2.setColor(Tema.PERSONAJE_PELO);
        g2.fill(new RoundRectangle2D.Double(-11.6, -97, 23.2, 34, 18, 18));
        rect(g2, blazer, -12, -71, 24, 36, 8);
        poligono(g2, Color.WHITE, -4, -71, 4, -71, 0, -56);
        poligono(g2, sombra, -4.4, -71, -1, -55, -6.6, -62);
        poligono(g2, sombra, 4.4, -71, 1, -55, 6.6, -62);
        circulo(g2, Tema.JUEGO_BORDE, -5, -59, 1.1);   // el micrófono
        circulo(g2, Tema.JUEGO_ORO, 0, -50, 0.9);
        circulo(g2, Tema.JUEGO_ORO, 0, -45, 0.9);
        // Los brazos, doblados hacia las hojas
        poligono(g2, sombra, -12, -70, -16, -66, -14, -47, -8.6, -49);
        poligono(g2, sombra, 12, -70, 16, -66, 14, -47, 8.6, -49);
        poligono(g2, sombra, -14.4, -50, -13, -45, -3, -47, -4, -51);
        poligono(g2, sombra, 14.4, -50, 13, -45, 3, -47, 4, -51);
        rect(g2, Color.WHITE, -5, -55, 10, 9, 0.6);
        g2.setColor(Tema.BORDE);
        g2.setStroke(new BasicStroke(0.6f));
        for (int k = 0; k < 3; k++) {
            linea(g2, -3.6, -52.8 + 2 * k, 3.6, -52.8 + 2 * k);
        }
        circulo(g2, Tema.PERSONAJE_PIEL, -4.6, -48, 2.4);
        circulo(g2, Tema.PERSONAJE_PIEL, 4.6, -48, 2.4);
        // La cabeza
        rect(g2, Tema.PERSONAJE_PIEL, -2.6, -75, 5.2, 6, 2);
        g2.setColor(Tema.PERSONAJE_PIEL);
        g2.fill(new Ellipse2D.Double(-9, -94, 18, 21));
        g2.setColor(Tema.PERSONAJE_PELO);
        g2.fill(new Arc2D.Double(-10.4, -98, 20.8, 19, 0, 180, Arc2D.CHORD));
        poligono(g2, Tema.PERSONAJE_PELO, -10.2, -89, 3, -89, -9.6, -81);
        poligono(g2, Tema.PERSONAJE_PELO, 10.2, -89, 5, -89, 9.6, -82);
        ojos(g2, 0, -83.6, 3.6, 1.2);
        g2.setColor(Tema.JUEGO_ORO);
        g2.fill(new Ellipse2D.Double(-9.6, -80.4, 1.8, 1.8));
        g2.fill(new Ellipse2D.Double(7.8, -80.4, 1.8, 1.8));
        g2.setColor(Lapiz.oscurecer(Tema.PELIGRO, 0.2));
        g2.setStroke(new BasicStroke(0.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (boca) {
            g2.fill(new Ellipse2D.Double(-2, -80, 4, 3));
        } else if (gesto.equals("contento")) {
            g2.fill(new Arc2D.Double(-3, -81.4, 6, 5, 180, 180, Arc2D.CHORD));
        } else {
            g2.draw(new Arc2D.Double(-2.2, -80.4, 4.4, 2.4, 200, 140, Arc2D.OPEN));
        }
    }

    /** Alguien sin dibujo propio: un estudiante de saco con capucha y morral. */
    private static void estudiante(Graphics2D g2, boolean boca) {
        rect(g2, Color.WHITE, -8.6, -3.4, 8, 3.4, 2);
        rect(g2, Color.WHITE, 0.6, -3.4, 8, 3.4, 2);
        rect(g2, Tema.PERSONAJE_TRAJE, -7.6, -38, 7, 36, 2);
        rect(g2, Tema.PERSONAJE_TRAJE, 0.6, -38, 7, 36, 2);
        rect(g2, Lapiz.oscurecer(Tema.PERSONAJE_ROPA, 0.35), -14, -70, 8, 26, 5);   // el morral
        rect(g2, Tema.PERSONAJE_ROPA, -11.5, -71, 23, 38, 9);
        rect(g2, Lapiz.oscurecer(Tema.PERSONAJE_ROPA, 0.15), -15, -70, 6, 27, 5);
        rect(g2, Lapiz.oscurecer(Tema.PERSONAJE_ROPA, 0.15), 9, -70, 6, 27, 5);
        circulo(g2, Tema.PERSONAJE_PIEL, -12, -42, 3);
        circulo(g2, Tema.PERSONAJE_PIEL, 12, -42, 3);
        rect(g2, Tema.PERSONAJE_PIEL, -2.6, -75, 5.2, 6, 2);
        g2.setColor(Tema.PERSONAJE_PIEL);
        g2.fill(new Ellipse2D.Double(-9.5, -95, 19, 22));
        g2.setColor(Tema.PERSONAJE_PELO);
        g2.fill(new Arc2D.Double(-10.5, -99, 21, 22, 0, 180, Arc2D.CHORD));
        poligono(g2, Tema.PERSONAJE_PELO, -10.4, -88.4, -3, -88.4, -8, -83);
        poligono(g2, Tema.PERSONAJE_PELO, 0, -88.6, 8, -88.6, 4, -85);
        ojos(g2, 0, -83.6, 3.6, 1.3);
        g2.setColor(Lapiz.oscurecer(Tema.PELIGRO, 0.4));
        if (boca) {
            g2.fill(new Ellipse2D.Double(-1.6, -79.4, 3.2, 2.6));
        } else {
            g2.setStroke(new BasicStroke(0.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Arc2D.Double(-2, -80, 4, 2.4, 180, 180, Arc2D.OPEN));
        }
    }

    private static void ojos(Graphics2D g2, double cx, double cy, double separacion, double radio) {
        g2.setColor(Tema.JUEGO_BORDE);
        g2.fill(new Ellipse2D.Double(cx - separacion - radio, cy - radio, 2 * radio, 2 * radio));
        g2.fill(new Ellipse2D.Double(cx + separacion - radio, cy - radio, 2 * radio, 2 * radio));
    }

    private static void rect(Graphics2D g2, Color c, double x, double y, double w, double h, double arco) {
        g2.setColor(c);
        g2.fill(new RoundRectangle2D.Double(x, y, w, h, arco, arco));
    }

    private static void circulo(Graphics2D g2, Color c, double x, double y, double r) {
        g2.setColor(c);
        g2.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
    }

    private static void poligono(Graphics2D g2, Color c, double... xy) {
        Path2D p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i + 1 < xy.length; i += 2) {
            p.lineTo(xy[i], xy[i + 1]);
        }
        p.closePath();
        g2.setColor(c);
        g2.fill(p);
    }

    private static void linea(Graphics2D g2, double x1, double y1, double x2, double y2) {
        g2.draw(new java.awt.geom.Line2D.Double(x1, y1, x2, y2));
    }
}
