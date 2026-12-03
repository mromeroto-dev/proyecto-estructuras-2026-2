package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.datos.Cola;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.Logro;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * El letrero que baja cuando se consigue un logro, encima de cualquier
 * pantalla. Si se consiguen varios, hacen cola. No estorba: los clics pasan.
 */
final class AvisoLogro extends Animada {

    private static final double DURACION = 4.6;
    private static final int ANCHO = 470;
    private static final int ALTO = 92;

    private final Cola<Logro> porMostrar = new Cola<>();
    private Logro actual;
    private boolean detenido;

    AvisoLogro() {
        setOpaque(false);
        setVisible(false);
    }

    /** Pone un logro en la cola de los que se van a mostrar. */
    void agregar(Logro l) {
        porMostrar.encolar(l);
        if (actual == null) {
            siguiente();
        }
    }

    /** Los detiene (por ejemplo, para que no tapen el avión que se desbloquea) o los deja seguir. */
    void setDetenido(boolean detenido) {
        this.detenido = detenido;
        if (detenido) {
            setVisible(false);
            actual = null;
        } else if (actual == null) {
            siguiente();
        }
    }

    private void siguiente() {
        actual = detenido || porMostrar.esVacia() ? null : porMostrar.desencolar();
        reiniciarTiempo();
        setVisible(actual != null);
    }

    @Override
    void avanzar() {
        if (segundos() > DURACION) {
            siguiente();
        }
    }

    @Override
    public boolean contains(int x, int y) {
        return false;
    }

    /**
     * Dibuja la medalla de un logro: su sprite (logros/ y su nombre) o, si no
     * tiene, una medalla con una estrella. Si no se ha conseguido, una gris.
     */
    static void medalla(Graphics2D g2, Logro l, double cx, double cy, double lado, boolean conseguido) {
        if (conseguido && Sprites.centrado(g2, "logros/" + l.name().toLowerCase(), cx, cy, lado, lado)) {
            return;
        }
        double r = lado / 2;
        Color color = conseguido ? Tema.JUEGO_ORO : Tema.PUESTO_BLOQUEADO;
        // Las cintas
        g2.setColor(conseguido ? Tema.PELIGRO : Lapiz.oscurecer(color, 0.2));
        Path2D cinta = new Path2D.Double();
        cinta.moveTo(cx - r * 0.55, cy);
        cinta.lineTo(cx - r * 0.75, cy + r);
        cinta.lineTo(cx - r * 0.35, cy + r * 0.82);
        cinta.lineTo(cx, cy + r * 0.4);
        cinta.lineTo(cx + r * 0.35, cy + r * 0.82);
        cinta.lineTo(cx + r * 0.75, cy + r);
        cinta.lineTo(cx + r * 0.55, cy);
        cinta.closePath();
        g2.fill(cinta);
        double m = r * 0.78;
        double yc = cy - r * 0.16;
        g2.setColor(Lapiz.oscurecer(color, 0.4));
        g2.fill(new Ellipse2D.Double(cx - m, yc - m, 2 * m, 2 * m));
        g2.setColor(color);
        g2.fill(new Ellipse2D.Double(cx - m * 0.86, yc - m * 0.86, 1.72 * m, 1.72 * m));
        if (!conseguido) {
            g2.setFont(Tema.JUEGO_BOTON.deriveFont((float) (m * 1.1)));
            g2.setColor(Tema.JUEGO_TEXTO);
            Lapiz.centrado(g2, "?", cx, yc);
            return;
        }
        Path2D estrella = new Path2D.Double();
        for (int k = 0; k < 10; k++) {
            double a = -Math.PI / 2 + k * Math.PI / 5;
            double d = m * (k % 2 == 0 ? 0.62 : 0.27);
            if (k == 0) {
                estrella.moveTo(cx + d * Math.cos(a), yc + d * Math.sin(a));
            } else {
                estrella.lineTo(cx + d * Math.cos(a), yc + d * Math.sin(a));
            }
        }
        estrella.closePath();
        g2.setColor(Lapiz.aclarar(color, 0.65));
        g2.fill(estrella);
    }

    @Override
    void dibujar(Graphics2D g2, double t) {
        Logro l = actual;
        if (l == null) {
            return;
        }
        double entra = Lapiz.rebote(Math.min(1, t / 0.5));
        double sale = Lapiz.suave((t - DURACION + 0.4) / 0.4);
        int ancho = Math.min(ANCHO, getWidth() - 30);
        double x = (getWidth() - ancho) / 2.0;
        double y = -ALTO - 10 + (ALTO + 64) * (entra - sale);
        if (!Sprites.marco(g2, "juego/logro", (int) x, (int) y, ancho, ALTO)) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x - 3, y - 3, ancho + 6, ALTO + 6, 24, 24));
            g2.setColor(Tema.JUEGO_ORO);
            g2.fill(new RoundRectangle2D.Double(x, y, ancho, ALTO, 20, 20));
            g2.setColor(Tema.JUEGO_FONDO);
            g2.fill(new RoundRectangle2D.Double(x + 4, y + 4, ancho - 8, ALTO - 8, 16, 16));
        }
        double late = 1 + 0.06 * Math.sin(t * 6);
        medalla(g2, l, x + 48, y + ALTO / 2.0, 62 * late, true);
        g2.setFont(Tema.PEQUENA_NEGRITA);
        g2.setColor(Tema.JUEGO_ORO);
        g2.drawString("LOGRO DESBLOQUEADO", (float) x + 92, (float) y + 24);
        g2.setFont(Tema.JUEGO_BOTON);
        g2.setColor(Tema.JUEGO_TEXTO);
        g2.drawString(Lapiz.recortar(g2.getFontMetrics(), l.getTitulo(), ancho - 106), (float) x + 92, (float) y + 45);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.JUEGO_TEXTO_SUAVE);
        FontMetrics fm = g2.getFontMetrics();
        Arreglo<String> renglones = Lapiz.partir(fm, l.getTexto(), ancho - 108);
        for (int k = 0; k < Math.min(2, renglones.longitud()); k++) {
            String r = k == 1 && renglones.longitud() > 2 ? renglones.obtener(k) + "…" : renglones.obtener(k);
            g2.drawString(r, (float) x + 92, (float) y + 63 + k * 15);
        }
    }
}
