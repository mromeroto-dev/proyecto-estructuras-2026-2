package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.Copilotos;
import estructuras.simulacion.Copilotos.Copiloto;
import estructuras.simulacion.DialogosCopiloto.Momento;
import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

/**
 * Al empezar cada ciclo, la contratación del copiloto, como en los juegos
 * retro: su dibujo entra pixelado y se va aclarando, al lado van su nombre y
 * su habilidad, y abajo lo que dice al presentarse, que se escribe solo (con
 * un clic, con el espacio o con Enter se completa o se pasa al renglón
 * siguiente). Después del último renglón cae el sello de contratado y se
 * sigue con el botón.
 *
 * El dibujo es copiloto/«dibujo»_presentacion (de la cintura para arriba, con
 * el fondo transparente); si no está, va su retrato del vuelo en un marco. Lo
 * que dice sale de la sección [presentacion] de su archivo de líneas, y los
 * letreros, de [contratacion] en copilotos.txt (ver Copilotos.letrero).
 */
final class PantallaContratacion extends Animada {

    private static final double LETRAS_POR_SEGUNDO = 42;
    private static final double ENTRADA = 0.9;    // lo que tarda el dibujo en aclararse
    private static final int RELLENO = 26;
    private static final int ALTO_BOTON = 46;

    private final BotonJuego seguir = new BotonJuego("A volar →", Tema.PUESTO_HECHO);
    private final BotonJuego saltar = new BotonJuego("Saltar ≫", Tema.JUEGO_BARRA);
    private Runnable alSeguir = () -> { };
    private Copiloto copiloto;
    private String titulo = "";
    private String sello = "";
    private String etiqueta = "";
    private Arreglo<String> lineas = new Arreglo<>();
    private int actual;
    private double inicioLinea;
    private boolean completa;
    private double cuandoSello = -1;   // cuándo cayó el sello (-1 si todavía no)

