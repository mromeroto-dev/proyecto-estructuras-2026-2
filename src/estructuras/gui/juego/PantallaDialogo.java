package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.Guion.Linea;
import estructuras.simulacion.Guion.Tipo;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

/**
 * Una escena del guion (ver Guion): el fondo, los personajes de cuerpo entero
 * y el cuadro de diálogo, donde el texto se escribe solo. Con un clic, con el
 * espacio o con Enter se termina de escribir o se pasa al renglón siguiente;
 * «Saltar» termina la escena.
 *
 * Los efectos («@efecto») duran hasta el siguiente renglón o efecto: zzz (salen
 * zetas), celular (vibra un celular), colgar (se apaga), temblor y destello. Un
 * titular («@titular») es el letrero de un noticiero: dura hasta que cambie el
 * fondo o salga otro.
 */
final class PantallaDialogo extends Animada {

    private static final double LETRAS_POR_SEGUNDO = 48;
    private static final int RELLENO = 26;

    private final BotonJuego saltar = new BotonJuego("Saltar ≫", Tema.JUEGO_BARRA);

    private Arreglo<Linea> lineas = new Arreglo<>();
    private Runnable alTerminar = () -> { };
    private int actual = -1;
    private String escena = "negro";
    private double cambioEscena = -10;   // cuándo cambió el fondo
    private String efecto = "";
    private double inicioEfecto;
    private String titular = "";
    private double inicioTitular;
    private double inicioLinea;
    private boolean completa;
    // Los que están en escena: a la izquierda el jugador, a la derecha el último que habló de los demás
    private String izquierda = "";
    private String gestoIzquierda = "";
    private String derecha = "";
    private String gestoDerecha = "";
    private double entroIzquierda;
    private double entroDerecha;

