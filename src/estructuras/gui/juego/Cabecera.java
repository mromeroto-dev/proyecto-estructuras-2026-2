package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Dinero;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Negativo;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.JButton;

/**
 * La franja de arriba: a la izquierda, el botón que despliega los negativos
 * (con cuántos van en el ciclo) y el de pausa; en el medio, el ciclo, con un
 * punto por cada uno; y a la derecha, la caja de la aerolínea.
 */
final class Cabecera extends Animada {

    private static final int ALTO = 46;
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("EEE d 'de' MMM", Locale.forLanguageTag("es-CO"));

    private final Historia historia;
    private final Negativos negativos = new Negativos();
    private final Pausa pausa = new Pausa();
    private double cajaVista = Double.NaN;   // la cifra se va moviendo hacia la de verdad
    private int cuantos;
    private double cambio = -10;             // cuándo subió la cuenta de negativos

    /**
     * Crea la franja.
     *
     * @param historia    de dónde salen el ciclo, la caja y los negativos
     * @param alNegativos qué hacer al pulsar el botón de los negativos
     * @param alPausar    qué hacer al pulsar el de pausa
     */
    Cabecera(Historia historia, Runnable alNegativos, Runnable alPausar) {
        this.historia = historia;
        negativos.addActionListener(e -> alNegativos.run());
        pausa.addActionListener(e -> alPausar.run());
        add(negativos);
        add(pausa);
    }

    /** Vuelve a contar los negativos (si hay más, el botón salta). */
    void refrescar() {
        Arreglo<Negativo> lista = historia.negativos();
        int total = 0;
        for (int k = 0; k < lista.longitud(); k++) {
            total += lista.obtener(k).cuantos();
        }
        if (total > cuantos) {
            cambio = segundos();
        }
        cuantos = total;
        repaint();
    }

    /** Dónde están el botón de negativos, el de pausa y la caja, en coordenadas de la franja. */
    Rectangle lugar(String nombre) {
        return switch (nombre) {
            case "negativos" -> negativos.getBounds();
            case "pausa" -> pausa.getBounds();
            default -> new Rectangle(getWidth() - 220, 4, 210, ALTO - 8);
        };
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(600, ALTO);
    }

    @Override
    public void doLayout() {
        pausa.setBounds(10, 4, 40, 40);
        negativos.setBounds(58, 4, negativos.getPreferredSize().width, 40);
    }

    @Override
    void dibujar(Graphics2D g2, double t) {
        int w = getWidth();
        if (!Sprites.fondo(g2, "juego/cabecera", 0, 0, w, ALTO)) {
            g2.setColor(Tema.JUEGO_BARRA);
            g2.fillRect(0, 0, w, ALTO);
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fillRect(0, ALTO - 4, w, 4);
        }
        if (!historia.isActiva()) {
            return;
        }
        // El ciclo, con un punto por cada uno
        int n = Historia.JORNADAS;
        g2.setFont(Tema.JUEGO_BOTON);
        FontMetrics fm = g2.getFontMetrics();
        String ciclo = "Ciclo " + historia.getNumero();
        String fecha = historia.fecha().format(FECHA).replace(".", "");
        g2.setFont(Tema.NORMAL);
        int anchoFecha = g2.getFontMetrics().stringWidth(fecha);
        int total = fm.stringWidth(ciclo) + 18 + n * 18 + 14 + anchoFecha;
        double x = w / 2.0 - total / 2.0;
        g2.setFont(Tema.JUEGO_BOTON);
        Lapiz.conBorde(g2, ciclo, x, 29, Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 2);
        x += fm.stringWidth(ciclo) + 18;
        for (int c = 1; c <= n; c++) {
            double r = c == historia.getNumero() ? 7.5 + Math.sin(t * 4) : 5.5;
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new Ellipse2D.Double(x - r - 2, 22.5 - r - 2, 2 * r + 4, 2 * r + 4));
            g2.setColor(c < historia.getNumero() ? Tema.PUESTO_HECHO : c == historia.getNumero() ? Tema.JUEGO_ORO
                    : Tema.PUESTO_BLOQUEADO);
            g2.fill(new Ellipse2D.Double(x - r, 22.5 - r, 2 * r, 2 * r));
            x += 18;
        }
        g2.setFont(Tema.NORMAL);
        g2.setColor(Tema.JUEGO_TEXTO_SUAVE);
        g2.drawString(fecha, (float) (x + 8), 28);

        sospecha(g2, w, t);