    /** Crea la pantalla, sin ningún copiloto. */
    PantallaContratacion() {
        add(seguir);
        add(saltar);
        seguir.setVisible(false);
        seguir.setLate(true);
        seguir.addActionListener(e -> terminar());
        saltar.setFont(Tema.NEGRITA);
        saltar.addActionListener(e -> terminar());
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                tocar();
            }
        });
        for (int tecla : new int[] {KeyEvent.VK_SPACE, KeyEvent.VK_ENTER, KeyEvent.VK_RIGHT}) {
            getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(tecla, 0), "seguir");
        }
        getActionMap().put("seguir", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing()) {
                    tocar();
                }
            }
        });
    }

    /**
     * Muestra la contratación de un copiloto.
     *
     * @param copiloto  a quién se contrata
     * @param ciclo     el ciclo que empieza
     * @param copilotos de donde salen los letreros
     * @param alSeguir  qué hacer al terminar (o al saltarla)
     */
    void mostrar(Copiloto copiloto, int ciclo, Copilotos copilotos, Runnable alSeguir) {
        this.copiloto = copiloto;
        this.alSeguir = alSeguir;
        titulo = copilotos.letrero("titulo", ciclo);
        sello = copilotos.letrero("sello", ciclo);
        etiqueta = copilotos.letrero("habilidad", ciclo);
        seguir.setText(copilotos.letrero("seguir", ciclo));
        lineas = copiloto.dialogos().todas(Momento.PRESENTACION, "nombre", copiloto.nombre());
        actual = 0;
        completa = false;
        cuandoSello = -1;
        inicioLinea = ENTRADA * 0.6;
        seguir.setVisible(false);
        reiniciarTiempo();
        revalidate();
        repaint();
    }

    private void terminar() {
        Runnable despues = alSeguir;
        alSeguir = () -> { };
        despues.run();
    }

    /** Un clic: completa el renglón, pasa al siguiente o, después del último, pone el sello (y luego sigue). */
    private void tocar() {
        if (copiloto == null) {
            return;
        }
        double t = segundos();
        if (cuandoSello >= 0) {
            if (t - cuandoSello > 0.5) {
                terminar();
            }
        } else if (lineas.esVacio() || (actual == lineas.longitud() - 1 && (completa || escrito(t)))) {
            ponerSello(t);
        } else if (!completa && !escrito(t)) {
            completa = true;
        } else {
            actual++;
            completa = false;
            inicioLinea = t;
        }
    }

    private boolean escrito(double t) {
        return lineas.esVacio() || (t - inicioLinea) * LETRAS_POR_SEGUNDO >= lineas.obtener(actual).length();
    }

    private void ponerSello(double t) {
        cuandoSello = t;
        completa = true;
        seguir.setVisible(true);
        doLayout();
    }

    @Override
    void avanzar() {
        // Si no dice nada al presentarse, el sello cae solo cuando el dibujo ya se aclaró
        if (copiloto != null && lineas.esVacio() && cuandoSello < 0 && segundos() > ENTRADA + 0.4) {
            ponerSello(segundos());
        }
    }

    // --- Dónde va cada cosa ---

    private int margen() {
        return Math.max(16, getWidth() / 40);
    }

    private int altoCuadro() {
        return Math.max(130, (int) (getHeight() * 0.22));
    }

    private int yCuadro() {
        return getHeight() - altoCuadro() - margen() / 2;
    }

    @Override
    public void doLayout() {
        int ancho = saltar.getPreferredSize().width;
        saltar.setBounds(getWidth() - ancho - 20, 18, ancho, saltar.getPreferredSize().height);
        int an = seguir.getPreferredSize().width + 40;
        seguir.setBounds(getWidth() - margen() - RELLENO - an, yCuadro() + altoCuadro() - 18 - ALTO_BOTON, an, ALTO_BOTON);
    }

    // --- Dibujo ---

    @Override
    void dibujar(Graphics2D g2, double t) {
        int w = getWidth();
        int h = getHeight();
        fondo(g2, w, h, t);
        if (copiloto == null) {
            return;
        }
        AffineTransform antes = g2.getTransform();
        double golpe = cuandoSello < 0 ? 1 : (t - cuandoSello) / 0.3;
        if (golpe >= 0.45 && golpe < 1) {
            double fuerza = 7 * (1 - golpe);   // el sello sacude la pantalla al caer
            g2.translate(fuerza * Math.sin(t * 70), fuerza * Math.cos(t * 53));
        }
        double entra = Lapiz.rebote(Math.min(1, t / 0.5));
        g2.setFont(Tema.JUEGO_SUBTITULO.deriveFont((float) (Tema.JUEGO_SUBTITULO.getSize2D() * Math.max(0.2, entra))));
        Lapiz.conBordeCentrado(g2, titulo.toUpperCase(), w / 2.0, h * 0.075, Tema.JUEGO_ORO, Tema.JUEGO_BORDE, 4);

        int margen = margen();
        int yCuadro = yCuadro();
        retrato(g2, w * 0.27, yCuadro + altoCuadro() * 0.45, h, t);
        int xFicha = (int) (w * 0.5);
        ficha(g2, xFicha, (int) (h * 0.16), w - margen - xFicha, t);
        cuadro(g2, margen, yCuadro, w - 2 * margen, altoCuadro(), t);
        if (cuandoSello >= 0) {
            sello(g2, xFicha + (w - margen - xFicha) * 0.62, yCuadro - h * 0.13, t - cuandoSello);
        }
        g2.setTransform(antes);
        rayas(g2, w, h);
    }

    /** Si no hay escena «contratacion», un fondo de franjas que se mueven, como en las pantallas de elegir personaje. */
    private static void fondo(Graphics2D g2, int w, int h, double t) {
        if (Sprites.fondo(g2, "escenas/contratacion", 0, 0, w, h)) {
            return;
        }
        g2.setColor(Tema.JUEGO_FONDO);
        g2.fillRect(0, 0, w, h);
        int ancho = 46;
        double corre = (t * 24) % (2 * ancho);
        Lapiz.conAlfa(g2, 0.45, () -> {
            g2.setColor(Tema.JUEGO_BARRA);
            for (double x = -h - 2 * ancho + corre; x < w; x += 2 * ancho) {
                Path2D franja = new Path2D.Double();
                franja.moveTo(x, h);
                franja.lineTo(x + ancho, h);
                franja.lineTo(x + ancho + h, 0);
                franja.lineTo(x + h, 0);
                franja.closePath();
                g2.fill(franja);
            }
        });
    }

    /** Las rayas de un monitor viejo, encima de todo. */
    private static void rayas(Graphics2D g2, int w, int h) {
        Lapiz.conAlfa(g2, 0.09, () -> {
            g2.setColor(Tema.JUEGO_BORDE);
            for (int y = 0; y < h; y += 3) {
                g2.fillRect(0, y, w, 1);
            }
        });
    }

    /** El copiloto: sube desde abajo, pixelado, y se va aclarando. Se apoya detrás del cuadro de diálogo. */
    private void retrato(Graphics2D g2, double cx, double piso, int h, double t) {
        BufferedImage img = Sprites.real("copiloto/" + copiloto.dibujo() + "_presentacion");
        boolean busto = img != null;
        if (!busto) {
            img = Sprites.real("copiloto/" + copiloto.dibujo());
        }
        double u = Lapiz.entre0y1(t / ENTRADA);
        double sube = (1 - Lapiz.suave(u)) * 70;
        double objetivo = h * (busto ? 0.7 : 0.48);
        // La luz de atrás
        Lapiz.conAlfa(g2, 0.5 * u, () -> {
            g2.setColor(Lapiz.aclarar(Tema.JUEGO_BARRA, 0.12));
            g2.fill(new Ellipse2D.Double(cx - objetivo * 0.55, piso - objetivo * 0.95, objetivo * 1.1, objetivo * 1.1));
        });
        if (img == null) {
            silueta(g2, cx, piso + sube, objetivo * 0.8, u);
            return;
        }
        double escala = Math.max(1, Math.floor(objetivo / img.getHeight()));
        if (img.getHeight() * escala > objetivo * 1.25) {
            // Un dibujo muy grande (que no es de píxeles agrandados) se achica al alto con que se ve uno de 200 × 200,
            // para que todos los copilotos se vean del mismo tamaño
            escala = Math.max(1, Math.floor(objetivo / 200)) * 200 / img.getHeight();
        }
        int an = (int) Math.round(img.getWidth() * escala);
        int al = (int) Math.round(img.getHeight() * escala);
        int x = (int) Math.round(cx - an / 2.0);
        int y = (int) Math.round((busto ? piso - al : piso - al - 30) + sube);
        // Los cuadros del pixelado, más grandes si el dibujo es más grande (para que se vean igual en pantalla)
        int bloque = (int) Math.round(12 * (1 - u) * Math.max(1, img.getHeight() / 200.0));
        BufferedImage pintar = bloque <= 1 ? img : pixelar(img, bloque);
        if (!busto) {
            // El retrato del vuelo, en un marco
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x - 10, y - 10, an + 20, al + 20, 18, 18));
            g2.setColor(Tema.JUEGO_ORO);
            g2.fill(new RoundRectangle2D.Double(x - 6, y - 6, an + 12, al + 12, 14, 14));
        }
        Object antes = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, escala >= 1 && bloque <= 1
                ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if (bloque > 1) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        }
        BufferedImage dibujo = pintar;
        Lapiz.conAlfa(g2, Math.min(1, 0.3 + u), () -> g2.drawImage(dibujo, x, y, an, al, null));
        if (antes != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, antes);
        }
    }

    /** La imagen en cuadros de bloque × bloque píxeles (más pequeña: se agranda sin suavizar). */
    private static BufferedImage pixelar(BufferedImage img, int bloque) {
        int w = Math.max(1, img.getWidth() / bloque);
        int h = Math.max(1, img.getHeight() / bloque);
        BufferedImage chica = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                chica.setRGB(x, y, img.getRGB(Math.min(img.getWidth() - 1, x * bloque + bloque / 2),
                        Math.min(img.getHeight() - 1, y * bloque + bloque / 2)));
            }
        }
        return chica;
    }

    /** Mientras no haya dibujo: una silueta con un signo de interrogación. */
    private static void silueta(Graphics2D g2, double cx, double piso, double alto, double u) {
        Lapiz.conAlfa(g2, u, () -> {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(cx - alto * 0.36, piso - alto * 0.45, alto * 0.72, alto * 0.6, alto * 0.3, alto * 0.3));
            g2.fill(new Ellipse2D.Double(cx - alto * 0.18, piso - alto * 0.85, alto * 0.36, alto * 0.4));
            g2.setFont(Tema.JUEGO_TITULO);
            g2.setColor(Tema.JUEGO_TEXTO_SUAVE);
            Lapiz.centrado(g2, "?", cx, piso - alto * 0.65);
        });
    }

    /** Su nombre y la tarjeta de su habilidad, que entran desde la derecha. */
    private void ficha(Graphics2D g2, int x, int y, int ancho, double t) {
        double u = Lapiz.suave((t - 0.35) / 0.5);
        int dx = x + (int) Math.round((1 - u) * 90);
        Lapiz.conAlfa(g2, u, () -> {
            // El nombre: si no cabe, la letra se achica
            Font letra = Tema.JUEGO_TITULO;
            while (g2.getFontMetrics(letra).stringWidth(copiloto.nombre()) > ancho && letra.getSize2D() > 22) {
                letra = letra.deriveFont(letra.getSize2D() - 2);
            }
            g2.setFont(letra);
            FontMetrics fm = g2.getFontMetrics();
            Lapiz.conBorde(g2, copiloto.nombre(), dx, y + fm.getAscent(), Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 4);
            // La tarjeta de la habilidad
            int yTarjeta = y + fm.getHeight() + 16;
            g2.setFont(Tema.JUEGO_DIALOGO);
            FontMetrics fd = g2.getFontMetrics();
            Arreglo<String> renglones = Lapiz.partir(fd, copiloto.queHace(), ancho - 2 * 22);
            g2.setFont(Tema.JUEGO_SUBTITULO);
            FontMetrics fs = g2.getFontMetrics();
            int alto = 18 + 18 + fs.getHeight() + 6 + renglones.longitud() * (fd.getHeight() + 2) + 14;
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(dx - 3, yTarjeta - 3, ancho + 6, alto + 6, 22, 22));
            g2.setColor(Tema.JUEGO_BARRA);
            g2.fill(new RoundRectangle2D.Double(dx, yTarjeta, ancho, alto, 18, 18));
            Stroke trazo = g2.getStroke();
            g2.setStroke(new BasicStroke(3f));
            g2.setColor(Tema.JUEGO_ORO);
            g2.draw(new RoundRectangle2D.Double(dx + 6, yTarjeta + 6, ancho - 12, alto - 12, 14, 14));
            g2.setStroke(trazo);
            g2.setFont(Tema.NEGRITA);
            g2.setColor(Tema.JUEGO_TEXTO_SUAVE);
            g2.drawString(etiqueta.toUpperCase(), dx + 22, yTarjeta + 18 + g2.getFontMetrics().getAscent() - 4);
            g2.setFont(Tema.JUEGO_SUBTITULO);
            g2.setColor(Tema.JUEGO_ORO);
            int yPoder = yTarjeta + 36;
            g2.drawString(copiloto.poder(), dx + 22, yPoder + fs.getAscent());
            g2.setFont(Tema.JUEGO_DIALOGO);
            g2.setColor(Tema.JUEGO_TEXTO);
            int yTexto = yPoder + fs.getHeight() + 6;
            for (int k = 0; k < renglones.longitud(); k++) {
                g2.drawString(renglones.obtener(k), dx + 22, yTexto + fd.getAscent() + k * (fd.getHeight() + 2));
            }
        });
    }

    /** El cuadro de diálogo, con su nombre y lo que dice escribiéndose. */
    private void cuadro(Graphics2D g2, int x, int y, int ancho, int alto, double t) {
        if (!Sprites.marco(g2, "juego/dialogo", x, y, ancho, alto)) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x - 3, y - 3, ancho + 6, alto + 6, 26, 26));
            g2.setColor(Tema.DIALOGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x, y, ancho, alto, 22, 22));
            g2.setColor(Tema.DIALOGO_FONDO);
            g2.fill(new RoundRectangle2D.Double(x + 5, y + 5, ancho - 10, alto - 10, 16, 16));
        }
        // El letrero con el nombre
        g2.setFont(Tema.JUEGO_BOTON);
        int an = g2.getFontMetrics().stringWidth(copiloto.nombre()) + 40;
        int nx = x + 24;
        int ny = y - 20;
        if (!Sprites.marco(g2, "juego/nombre", nx, ny, an, 38)) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(nx - 2, ny - 2, an + 4, 42, 20, 20));
            g2.setColor(PantallaDialogo.colorDe("copiloto"));
            g2.fill(new RoundRectangle2D.Double(nx, ny, an, 38, 18, 18));
        }
        g2.setColor(Tema.JUEGO_TEXTO);
        Lapiz.centrado(g2, copiloto.nombre(), nx + an / 2.0, ny + 19);
        if (lineas.esVacio() || t < inicioLinea) {
            return;
        }
        String texto = lineas.obtener(actual);
        g2.setFont(Tema.JUEGO_DIALOGO);
        FontMetrics fm = g2.getFontMetrics();
        int letras = completa ? texto.length() : (int) Math.min(texto.length(), Math.max(0, (t - inicioLinea) * LETRAS_POR_SEGUNDO));
        int derecha = cuandoSello >= 0 ? seguir.getWidth() + 30 : 0;
        Arreglo<String> renglones = Lapiz.partir(fm, texto, ancho - 2 * RELLENO - derecha);
        int altoRenglon = fm.getHeight() + 3;
        g2.setColor(Tema.DIALOGO_TEXTO);
        int faltan = letras;
        for (int k = 0; k < renglones.longitud() && faltan > 0; k++) {
            String r = renglones.obtener(k);
            g2.drawString(r.substring(0, Math.min(r.length(), faltan)), x + RELLENO, y + 34 + fm.getAscent() + k * altoRenglon);
            faltan -= r.length() + 1;
        }
        if (letras >= texto.length() && cuandoSello < 0) {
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

    /** El sello de contratado: cae grande y se asienta, torcido. */
    private void sello(Graphics2D g2, double cx, double cy, double desde) {
        double u = Lapiz.entre0y1(desde / 0.3);
        double tam = 1 + 1.6 * (1 - u) * (1 - u);
        AffineTransform antes = g2.getTransform();
        g2.translate(cx, cy);
        g2.rotate(-0.16);
        g2.scale(tam, tam);
        if (!Sprites.centrado(g2, "juego/sello_contratado", 0, 0, 260, 110)) {
            g2.setFont(Tema.JUEGO_SUBTITULO.deriveFont(Tema.JUEGO_SUBTITULO.getSize2D() * 1.3f));
            FontMetrics fm = g2.getFontMetrics();
            int an = fm.stringWidth(sello.toUpperCase()) + 44;
            int al = fm.getHeight() + 22;
            Lapiz.conAlfa(g2, Math.min(1, 0.3 + u), () -> {
                Stroke trazo = g2.getStroke();
                g2.setStroke(new BasicStroke(6f));
                g2.setColor(Tema.PELIGRO);
                g2.draw(new RoundRectangle2D.Double(-an / 2.0, -al / 2.0, an, al, 16, 16));
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new RoundRectangle2D.Double(-an / 2.0 + 8, -al / 2.0 + 8, an - 16, al - 16, 10, 10));
                g2.setStroke(trazo);
                Lapiz.conBordeCentrado(g2, sello.toUpperCase(), 0, 0, Tema.PELIGRO, Tema.JUEGO_TEXTO, 2);
            });
        }
        g2.setTransform(antes);
    }
}
