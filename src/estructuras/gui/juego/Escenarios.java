package estructuras.gui.juego;

import estructuras.gui.Aviones;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.Noticiero;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Los fondos del juego: el cielo del menú y los escenarios de la historia. Si
 * existe el sprite (escenas/ y su nombre) se usa ese, que llena la pantalla
 * sea del tamaño que sea; si no, se dibuja uno.
 *
 * Lo que va delante de los personajes (la mesa del noticiero) se dibuja aparte,
 * después de ellos (ver delante): con sprite, escenas/ y su nombre con _frente.
 */
final class Escenarios {

    /** Los letreros de la pantalla del noticiero: el nombre, el lema y el «en vivo» (ver Noticiero.pantalla). */
    private static String[] letreros;

    /** Los que se dibujan; otro nombre se ve negro (o con su sprite, si existe). */
    static final String[] NOMBRES = {"menu", "salon", "pasillo", "oficina", "aeropuerto", "noticiero"};

    private Escenarios() {
    }

    /**
     * Toma los letreros de la pantalla del noticiero de su archivo (la sección
     * [pantalla] de noticiero.txt). Si nunca se llama, se leen la primera vez
     * que se dibuja el noticiero.
     *
     * @param noticiero de dónde salen
     */
    static void letrerosDel(Noticiero noticiero) {
        letreros = new String[] {noticiero.pantalla("titulo"), noticiero.pantalla("lema"), noticiero.pantalla("vivo")};
    }

    /**
     * Dibuja lo que va delante de los personajes en un fondo: en el noticiero,
     * la mesa de la presentadora. Si existe el sprite (escenas/ y su nombre con
     * _frente, transparente y del mismo tamaño que el fondo) se usa ese; si el
     * fondo tiene sprite y este no, no se dibuja nada (lo de adelante ya viene
     * en el fondo).
     *
     * @param g2     el lápiz
     * @param nombre cuál fondo (ver NOMBRES)
     * @param w      el ancho
     * @param h      el alto
     */
    static void delante(Graphics2D g2, String nombre, int w, int h) {
        if (Sprites.fondo(g2, "escenas/" + nombre + "_frente", 0, 0, w, h) || Sprites.hay("escenas/" + nombre)) {
            return;
        }
        if (nombre.equals("noticiero")) {
            g2.setColor(Tema.JUEGO_BARRA);
            g2.fill(new RoundRectangle2D.Double(w * 0.52, h * 0.62, w * 0.4, h * 0.3, 40, 40));
            g2.setColor(Tema.PUESTO_VUELO);
            g2.fill(new RoundRectangle2D.Double(w * 0.515, h * 0.612, w * 0.41, 10, 10, 10));
        }
    }

    /**
     * Dibuja un fondo que llena la pantalla.
     *
     * @param g2     el lápiz
     * @param nombre cuál (ver NOMBRES)
     * @param w      el ancho
     * @param h      el alto
     * @param t      el tiempo, para lo que se mueve
     */
    static void dibujar(Graphics2D g2, String nombre, int w, int h, double t) {
        if (Sprites.fondo(g2, "escenas/" + nombre, 0, 0, w, h)) {
            return;
        }
        switch (nombre) {
            case "menu" -> cielo(g2, w, h, t);
            case "salon" -> salon(g2, w, h, t);
            case "pasillo" -> pasillo(g2, w, h, t);
            case "oficina" -> oficina(g2, w, h, t);
            case "aeropuerto" -> aeropuerto(g2, w, h, t);
            case "noticiero" -> noticiero(g2, w, h, t);
            default -> {
                g2.setColor(Tema.JUEGO_BORDE);
                g2.fillRect(0, 0, w, h);
            }
        }
    }

    /** Un cielo con nubes que pasan y un avión que lo cruza. */
    private static void cielo(Graphics2D g2, int w, int h, double t) {
        g2.setPaint(new GradientPaint(0, 0, Tema.CIELO_ALTO, 0, h, Tema.CIELO_BAJO));
        g2.fillRect(0, 0, w, h);
        for (int i = 0; i < 9; i++) {
            double tam = 70 + (i * 53) % 110;
            double x = ((i * 0.271 + t * 0.008 * (1 + i % 3)) % 1.3 - 0.15) * w;
            double y = h * (0.08 + (i * 0.37) % 0.86);
            nube(g2, x, y, tam, 0.5 + 0.1 * (i % 4));
        }
        double u = (t / 16) % 1.25 - 0.12;
        double x = u * w;
        double y = h * (0.62 - 0.34 * u) + 6 * Math.sin(t * 1.4);
        // La estela, que se va borrando
        for (int k = 1; k < 22; k++) {
            double cx = x - k * 13;
            double cy = y + k * 13 * 0.34 * h / w;
            Lapiz.conAlfa(g2, 0.55 * (1 - k / 22.0), () -> {
                g2.setColor(Color.WHITE);
                g2.fill(new Ellipse2D.Double(cx - 4, cy - 2, 12, 5));
            });
        }
        AffineTransform antes = g2.getTransform();
        g2.translate(x, y);
        g2.rotate(-0.28);
        avionDeLejos(g2, 2.2);
        g2.setTransform(antes);
    }

