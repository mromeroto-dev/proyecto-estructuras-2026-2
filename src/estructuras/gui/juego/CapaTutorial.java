package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.BasicStroke;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

/**
 * El tutorial del primer ciclo: el técnico explica el puesto paso por paso. En cada
 * paso se oscurece todo menos lo que se señala (con un aro que late y una
 * flecha que salta) y sale un globo con el texto, que se escribe solo. Los
 * pasos normales siguen con un clic; los que esperan («>» en el archivo) no
 * oscurecen nada: siguen cuando se hace lo que piden.
 */
final class CapaTutorial extends Animada {

    /** Dónde está el archivo, desde la carpeta del proyecto. */
    static final String ARCHIVO = "recursos/textos/tutorial.txt";

    private static final double LETRAS_POR_SEGUNDO = 60;
    private static final int ANCHO_GLOBO = 560;
    private static final int CARA = 72;

    /**
     * Un paso.
     *
     * @param espera true si sigue cuando se hace lo que pide
     * @param lugar  qué señala
     * @param texto  lo que dice
     */
    record Paso(boolean espera, String lugar, String texto) {
    }

    private final PantallaJuego juego;
    private final BotonJuego saltar = new BotonJuego("Saltar tutorial", Tema.PUESTO_BLOQUEADO);
    private Arreglo<Paso> pasos = new Arreglo<>();
    private String quien = "tecnico";
    private Estacion estacion;
    private int actual = -1;
    private double inicioPaso;
    private Runnable alTerminar = () -> { };
    private Rectangle globo = new Rectangle();

