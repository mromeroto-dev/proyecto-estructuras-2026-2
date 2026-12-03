package estructuras.gui.juego;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Historia.Etapa;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;
import javax.swing.JComponent;

/**
 * La barra de abajo: un puesto por etapa, como en un restaurante de
 * videojuego. El puesto en el que se está se ve grande, con su nombre; los
 * demás, chiquitos, con su ícono. Los que faltan van en gris y con candado;
 * los hechos, en verde; y el que toca hacer, de su color (late si no se está
 * en él). A la derecha va el botón grande de seguir.
 */
final class BarraPuestos extends Animada {

    private static final int ALTO = 70;
    private static final int CHICO = 52;
    private static final int ENTRE = 12;
    private static final int ANCHO_SEGUIR = 250;

    private final Historia historia;
    private final Etapa[] puestos = Etapa.puestos();
    private final double[] anchos = new double[puestos.length];
    private final Rectangle[] lugares = new Rectangle[puestos.length];
    private final double[] sacude = new double[puestos.length];   // cuándo se tocó uno bloqueado
    private final Consumer<Etapa> alElegir;
    private final BotonJuego seguir = new BotonJuego("Seguir →", Tema.ACENTO);
    private Etapa vista = Etapa.INDICE;
    private int encima = -1;

    /**
     * Crea la barra.
     *
     * @param historia de dónde se sabe cómo va cada puesto
     * @param alElegir qué hacer al tocar un puesto (aunque esté bloqueado)
     * @param alSeguir qué hacer con el botón grande
     */
    BarraPuestos(Historia historia, Consumer<Etapa> alElegir, Runnable alSeguir) {
        this.historia = historia;
        this.alElegir = alElegir;
        for (int k = 0; k < puestos.length; k++) {
            anchos[k] = CHICO;
            lugares[k] = new Rectangle();
            sacude[k] = -10;
        }
        seguir.addActionListener(e -> alSeguir.run());
        add(seguir);
        setToolTipText("");
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                encima = en(e);
                setCursor(java.awt.Cursor.getPredefinedCursor(encima >= 0 ? java.awt.Cursor.HAND_CURSOR
                        : java.awt.Cursor.DEFAULT_CURSOR));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                encima = -1;
            }