    /** El avión que pasa, centrado en (0, 0): el que se desbloqueó, el de siempre si tiene sprite o, si no, una silueta. */
    private static void avionDeLejos(Graphics2D g2, double escala) {
        if (Aviones.getInsignia() != null || Aviones.haySprite(null)) {
            Aviones.dibujar(g2, Aviones.getInsignia(), 0, 0, 2 * Aviones.ANCHO * escala / 2.2);
            return;
        }
        g2.scale(escala, escala);
        g2.translate(-12, -12);
        g2.rotate(Math.PI / 4, 12, 12);
        g2.setColor(Color.WHITE);
        Iconos.avion(g2);
    }

    private static void nube(Graphics2D g2, double x, double y, double tam, double alfa) {
        if (Sprites.imagen(g2, "vuelo/nube", (int) x, (int) y, (int) tam, (int) (tam / 3))) {
            return;
        }
        Lapiz.conAlfa(g2, alfa, () -> {
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Double(x, y, tam, tam * 0.26, tam * 0.26, tam * 0.26));
            g2.fill(new Ellipse2D.Double(x + tam * 0.16, y - tam * 0.16, tam * 0.34, tam * 0.34));
            g2.fill(new Ellipse2D.Double(x + tam * 0.4, y - tam * 0.24, tam * 0.42, tam * 0.42));
        });
    }

    /** El salón: el tablero con un árbol, el reloj y los pupitres. */
    private static void salon(Graphics2D g2, int w, int h, double t) {
        int piso = (int) (h * 0.66);
        pared(g2, w, piso, Tema.ESCENA_PARED);
        // El tablero
        double bx = w * 0.2;
        double by = h * 0.08;
        double bw = w * 0.6;
        double bh = h * 0.42;
        g2.setColor(Tema.MESA_BORDE);
        g2.fill(new RoundRectangle2D.Double(bx - 10, by - 10, bw + 20, bh + 20, 10, 10));
        g2.setColor(Tema.ESCENA_TABLERO);
        g2.fill(new RoundRectangle2D.Double(bx, by, bw, bh, 4, 4));
        g2.setColor(Color.WHITE);
        g2.setFont(Tema.JUEGO_SUBTITULO);
        Lapiz.conAlfa(g2, 0.85, () -> g2.drawString("AVL: h < 1,44 log₂ n", (float) (bx + 22), (float) (by + 42)));
        // Un árbol que se rota cada tanto
        double giro = Lapiz.suave((t % 6) / 1.2) - Lapiz.suave((t % 6 - 3) / 1.2);
        double cx = bx + bw * 0.7;
        double cy = by + bh * 0.34;
        double d = Math.min(bw, bh) * 0.2;
        double[][] lista = {{-d * 1.4, -d * 0.9}, {0, 0.2 * d}, {d * 1.4, d * 1.3}};
        double[][] arbol = {{-d * 1.3, d * 0.9}, {0, -d * 0.3}, {d * 1.3, d * 0.9}};
        double[][] p = new double[3][2];
        for (int k = 0; k < 3; k++) {
            p[k][0] = cx + lista[k][0] + (arbol[k][0] - lista[k][0]) * giro;
            p[k][1] = cy + lista[k][1] + (arbol[k][1] - lista[k][1]) * giro;
        }
        Stroke antes = g2.getStroke();
        g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Lapiz.conAlfa(g2, 0.9, () -> {
            g2.setColor(Color.WHITE);
            g2.draw(new java.awt.geom.Line2D.Double(p[0][0], p[0][1], p[1][0], p[1][1]));
            g2.draw(new java.awt.geom.Line2D.Double(p[1][0], p[1][1], p[2][0], p[2][1]));
            for (int k = 0; k < 3; k++) {
                g2.setColor(Tema.ESCENA_TABLERO);
                g2.fill(new Ellipse2D.Double(p[k][0] - 15, p[k][1] - 15, 30, 30));
                g2.setColor(Color.WHITE);
                g2.draw(new Ellipse2D.Double(p[k][0] - 15, p[k][1] - 15, 30, 30));
                g2.setFont(Tema.NEGRITA);
                Lapiz.centrado(g2, String.valueOf((char) ('A' + k)), p[k][0], p[k][1]);
            }
        });
        // El reloj, al que se le va la aguja más lento de lo normal
        double rx = w * 0.9;
        double ry = h * 0.14;
        g2.setColor(Tema.JUEGO_BORDE);
        g2.fill(new Ellipse2D.Double(rx - 34, ry - 34, 68, 68));
        g2.setColor(Color.WHITE);
        g2.fill(new Ellipse2D.Double(rx - 29, ry - 29, 58, 58));
        g2.setColor(Tema.JUEGO_BORDE);
        g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double a = t * 0.25 - Math.PI / 2;
        g2.draw(new java.awt.geom.Line2D.Double(rx, ry, rx + 21 * Math.cos(a), ry + 21 * Math.sin(a)));
        g2.draw(new java.awt.geom.Line2D.Double(rx, ry, rx - 10, ry + 9));
        g2.setStroke(antes);
        pisoDeMadera(g2, w, h, piso);
        for (int k = 0; k < 5; k++) {
            double x = w * (0.02 + k * 0.205);
            mesa(g2, x, h * 0.74, w * 0.15, h * 0.2);
        }
    }

    /** El pasillo de la universidad: ventanas y casilleros. */
    private static void pasillo(Graphics2D g2, int w, int h, double t) {
        int piso = (int) (h * 0.72);
        pared(g2, w, piso, Lapiz.mezclar(Tema.ESCENA_PARED, Tema.CIELO_BAJO, 0.35));
        for (int k = 0; k < 3; k++) {
            double x = w * (0.06 + 0.32 * k);
            ventana(g2, x, h * 0.1, w * 0.22, h * 0.34, t + 3 * k);
        }
        int n = 14;
        for (int k = 0; k < n; k++) {
            double x = w * k / (double) n;
            g2.setColor(k % 2 == 0 ? Lapiz.oscurecer(Tema.PERSONAJE_ROPA, 0.15) : Lapiz.oscurecer(Tema.PERSONAJE_ROPA, 0.22));
            g2.fill(new RoundRectangle2D.Double(x + 2, piso - h * 0.2, w / (double) n - 4, h * 0.2, 5, 5));
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new Ellipse2D.Double(x + w / (double) n - 16, piso - h * 0.1, 6, 6));
        }
        pisoDeMadera(g2, w, h, piso);
    }

    /** La oficina de la aerolínea: ventanal a la pista y un escritorio. */
    private static void oficina(Graphics2D g2, int w, int h, double t) {
        int piso = (int) (h * 0.72);
        pared(g2, w, piso, Lapiz.mezclar(Tema.ESCENA_PARED, Tema.PERSONAJE_TRAJE, 0.25));
        ventana(g2, w * 0.08, h * 0.08, w * 0.84, h * 0.5, t);
        double u = (t / 9) % 1.3 - 0.15;
        Shape recorte = g2.getClip();
        g2.clip(new RoundRectangle2D.Double(w * 0.08, h * 0.08, w * 0.84, h * 0.5, 4, 4));
        AffineTransform antes = g2.getTransform();
        g2.translate(w * u, h * (0.5 - 0.3 * u));
        g2.rotate(-0.2);
        avionDeLejos(g2, 2.6);
        g2.setTransform(antes);
        g2.setClip(recorte);
        pisoDeMadera(g2, w, h, piso);
        mesa(g2, w * 0.32, h * 0.7, w * 0.36, h * 0.28);
    }

    /** El aeropuerto: el ventanal, el tablero de salidas y las sillas. */
    private static void aeropuerto(Graphics2D g2, int w, int h, double t) {
        int piso = (int) (h * 0.74);
        pared(g2, w, piso, Lapiz.mezclar(Tema.ESCENA_PARED, Color.WHITE, 0.4));
        ventana(g2, w * 0.04, h * 0.22, w * 0.92, h * 0.46, t);
        double tx = w * 0.3;
        double ty = h * 0.04;
        double tw = w * 0.4;
        double th = h * 0.2;
        g2.setColor(Tema.JUEGO_BORDE);
        g2.fill(new RoundRectangle2D.Double(tx, ty, tw, th, 8, 8));
        g2.setFont(Tema.NEGRITA);
        String[] ciudades = {"MADRID", "MIAMI", "LIMA", "CARTAGENA", "PARÍS"};
        for (int k = 0; k < 4; k++) {
            int cual = (int) (k + t / 4) % ciudades.length;
            g2.setColor(Tema.JUEGO_ORO);
            g2.drawString(ciudades[cual], (float) (tx + 18), (float) (ty + 26 + k * (th - 20) / 4));
            g2.setColor(k == 0 ? Tema.PUESTO_HECHO : Tema.JUEGO_TEXTO_SUAVE);
            String estado = k == 0 ? "ABORDANDO" : "A TIEMPO";
            g2.drawString(estado, (float) (tx + tw - 18 - g2.getFontMetrics().stringWidth(estado)), (float) (ty + 26 + k * (th - 20) / 4));
        }
        g2.setPaint(new GradientPaint(0, piso, Lapiz.mezclar(Tema.PERSONAJE_ROPA, Color.WHITE, 0.55), 0, h,
                Lapiz.mezclar(Tema.PERSONAJE_ROPA, Color.WHITE, 0.25)));
        g2.fillRect(0, piso, w, h - piso);
    }

    /** El estudio del noticiero: la pantalla con el globo que gira, las luces y el «en vivo». */
    private static void noticiero(Graphics2D g2, int w, int h, double t) {
        int piso = (int) (h * 0.7);
        g2.setPaint(new GradientPaint(0, 0, Tema.JUEGO_BORDE, 0, piso, Tema.ESPECIAL_DIAN));
        g2.fillRect(0, 0, w, piso);
        // Las franjas de luz de la pared, que van pasando
        for (int k = 0; k < 7; k++) {
            double u = (k / 7.0 + t * 0.015) % 1;
            Path2D franja = new Path2D.Double();
            franja.moveTo(w * (u * 1.3 - 0.2), 0);
            franja.lineTo(w * (u * 1.3 - 0.12), 0);
            franja.lineTo(w * (u * 1.3 - 0.28), piso);
            franja.lineTo(w * (u * 1.3 - 0.36), piso);
            franja.closePath();
            Lapiz.conAlfa(g2, 0.08 + 0.05 * (k % 2), () -> {
                g2.setColor(Tema.CIELO_BAJO);
                g2.fill(franja);
            });
        }
        // La pantalla
        double px = w * 0.07;
        double py = h * 0.09;
        double pw = w * 0.5;
        double ph = h * 0.44;
        g2.setColor(Tema.JUEGO_BORDE);
        g2.fill(new RoundRectangle2D.Double(px - 10, py - 10, pw + 20, ph + 20, 18, 18));
        RoundRectangle2D pantalla = new RoundRectangle2D.Double(px, py, pw, ph, 10, 10);
        g2.setPaint(new GradientPaint((float) px, (float) py, Tema.PRIMARIO_PRESIONADO, (float) (px + pw), (float) (py + ph),
                Tema.JUEGO_FONDO));
        g2.fill(pantalla);
        Shape recorte = g2.getClip();
        g2.clip(pantalla);
        // El globo: los meridianos pasan de un lado al otro
        double r = ph * 0.36;
        double gx = px + pw * 0.28;
        double gy = py + ph * 0.5;
        Stroke antes = g2.getStroke();
        g2.setPaint(new GradientPaint((float) (gx - r), (float) (gy - r), Tema.CIELO_ALTO, (float) (gx + r), (float) (gy + r),
                Tema.PRIMARIO_PRESIONADO));
        g2.fill(new Ellipse2D.Double(gx - r, gy - r, 2 * r, 2 * r));
        g2.setColor(Tema.CIELO_BAJO);
        g2.setStroke(new BasicStroke(2f));
        for (int k = 0; k < 6; k++) {
            double ancho = r * Math.cos((k / 6.0 + t * 0.06) % 1 * Math.PI);
            g2.draw(new Ellipse2D.Double(gx - Math.abs(ancho), gy - r, 2 * Math.abs(ancho), 2 * r));
        }
        for (int k = -2; k <= 2; k++) {
            double y = k * r / 3;
            double medio = Math.sqrt(r * r - y * y);
            g2.draw(new java.awt.geom.Line2D.Double(gx - medio, gy + y, gx + medio, gy + y));
        }
        g2.draw(new Ellipse2D.Double(gx - r, gy - r, 2 * r, 2 * r));
        // Un avión le da la vuelta
        double a = t * 0.5;
        AffineTransform giro = g2.getTransform();
        g2.translate(gx + r * 1.22 * Math.cos(a), gy + r * 0.5 * Math.sin(a));
        g2.scale(Math.sin(a) > 0 ? -1 : 1, 1);
        avionDeLejos(g2, 0.9);
        g2.setTransform(giro);
        if (letreros == null) {
            letrerosDel(new Noticiero());
        }
        // El nombre y el lema, que se encogen si no caben a la derecha del globo
        double cabe = pw * 0.52;
        g2.setFont(Tema.JUEGO_TITULO.deriveFont((float) (ph * 0.17)));
        encoger(g2, letreros[0], cabe);
        Lapiz.conBordeCentrado(g2, letreros[0], px + pw * 0.71, py + ph * 0.42, Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 3);
        g2.setFont(Tema.JUEGO_SUBTITULO.deriveFont((float) (ph * 0.062)));
        encoger(g2, letreros[1], cabe);
        g2.setColor(Tema.JUEGO_ORO);
        Lapiz.centrado(g2, letreros[1], px + pw * 0.71, py + ph * 0.58);
        g2.setClip(recorte);
        // En vivo (si su letrero no se dejó vacío)
        if (!letreros[2].isEmpty()) {
            g2.setFont(Tema.PEQUENA_NEGRITA);
            double an = g2.getFontMetrics().stringWidth(letreros[2]) + 38;
            double ex = px + pw - 14 - an;
            double ey = py + 14;
            g2.setColor(Tema.PELIGRO);
            g2.fill(new RoundRectangle2D.Double(ex, ey, an, 26, 8, 8));
            g2.setColor(Tema.TEXTO_SOBRE_COLOR);
            if (t % 1.2 < 0.7) {
                g2.fill(new Ellipse2D.Double(ex + 10, ey + 9, 8, 8));
            }
            Lapiz.centrado(g2, letreros[2], ex + 24 + (an - 24) / 2, ey + 13);
        }
        g2.setStroke(antes);
        // El piso, que brilla (la mesa va delante de la presentadora: ver delante)
        g2.setPaint(new GradientPaint(0, piso, Tema.MENU_SELECCION, 0, h, Tema.JUEGO_BORDE));
        g2.fillRect(0, piso, w, h - piso);
        g2.setColor(Tema.PUESTO_VUELO);
        g2.fillRect(0, piso, w, 4);
    }

    /** Si el texto no cabe en ese ancho con la letra que tiene el lápiz, la achica hasta que quepa. */
    private static void encoger(Graphics2D g2, String texto, double ancho) {
        int mide = g2.getFontMetrics().stringWidth(texto);
        if (mide > ancho && mide > 0) {
            g2.setFont(g2.getFont().deriveFont((float) (g2.getFont().getSize2D() * ancho / mide)));
        }
    }

    private static void pared(Graphics2D g2, int w, int piso, Color c) {
        g2.setPaint(new GradientPaint(0, 0, Lapiz.aclarar(c, 0.15), 0, piso, Lapiz.oscurecer(c, 0.06)));
        g2.fillRect(0, 0, w, piso);
    }

    private static void pisoDeMadera(Graphics2D g2, int w, int h, int piso) {
        g2.setPaint(new GradientPaint(0, piso, Tema.ESCENA_PISO, 0, h, Lapiz.oscurecer(Tema.ESCENA_PISO, 0.25)));
        g2.fillRect(0, piso, w, h - piso);
        g2.setColor(Lapiz.oscurecer(Tema.ESCENA_PISO, 0.35));
        g2.fillRect(0, piso, w, 5);
    }

    private static void ventana(Graphics2D g2, double x, double y, double w, double h, double t) {
        g2.setColor(Tema.JUEGO_BORDE);
        g2.fill(new RoundRectangle2D.Double(x - 8, y - 8, w + 16, h + 16, 8, 8));
        Shape recorte = g2.getClip();
        g2.clip(new RoundRectangle2D.Double(x, y, w, h, 4, 4));
        g2.setPaint(new GradientPaint(0, (float) y, Tema.CIELO_ALTO, 0, (float) (y + h), Tema.CIELO_BAJO));
        g2.fill(new RoundRectangle2D.Double(x, y, w, h, 4, 4));
        for (int i = 0; i < 3; i++) {
            nube(g2, x + ((i * 0.4 + t * 0.012) % 1.3 - 0.2) * w, y + h * (0.2 + 0.25 * i), w * 0.22, 0.7);
        }
        g2.setClip(recorte);
    }

    private static void mesa(Graphics2D g2, double x, double y, double w, double h) {
        g2.setColor(Tema.MESA_BORDE);
        g2.fill(new RoundRectangle2D.Double(x + w * 0.06, y + 8, w * 0.07, h, 4, 4));
        g2.fill(new RoundRectangle2D.Double(x + w * 0.87, y + 8, w * 0.07, h, 4, 4));
        g2.fill(new RoundRectangle2D.Double(x, y, w, 20, 8, 8));
        g2.setColor(Tema.MESA);
        g2.fill(new RoundRectangle2D.Double(x, y, w, 14, 8, 8));
    }
}