    CapaTutorial(PantallaJuego juego, Runnable alSaltar) {
        this.juego = juego;
        setOpaque(false);
        setVisible(false);
        saltar.setFont(Tema.PEQUENA_NEGRITA);
        saltar.addActionListener(e -> {
            terminar();
            alSaltar.run();
        });
        add(saltar);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (actual >= 0 && !pasos.obtener(actual).espera()) {
                    seguir();
                }
            }
        });
        for (int tecla : new int[] {KeyEvent.VK_SPACE, KeyEvent.VK_ENTER}) {
            getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(tecla, 0), "seguir");
        }
        getActionMap().put("seguir", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isVisible() && actual >= 0 && !pasos.obtener(actual).espera()) {
                    seguir();
                }
            }
        });
    }

    /**
     * Entiende los renglones de una sección de tutorial.txt: «lugar: texto», con
     * «>» adelante si el paso espera a que se haga.
     */
    static Arreglo<Paso> entender(Arreglo<String> renglones) {
        Arreglo<Paso> pasos = new Arreglo<>();
        for (int k = 0; k < renglones.longitud(); k++) {
            String r = renglones.obtener(k);
            boolean espera = r.startsWith(">");
            if (espera) {
                r = r.substring(1).trim();
            }
            int dosPuntos = r.indexOf(": ");
            pasos.agregar(dosPuntos < 0 ? new Paso(false, "centro", r)
                    : new Paso(espera, r.substring(0, dosPuntos).trim(), r.substring(dosPuntos + 2).trim()));
        }
        return pasos;
    }

    /** Cambia quién explica: el dibujo de un personaje (ver Personajes). */
    void setQuien(String quien) {
        this.quien = quien;
    }

    /** Empieza los pasos de un puesto. */
    void empezar(Estacion estacion, Arreglo<Paso> pasos, Runnable alTerminar) {
        this.estacion = estacion;
        this.pasos = pasos;
        this.alTerminar = alTerminar;
        actual = -1;
        setVisible(true);
        siguiente();
    }

    /** true mientras tapa la pantalla (en los pasos que no esperan): el juego va en pausa. */
    boolean bloquea() {
        return isVisible() && actual >= 0 && !pasos.obtener(actual).espera();
    }

    /** Lo quita de una vez, sin avisar. */
    void cancelar() {
        // Primero se olvida el paso: al esconderse, Swing pregunta por lo que hay debajo del mouse (ver contains)
        actual = -1;
        pasos = new Arreglo<>();
        alTerminar = () -> { };
        setVisible(false);
    }

    private void terminar() {
        Runnable despues = alTerminar;
        cancelar();
        despues.run();
        juego.actualizarPausa();
    }

    private boolean escrito() {
        return (segundos() - inicioPaso) * LETRAS_POR_SEGUNDO >= pasos.obtener(actual).texto().length();
    }

    private void seguir() {
        if (!escrito()) {
            inicioPaso = -1000; // se completa el texto
        } else {
            siguiente();
        }
    }

    private void siguiente() {
        actual++;
        if (actual >= pasos.longitud()) {
            terminar();
            return;
        }
        inicioPaso = segundos();
        juego.actualizarPausa();
        repaint();
    }

    @Override
    void avanzar() {
        if (actual >= 0 && pasos.obtener(actual).espera() && estacion.hecho(pasos.obtener(actual).lugar())) {
            siguiente();
        }
    }

    /** En los pasos que esperan, los clics pasan de largo (menos en el globo). */
    @Override
    public boolean contains(int x, int y) {
        return super.contains(x, y) && actual >= 0 && (!pasos.obtener(actual).espera() || globo.contains(x, y));
    }

    // --- Dibujo ---

    @Override
    void dibujar(Graphics2D g2, double t) {
        if (actual < 0 || actual >= pasos.longitud()) {
            return;
        }
        Paso p = pasos.obtener(actual);
        int w = getWidth();
        int h = getHeight();
        Rectangle r = juego.lugar(p.lugar(), estacion);
        if (r != null) {
            r = new Rectangle(r.x - 8, r.y - 8, r.width + 16, r.height + 16).intersection(new Rectangle(4, 4, w - 8, h - 8));
        }
        double pulso = 0.5 + 0.5 * Math.sin(t * 5);
        if (!p.espera()) {
            Area velo = new Area(new Rectangle(0, 0, w, h));
            if (r != null) {
                velo.subtract(new Area(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 18, 18)));
            }
            Lapiz.conAlfa(g2, 0.62 * Lapiz.suave((t - inicioPaso) / 0.25 + (actual > 0 ? 1 : 0)), () -> {
                g2.setColor(Tema.JUEGO_BORDE);
                g2.fill(velo);
            });
        }
        if (r != null) {
            double m = 3 + 5 * pulso;
            g2.setStroke(new BasicStroke(4f));
            g2.setColor(Tema.JUEGO_ORO);
            g2.draw(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 18, 18));
            Rectangle aro = r;
            Lapiz.conAlfa(g2, 0.6 * (1 - pulso), () -> g2.draw(new RoundRectangle2D.Double(aro.x - m, aro.y - m,
                    aro.width + 2 * m, aro.height + 2 * m, 22, 22)));
        }
        g2.setFont(Tema.JUEGO_DIALOGO.deriveFont(17f));
        FontMetrics fm = g2.getFontMetrics();
        int ancho = Math.min(ANCHO_GLOBO, w - 40);
        Arreglo<String> renglones = Lapiz.partir(fm, p.texto(), ancho - CARA - 56);
        int alto = Math.max(CARA + 30, 28 + renglones.longitud() * (fm.getHeight() + 2)) + 44;
        globo = ponerGlobo(r, ancho, alto, w, h);
        globo(g2, p, renglones, fm, t);
        if (r != null) {
            flecha(g2, r, t);
        }
        int as = saltar.getPreferredSize().width;
        saltar.setBounds(globo.x + 14, globo.y + globo.height - 42, as, 32);
    }

    /** Dónde cabe el globo sin tapar lo que se señala: debajo, encima, a los lados o, si no, abajo. */
    private static Rectangle ponerGlobo(Rectangle r, int ancho, int alto, int w, int h) {
        int x = (w - ancho) / 2;
        if (r == null) {
            return new Rectangle(x, (h - alto) / 2, ancho, alto);
        }
        int separa = 44; // para la flecha
        int cx = Math.max(14, Math.min(w - ancho - 14, r.x + r.width / 2 - ancho / 2));
        int cy = Math.max(14, Math.min(h - alto - 14, r.y + r.height / 2 - alto / 2));
        Rectangle[] opciones = {new Rectangle(cx, r.y + r.height + separa, ancho, alto), new Rectangle(cx, r.y - alto - separa, ancho, alto),
            new Rectangle(r.x - ancho - separa, cy, ancho, alto), new Rectangle(r.x + r.width + separa, cy, ancho, alto)};
        Rectangle pantalla = new Rectangle(8, 8, w - 16, h - 16);
        for (Rectangle o : opciones) {
            if (pantalla.contains(o)) {
                return o;
            }
        }
        // Lo que se señala es casi toda la pantalla: el globo va encima, abajo
        return new Rectangle(x, r.y + r.height / 2 > h / 2 + 60 ? 60 : h - alto - 110, ancho, alto);
    }

    private void globo(Graphics2D g2, Paso p, Arreglo<String> renglones, FontMetrics fm, double t) {
        int x = globo.x;
        int y = globo.y;
        if (!Sprites.marco(g2, "juego/dialogo", x, y, globo.width, globo.height)) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x - 3, y - 3, globo.width + 6, globo.height + 6, 24, 24));
            g2.setColor(Tema.DIALOGO_FONDO);
            g2.fill(new RoundRectangle2D.Double(x, y, globo.width, globo.height, 20, 20));
        }
        boolean hablando = !escrito();
        Personajes.cara(g2, quien, hablando ? "" : "contento", x + 22 + CARA / 2.0, y + 18 + CARA / 2.0, CARA, hablando, t);
        g2.setFont(Tema.JUEGO_DIALOGO.deriveFont(17f));
        g2.setColor(Tema.DIALOGO_TEXTO);
        int letras = (int) Math.min(p.texto().length(), Math.max(0, (t - inicioPaso) * LETRAS_POR_SEGUNDO));
        int ty = y + 20 + fm.getAscent();
        for (int k = 0; k < renglones.longitud() && letras > 0; k++) {
            String r = renglones.obtener(k);
            g2.drawString(r.substring(0, Math.min(r.length(), letras)), x + CARA + 40, ty + k * (fm.getHeight() + 2));
            letras -= r.length() + 1;
        }
        g2.setFont(Tema.NEGRITA);
        FontMetrics fp = g2.getFontMetrics();
        String pie = p.espera() ? "¡Hazlo tú!" : "Clic para seguir ▸";
        double alfa = 0.55 + 0.45 * Math.sin(t * 5);
        Lapiz.conAlfa(g2, hablando ? 0.35 : alfa, () -> {
            g2.setColor(p.espera() ? Tema.PUESTO_HECHO : Tema.ACENTO);
            g2.drawString(pie, x + globo.width - 20 - fp.stringWidth(pie), y + globo.height - 20);
        });
        String cuenta = (actual + 1) + "/" + pasos.longitud();
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.DIALOGO_BORDE);
        Lapiz.centrado(g2, cuenta, x + globo.width / 2.0, y + globo.height - 25);
    }

    /** La flecha que salta, del lado del globo, apuntando a lo señalado. */
    private void flecha(Graphics2D g2, Rectangle r, double t) {
        double salto = 7 * Math.abs(Math.sin(t * 4));
        double x;
        double y;
        double giro;
        if (globo.y >= r.y + r.height) {
            x = limitar(globo.getCenterX(), r.x + 20, r.x + r.width - 20);
            y = r.y + r.height + 6 + salto;
            giro = 0;
        } else if (globo.y + globo.height <= r.y) {
            x = limitar(globo.getCenterX(), r.x + 20, r.x + r.width - 20);
            y = r.y - 6 - salto;
            giro = Math.PI;
        } else if (globo.x + globo.width <= r.x) {
            x = r.x - 6 - salto;
            y = limitar(globo.getCenterY(), r.y + 20, r.y + r.height - 20);
            giro = Math.PI / 2;
        } else if (globo.x >= r.x + r.width) {
            x = r.x + r.width + 6 + salto;
            y = limitar(globo.getCenterY(), r.y + 20, r.y + r.height - 20);
            giro = -Math.PI / 2;
        } else {
            return; // el globo está encima de lo señalado
        }
        java.awt.geom.AffineTransform antes = g2.getTransform();
        g2.translate(x, y);
        g2.rotate(giro);
        Path2D p = new Path2D.Double();
        p.moveTo(0, 0);
        p.lineTo(15, 17);
        p.lineTo(6, 17);
        p.lineTo(6, 32);
        p.lineTo(-6, 32);
        p.lineTo(-6, 17);
        p.lineTo(-15, 17);
        p.closePath();
        g2.setColor(Tema.JUEGO_ORO);
        g2.fill(p);
        g2.setColor(Tema.JUEGO_BORDE);
        g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(p);
        g2.setTransform(antes);
    }

    private static double limitar(double v, double minimo, double maximo) {
        return maximo < minimo ? (minimo + maximo) / 2 : Math.max(minimo, Math.min(maximo, v));
    }
}