        // La caja
        double caja = historia.caja();
        cajaVista = Double.isNaN(cajaVista) ? caja : Math.abs(caja - cajaVista) < 1000 ? caja : cajaVista + (caja - cajaVista) * 0.12;
        g2.setFont(Tema.JUEGO_BOTON);
        String texto = Dinero.corto(Math.round(cajaVista));
        int an = g2.getFontMetrics().stringWidth(texto) + 52;
        g2.setColor(Tema.JUEGO_BORDE);
        g2.fill(new RoundRectangle2D.Double(w - an - 12, 6, an, 34, 34, 34));
        g2.setColor(Tema.JUEGO_FONDO);
        g2.fill(new RoundRectangle2D.Double(w - an - 10, 8, an - 4, 30, 30, 30));
        if (!Sprites.centrado(g2, "juego/moneda", w - an + 8, 23, 26, 26)) {
            g2.setColor(Lapiz.oscurecer(Tema.JUEGO_ORO, 0.35));
            g2.fill(new Ellipse2D.Double(w - an - 5, 10, 26, 26));
            g2.setColor(Tema.JUEGO_ORO);
            g2.fill(new Ellipse2D.Double(w - an - 3, 12, 22, 22));
            g2.setFont(Tema.NEGRITA);
            g2.setColor(Lapiz.oscurecer(Tema.JUEGO_ORO, 0.55));
            Lapiz.centrado(g2, "$", w - an + 8, 23);
        }
        g2.setFont(Tema.JUEGO_BOTON);
        g2.setColor(caja < 0 ? Lapiz.aclarar(Tema.PELIGRO, 0.4) : Tema.JUEGO_TEXTO);
        g2.drawString(texto, w - an + 26, 29);
    }

    /** La sospecha de la DIAN, en una barra, cuando ya hay alguna. */
    private void sospecha(Graphics2D g2, int w, double t) {
        int s = historia.sospecha();
        if (s <= 0) {
            return;
        }
        int an = 150;
        int x = w - 230 - an;
        boolean late = s >= 75;
        g2.setColor(Tema.JUEGO_BORDE);
        g2.fill(new RoundRectangle2D.Double(x, 8, an, 30, 30, 30));
        g2.setColor(Tema.JUEGO_FONDO);
        g2.fill(new RoundRectangle2D.Double(x + 2, 10, an - 4, 26, 26, 26));
        g2.setColor(Lapiz.mezclar(s >= 50 ? Tema.PELIGRO : Tema.ADVERTENCIA, Color.WHITE, late ? 0.2 + 0.2 * Math.sin(t * 7) : 0));
        g2.fill(new RoundRectangle2D.Double(x + 2, 10, Math.max(26, (an - 4) * s / 100.0), 26, 26, 26));
        g2.setFont(Tema.NEGRITA);
        Lapiz.conBordeCentrado(g2, "DIAN " + s + " %", x + an / 2.0, 23, Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 2);
    }

    /** Un botón sin fondo de Swing: la cabecera los dibuja a mano. */
    private abstract static class Liso extends JButton {

        Liso() {
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        abstract void dibujar(Graphics2D g2, boolean encima);

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.configurar(g2);
            dibujar(g2, getModel().isRollover());
            g2.dispose();
        }

        static void pastilla(Graphics2D g2, int w, int h, Color c) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));
            g2.setColor(Lapiz.oscurecer(c, 0.3));
            g2.fill(new RoundRectangle2D.Double(2.5, 2.5, w - 5, h - 5, h - 5, h - 5));
            g2.setColor(c);
            g2.fill(new RoundRectangle2D.Double(2.5, 2.5, w - 5, h - 8, h - 7, h - 7));
        }
    }

    private static final class Pausa extends Liso {

        Pausa() {
            setToolTipText("Pausa (Esc)");
        }

        @Override
        void dibujar(Graphics2D g2, boolean encima) {
            pastilla(g2, getWidth(), getHeight(), encima ? Lapiz.aclarar(Tema.PUESTO_BLOQUEADO, 0.2) : Tema.PUESTO_BLOQUEADO);
            Iconos.dibujar(g2, "pausa", getWidth() / 2.0, getHeight() / 2.0 - 1, 20, Color.WHITE);
        }
    }

    private final class Negativos extends Liso {

        Negativos() {
            setToolTipText("Lo malo de este ciclo y de la partida, por puesto");
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(getFontMetrics(Tema.JUEGO_BOTON).stringWidth("Negativos") + 92, 40);
        }

        @Override
        void dibujar(Graphics2D g2, boolean encima) {
            Color c = cuantos == 0 ? Tema.PUESTO_HECHO : Tema.PELIGRO;
            pastilla(g2, getWidth(), getHeight(), encima ? Lapiz.aclarar(c, 0.15) : c);
            Iconos.dibujar(g2, "negativos", 24, 19, 22, Color.WHITE);
            g2.setFont(Tema.JUEGO_BOTON);
            FontMetrics fm = g2.getFontMetrics();
            Lapiz.conBorde(g2, "Negativos", 42, 19 - fm.getHeight() / 2.0 + fm.getAscent(), Color.WHITE, Lapiz.oscurecer(c, 0.5), 1.5);
            double desde = segundos() - cambio;
            double r = 13 + (desde < 0.6 ? 6 * Math.abs(Math.sin(desde * 16)) * (1 - desde / 0.6) : 0);
            double bx = getWidth() - 24;
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new Ellipse2D.Double(bx - r, 19 - r, 2 * r, 2 * r));
            g2.setColor(Color.WHITE);
            g2.setFont(Tema.NEGRITA);
            Lapiz.centrado(g2, cuantos > 99 ? "99" : String.valueOf(cuantos), bx, 19);
        }
    }
}