    /** Crea la pantalla, sin ninguna escena. */
    public PantallaDialogo() {
        add(saltar);
        saltar.setFont(Tema.NEGRITA);
        saltar.addActionListener(e -> terminar());
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                seguir();
            }
        });
        for (int tecla : new int[] {KeyEvent.VK_SPACE, KeyEvent.VK_ENTER, KeyEvent.VK_RIGHT}) {
            getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(tecla, 0), "seguir");
        }
        getActionMap().put("seguir", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    seguir();
                }
            }
        });
    }

    /**
     * Muestra una escena.
     *
     * @param lineas     sus renglones (ver Guion.escena)
     * @param alTerminar qué hacer al terminar (o al saltarla)
     */
    public void mostrar(Arreglo<Linea> lineas, Runnable alTerminar) {
        this.lineas = lineas;
        this.alTerminar = alTerminar;
        actual = -1;
        escena = "negro";
        efecto = "";
        titular = "";
        izquierda = "";
        derecha = "";
        reiniciarTiempo();
        siguiente();
    }

    private void terminar() {
        Runnable despues = alTerminar;
        alTerminar = () -> { };
        lineas = new Arreglo<>();
        despues.run();
    }

    /** Un clic: si el texto no se ha terminado de escribir, lo completa; si ya, pasa al siguiente. */
    private void seguir() {
        if (actual < 0 || actual >= lineas.longitud()) {
            return;
        }
        if (!completa && !escrito()) {
            completa = true;
        } else {
            siguiente();
        }
    }

    private boolean escrito() {
        return (segundos() - inicioLinea) * LETRAS_POR_SEGUNDO >= lineas.obtener(actual).texto().length();
    }

    /** Pasa al siguiente renglón, cumpliendo las indicaciones que haya antes. */
    private void siguiente() {
        boolean huboEfecto = false;
        while (true) {
            actual++;
            if (actual >= lineas.longitud()) {
                terminar();
                return;
            }
            Linea l = lineas.obtener(actual);
            if (l.tipo() == Tipo.ESCENA) {
                escena = l.texto();
                cambioEscena = segundos();
                izquierda = "";
                derecha = "";
                efecto = "";
                titular = "";
            } else if (l.tipo() == Tipo.TITULAR) {
                titular = l.texto();
                inicioTitular = segundos();
            } else if (l.tipo() == Tipo.EFECTO) {
                efecto = l.texto().toLowerCase();
                inicioEfecto = segundos();
                huboEfecto = true;
            } else {
                if (!huboEfecto && !l.dibujo().isEmpty() && !efecto.equals("zzz")) {
                    efecto = ""; // los efectos duran hasta que alguien más habla
                }
                entrar(l);
                inicioLinea = segundos();
                completa = false;
                return;
            }
        }
    }

    /** El que habla entra a escena (si no estaba). */
    private void entrar(Linea l) {
        if (l.dibujo().isEmpty()) {
            return;
        }
        if (l.dibujo().equals("jugador")) {
            if (izquierda.isEmpty()) {
                entroIzquierda = segundos();
            }
            izquierda = l.dibujo();
            gestoIzquierda = l.gesto();
            if (efecto.equals("zzz") && !l.gesto().equals("dormido")) {
                efecto = ""; // se despertó
            }
        } else {
            if (!derecha.equals(l.dibujo())) {
                entroDerecha = segundos();
            }
            derecha = l.dibujo();
            gestoDerecha = l.gesto();
        }
    }

    @Override
    public void doLayout() {
        int ancho = saltar.getPreferredSize().width;
        saltar.setBounds(getWidth() - ancho - 20, 18, ancho, saltar.getPreferredSize().height);
    }

    // --- Dibujo ---

    private int altoCuadro() {
        return Math.max(150, (int) (getHeight() * 0.25));
    }

    @Override
    void dibujar(Graphics2D g2, double t) {
        int w = getWidth();
        int h = getHeight();
        if (actual < 0 || actual >= lineas.longitud()) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fillRect(0, 0, w, h);
            return;
        }
        Linea l = lineas.obtener(actual);
        double desde = t - inicioEfecto;
        if (efecto.equals("temblor") || (efecto.equals("celular") && desde % 1.2 < 0.5)) {
            double fuerza = efecto.equals("temblor") ? 8 * Math.max(0, 1 - desde / 0.8) : 2;
            g2.translate(fuerza * Math.sin(t * 60), fuerza * Math.cos(t * 47));
        }
        Escenarios.dibujar(g2, escena, w, h, t);

        // Los personajes: se apoyan detrás del cuadro de diálogo. El que habla se ve adelante y los demás, apagados
        int piso = h - altoCuadro() + 34;
        int disponible = piso - 24;
        double escala = Personajes.escala(new String[] {izquierda, derecha}, disponible);
        personaje(g2, izquierda, gestoIzquierda, w * 0.24, piso, disponible, escala, entroIzquierda, l, t, -1);
        personaje(g2, derecha, gestoDerecha, w * 0.72, piso, disponible, escala, entroDerecha, l, t, 1);

        if (!titular.isEmpty()) {
            titular(g2, w, h, t);
        }
        if (efecto.equals("zzz")) {
            zetas(g2, izquierda.isEmpty() ? w * 0.3 : w * 0.24, piso - disponible * 0.62, desde);
        } else if (efecto.equals("celular") || (efecto.equals("colgar") && desde < 1)) {
            celular(g2, w * 0.5, h * 0.34, desde, efecto.equals("colgar"));
        } else if (efecto.equals("destello") && desde < 0.6) {
            Lapiz.conAlfa(g2, 1 - desde / 0.6, () -> {
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, w, h);
            });
        }
        // Al cambiar de escena, aparece desde el negro
        double aparece = (t - cambioEscena) / 0.5;
        if (aparece < 1) {
            Lapiz.conAlfa(g2, 1 - aparece, () -> {
                g2.setColor(Tema.JUEGO_BORDE);
                g2.fillRect(0, 0, w, h);
            });
        }
        cuadro(g2, l, w, h, t);
    }

    private void personaje(Graphics2D g2, String dibujo, String gesto, double cx, int piso, int disponible, double escala,
            double entro, Linea l, double t, int lado) {
        if (dibujo.isEmpty()) {
            return;
        }
        boolean habla = dibujo.equals(l.dibujo());
        double u = Lapiz.suave((t - entro) / 0.35);
        int alto = Personajes.alto(dibujo, gesto, escala, disponible);
        double x = cx + lado * (1 - u) * 120;
        double salto = habla ? -4 * Math.abs(Math.sin(Math.min(1, (t - inicioLinea) / 0.3) * Math.PI)) : 0;
        boolean callado = !habla && !l.dibujo().isEmpty(); // habla otro: este se ve apagado
        Lapiz.conAlfa(g2, u, () -> Personajes.dibujar(g2, dibujo, gesto, x, piso + salto, alto,
                habla && !escrito() && !completa, t, callado ? 0.4 : 0));
    }

    private void cuadro(Graphics2D g2, Linea l, int w, int h, double t) {
        int alto = altoCuadro();
        int margen = Math.max(16, w / 40);
        int x = margen;
        int y = h - alto - margen / 2;
        int ancho = w - 2 * margen;
        if (!Sprites.marco(g2, "juego/dialogo", x, y, ancho, alto)) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x - 3, y - 3, ancho + 6, alto + 6, 26, 26));
            g2.setColor(Tema.DIALOGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x, y, ancho, alto, 22, 22));
            g2.setColor(Tema.DIALOGO_FONDO);
            g2.fill(new RoundRectangle2D.Double(x + 5, y + 5, ancho - 10, alto - 10, 16, 16));
        }
        boolean narrador = l.quien().isEmpty();
        if (!narrador) {
            g2.setFont(Tema.JUEGO_BOTON);
            FontMetrics fm = g2.getFontMetrics();
            int an = fm.stringWidth(l.quien()) + 40;
            int nx = x + 24;
            int ny = y - 20;
            if (!Sprites.marco(g2, "juego/nombre", nx, ny, an, 38)) {
                g2.setColor(Tema.JUEGO_BORDE);
                g2.fill(new RoundRectangle2D.Double(nx - 2, ny - 2, an + 4, 42, 20, 20));
                g2.setColor(colorDe(l.dibujo()));
                g2.fill(new RoundRectangle2D.Double(nx, ny, an, 38, 18, 18));
            }
            g2.setColor(Tema.JUEGO_TEXTO);
            Lapiz.centrado(g2, l.quien(), nx + an / 2.0, ny + 19);
        }
        g2.setFont(narrador ? Tema.JUEGO_DIALOGO.deriveFont(java.awt.Font.ITALIC) : Tema.JUEGO_DIALOGO);
        FontMetrics fm = g2.getFontMetrics();
        int letras = completa ? l.texto().length()
                : (int) Math.min(l.texto().length(), Math.max(0, (t - inicioLinea) * LETRAS_POR_SEGUNDO));
        Arreglo<String> renglones = Lapiz.partir(fm, l.texto(), ancho - 2 * RELLENO);
        int altoRenglon = fm.getHeight() + 3;
        int ty = y + (narrador ? (alto - renglones.longitud() * altoRenglon) / 2 : 34) + fm.getAscent();
        g2.setColor(Tema.DIALOGO_TEXTO);
        int faltan = letras;
        for (int k = 0; k < renglones.longitud() && faltan > 0; k++) {
            String r = renglones.obtener(k);
            String visto = r.substring(0, Math.min(r.length(), faltan));
            float rx = narrador ? (float) (x + (ancho - fm.stringWidth(r)) / 2.0) : x + RELLENO;
            g2.drawString(visto, rx, ty + k * altoRenglon);
            faltan -= r.length() + 1;
        }
        if (letras >= l.texto().length()) {
            // La flechita que salta: ya se puede seguir
            double fx = x + ancho - 40;
            double fy = y + alto - 32 + 3 * Math.sin(t * 6);
            Path2D flecha = new Path2D.Double();
            flecha.moveTo(fx, fy);
            flecha.lineTo(fx + 18, fy);
            flecha.lineTo(fx + 9, fy + 11);
            flecha.closePath();
            g2.setColor(Tema.ACENTO);
            g2.fill(flecha);
        }
    }

    /** El letrero del noticiero: una franja que entra desde la izquierda, con el titular en uno o dos renglones. */
    private void titular(Graphics2D g2, int w, int h, double t) {
        double entra = Lapiz.suave((t - inicioTitular) / 0.45);
        int x = Math.max(16, w / 40);
        int ancho = (int) (w * 0.56) - x;
        g2.setFont(Tema.JUEGO_BOTON);
        FontMetrics fm = g2.getFontMetrics();
        Arreglo<String> renglones = Lapiz.partir(fm, titular, ancho - 48);
        int alto = renglones.longitud() * (fm.getHeight() + 2) + 20;
        int y = h - altoCuadro() - Math.max(16, w / 40) / 2 - 34 - alto;
        Shape recorte = g2.getClip();
        g2.clipRect(x - 4, y - 34, (int) ((ancho + 8) * entra), alto + 40);
        if (!Sprites.marco(g2, "juego/titular", x, y, ancho, alto)) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x - 2, y - 2, ancho + 4, alto + 4, 8, 8));
            g2.setColor(Tema.PANEL);
            g2.fill(new RoundRectangle2D.Double(x, y, ancho, alto, 6, 6));
            g2.setColor(Tema.PELIGRO);
            g2.fill(new RoundRectangle2D.Double(x, y, 10, alto, 6, 6));
        }
        g2.setFont(Tema.NEGRITA);
        int an = g2.getFontMetrics().stringWidth("NOTICIAS") + 28;
        g2.setColor(Tema.PELIGRO);
        g2.fill(new RoundRectangle2D.Double(x, y - 28, an, 28, 6, 6));
        g2.setColor(Tema.TEXTO_SOBRE_COLOR);
        Lapiz.centrado(g2, "NOTICIAS", x + an / 2.0, y - 14);
        g2.setFont(Tema.JUEGO_BOTON);
        g2.setColor(Sprites.esOscuro("juego/titular") ? Tema.TEXTO_SOBRE_COLOR : Tema.TEXTO);
        for (int k = 0; k < renglones.longitud(); k++) {
            g2.drawString(renglones.obtener(k), x + 26, y + 10 + fm.getAscent() + k * (fm.getHeight() + 2));
        }
        g2.setClip(recorte);
    }

    /** El color del letrero con el nombre de cada personaje. */
    static Color colorDe(String dibujo) {
        return switch (dibujo) {
            case "millonario" -> Tema.PUESTO_INDICE;
            case "jugador" -> Tema.PUESTO_RUTAS;
            case "tecnico" -> Tema.PUESTO_HECHO;
            case "dian" -> Tema.ESPECIAL_DIAN;
            case "presentadora" -> Tema.PELIGRO;
            default -> Tema.PUESTO_PISTA;
        };
    }

    /** Zetas que suben y se van borrando. */
    private static void zetas(Graphics2D g2, double x, double y, double t) {
        for (int k = 0; k < 4; k++) {
            double u = (t / 2.4 + k * 0.25) % 1;
            if (t / 2.4 + k * 0.25 < 1 && k > t * 2) {
                continue;
            }
            g2.setFont(Tema.JUEGO_TITULO.deriveFont((float) (18 + 34 * u)));
            double zx = x + 40 + 70 * u + 14 * Math.sin(u * 7 + k);
            double zy = y - 150 * u;
            Lapiz.conAlfa(g2, Math.min(1, 3 * u) * (1 - u), () -> Lapiz.conBorde(g2, "Z", zx, zy, Color.WHITE, Tema.JUEGO_BORDE, 2));
        }
    }

    /** Un celular que vibra (o, al colgar, se apaga). */
    private static void celular(Graphics2D g2, double cx, double cy, double t, boolean colgando) {
        double aparece = Lapiz.rebote(Math.min(1, t / 0.4));
        double alfa = colgando ? 1 - t : 1;
        double vibra = colgando ? 0 : (t % 1.2 < 0.5 ? Math.sin(t * 70) * 0.1 : 0);
        java.awt.geom.AffineTransform antes = g2.getTransform();
        Lapiz.conAlfa(g2, alfa, () -> {
            g2.translate(cx, cy);
            g2.scale(colgando ? 1 : aparece, colgando ? 1 : aparece);
            if (!colgando) {
                for (int k = 0; k < 3; k++) {
                    double u = (t / 1.2 + k / 3.0) % 1;
                    Lapiz.conAlfa(g2, 0.5 * (1 - u), () -> {
                        g2.setColor(Color.WHITE);
                        g2.setStroke(new java.awt.BasicStroke(4f));
                        double r = 60 + 80 * u;
                        g2.draw(new Ellipse2D.Double(-r, -r, 2 * r, 2 * r));
                    });
                }
            }
            g2.rotate(vibra);
            if (!Sprites.centrado(g2, "juego/icono_celular", 0, 0, 120, 120)) {
                g2.setColor(Tema.JUEGO_BORDE);
                g2.fill(new RoundRectangle2D.Double(-40, -70, 80, 140, 22, 22));
                g2.setColor(colgando ? Tema.JUEGO_FONDO : Tema.PUESTO_HECHO);
                g2.fill(new RoundRectangle2D.Double(-34, -58, 68, 108, 8, 8));
                g2.setColor(Tema.JUEGO_TEXTO);
                g2.setFont(Tema.NEGRITA);
                Lapiz.centrado(g2, colgando ? "fin" : "Máximo", 0, -26);
                g2.setColor(colgando ? Tema.PELIGRO : Color.WHITE);
                g2.fill(new Ellipse2D.Double(-16, 8, 32, 32));
            }
        });
        g2.setTransform(antes);
    }
}