            @Override
            public void mousePressed(MouseEvent e) {
                int k = en(e);
                if (k >= 0) {
                    if (estado(k) == 0) {
                        sacude[k] = segundos();
                    }
                    BarraPuestos.this.alElegir.accept(puestos[k]);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    private int en(MouseEvent e) {
        for (int k = 0; k < lugares.length; k++) {
            if (lugares[k].contains(e.getPoint())) {
                return k;
            }
        }
        return -1;
    }

    /** Dice qué puesto se está viendo. */
    void setVista(Etapa vista) {
        this.vista = vista;
        repaint();
    }

    /** Cambia el botón grande (texto null: se esconde). */
    void setSeguir(String texto, boolean late) {
        seguir.setVisible(texto != null);
        if (texto != null) {
            seguir.setText(texto);
            seguir.setLate(late);
        }
    }

    /** El botón grande (para el tutorial). */
    JComponent getSeguir() {
        return seguir;
    }

    /** Dónde está un puesto, en coordenadas de la barra. */
    Rectangle lugar(Etapa e) {
        for (int k = 0; k < puestos.length; k++) {
            if (puestos[k] == e) {
                return lugares[k];
            }
        }
        return new Rectangle();
    }

    /** 2 si el puesto está hecho, 1 si es el que toca y 0 si todavía está bloqueado. */
    private int estado(int k) {
        Etapa actual = historia.getEtapa();
        return actual == null || puestos[k].ordinal() > actual.ordinal() ? 0 : puestos[k] == actual ? 1 : 2;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(600, ALTO);
    }

    @Override
    public void doLayout() {
        int w = Math.min(ANCHO_SEGUIR, getWidth() / 4);
        seguir.setBounds(getWidth() - w - 14, 11, w, ALTO - 22);
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        int k = en(e);
        if (k < 0) {
            return null;
        }
        String como = switch (estado(k)) {
            case 0 -> " (todavía no)";
            case 1 -> " (toca ahora)";
            default -> " (hecho)";
        };
        return puestos[k] + como;
    }

    @Override
    void avanzar() {
        FontMetrics fm = getFontMetrics(Tema.JUEGO_BOTON);
        for (int k = 0; k < puestos.length; k++) {
            double meta = puestos[k] == vista ? CHICO + fm.stringWidth(puestos[k].toString()) + 24 : CHICO;
            anchos[k] += (meta - anchos[k]) * 0.28;
        }
    }

    @Override
    void dibujar(Graphics2D g2, double t) {
        int w = getWidth();
        if (!Sprites.fondo(g2, "juego/barra", 0, 0, w, ALTO)) {
            g2.setColor(Tema.JUEGO_BARRA);
            g2.fillRect(0, 0, w, ALTO);
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fillRect(0, 0, w, 4);
            g2.setColor(Lapiz.aclarar(Tema.JUEGO_BARRA, 0.15));
            g2.fillRect(0, 4, w, 3);
        }
        double total = (puestos.length - 1) * ENTRE;
        for (double a : anchos) {
            total += a;
        }
        // Centrada en la pantalla, si el botón de seguir no la tapa
        double hasta = seguir.isVisible() ? seguir.getX() - 16 : w - 16;
        double x = Math.max(12, Math.min((w - total) / 2, hasta - total));
        double cy = ALTO / 2.0 + 2;
        // El camino que une los puestos
        g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double xc = x;
        for (int k = 0; k < puestos.length; k++) {
            if (k > 0) {
                g2.setColor(estado(k) > 0 ? Tema.PUESTO_HECHO : Lapiz.oscurecer(Tema.PUESTO_BLOQUEADO, 0.35));
                g2.draw(new java.awt.geom.Line2D.Double(xc - ENTRE - 4, cy, xc + 4, cy));
            }
            xc += anchos[k] + ENTRE;
        }
        for (int k = 0; k < puestos.length; k++) {
            double corre = 0;
            double desde = t - sacude[k];
            if (desde < 0.45) {
                corre = 6 * Math.sin(desde * 45) * (1 - desde / 0.45);
            }
            lugares[k].setBounds((int) Math.round(x), (int) Math.round(cy - CHICO / 2.0), (int) Math.round(anchos[k]), CHICO);
            puesto(g2, k, x + corre, cy, anchos[k], t);
            x += anchos[k] + ENTRE;
        }
    }

    private void puesto(Graphics2D g2, int k, double x, double cy, double ancho, double t) {
        int estado = estado(k);
        boolean viendo = puestos[k] == vista;
        Color color = estado == 0 ? Tema.PUESTO_BLOQUEADO : estado == 2 ? Tema.PUESTO_HECHO : Iconos.colorDe(puestos[k]);
        double y = cy - CHICO / 2.0;
        if (estado == 1 && !viendo) {
            // Toca este: late
            double pulso = 0.5 + 0.5 * Math.sin(t * 5);
            Lapiz.conAlfa(g2, 0.25 + 0.35 * pulso, () -> {
                g2.setColor(color);
                double m = 5 + 4 * pulso;
                g2.fill(new RoundRectangle2D.Double(x - m, y - m, ancho + 2 * m, CHICO + 2 * m, CHICO + 2 * m, CHICO + 2 * m));
            });
        }
        String sprite = estado == 0 ? "juego/puesto_bloqueado" : estado == 2 ? "juego/puesto_hecho"
                : viendo ? "juego/puesto_actual" : "juego/puesto";
        if (!Sprites.marco(g2, sprite, (int) x, (int) y, (int) Math.round(ancho), CHICO)) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x, y, ancho, CHICO, CHICO, CHICO));
            Color c = encima == k && estado > 0 ? Lapiz.aclarar(color, 0.18) : color;
            g2.setColor(Lapiz.oscurecer(c, 0.28));
            g2.fill(new RoundRectangle2D.Double(x + 3, y + 3, ancho - 6, CHICO - 6, CHICO - 6, CHICO - 6));
            g2.setColor(c);
            g2.fill(new RoundRectangle2D.Double(x + 3, y + 3, ancho - 6, CHICO - 10, CHICO - 8, CHICO - 8));
            Lapiz.conAlfa(g2, 0.2, () -> {
                g2.setColor(Color.WHITE);
                g2.fill(new RoundRectangle2D.Double(x + 12, y + 6, ancho - 24, 14, 14, 14));
            });
            if (viendo) {
                g2.setColor(Tema.JUEGO_TEXTO);
                g2.setStroke(new BasicStroke(2.4f));
                g2.draw(new RoundRectangle2D.Double(x + 3.5, y + 3.5, ancho - 7, CHICO - 7, CHICO - 7, CHICO - 7));
            }
        }
        double xi = x + CHICO / 2.0;
        Color tinta = estado == 0 ? Lapiz.mezclar(Tema.PUESTO_BLOQUEADO, Color.WHITE, 0.45) : Color.WHITE;
        Lapiz.conAlfa(g2, estado == 0 ? 0.75 : 1, () -> Iconos.dibujar(g2, Iconos.de(puestos[k]), xi, cy, 27, tinta));
        if (ancho > CHICO + 12) {
            g2.setFont(Tema.JUEGO_BOTON);
            java.awt.Shape recorte = g2.getClip();
            g2.clip(new RoundRectangle2D.Double(x + CHICO - 8, y, ancho - CHICO - 2, CHICO, 10, 10));
            FontMetrics fm = g2.getFontMetrics();
            Lapiz.conBorde(g2, puestos[k].toString(), x + CHICO - 3, cy - fm.getHeight() / 2.0 + fm.getAscent(), Color.WHITE,
                    Lapiz.oscurecer(color, 0.5), 1.6);
            g2.setClip(recorte);
        }
        if (estado != 1) {
            // La marca: un chulo si está hecho, un candado si no se puede todavía
            double r = 10;
            double mx = x + ancho - 8;
            double my = y + CHICO - 9;
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new Ellipse2D.Double(mx - r, my - r, 2 * r, 2 * r));
            g2.setColor(estado == 2 ? Lapiz.oscurecer(Tema.PUESTO_HECHO, 0.3) : Lapiz.oscurecer(Tema.PUESTO_BLOQUEADO, 0.4));
            g2.fill(new Ellipse2D.Double(mx - r + 2, my - r + 2, 2 * r - 4, 2 * r - 4));
            Iconos.dibujar(g2, estado == 2 ? "chulo" : "candado", mx, my, 13, Color.WHITE);
        }
    }
}
