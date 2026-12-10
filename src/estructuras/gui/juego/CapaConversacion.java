package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.Guion;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.function.IntConsumer;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

/**
 * Alguien habla encima del puesto y se le responde: la llamada de Atigrardo con
 * sus encargos y las preguntas de la DIAN. Muestra a quien habla de cuerpo
 * entero, lo que dice (se escribe solo) y un botón por cada respuesta posible.
 * Mientras se ve, el puesto va en pausa.
 */
final class CapaConversacion extends Animada {

    private static final double LETRAS_POR_SEGUNDO = 55;
    private static final int ALTO_BOTON = 46;
    private static final int ENTRE = 8;
    private static final int RELLENO = 24;

    private final PantallaJuego juego;
    private String nombre = "";
    private String dibujo = "";
    private String gesto = "";
    private String texto = "";
    private String nota = "";
    private boolean llamada;
    private int version;      // cuántas cosas se han dicho: así se sabe si después de responder sigue hablando
    private int respondida;   // a cuál de ellas ya se respondió
    private Arreglo<BotonJuego> botones = new Arreglo<>();
    private double entro;
    private double inicioTexto;

    CapaConversacion(PantallaJuego juego) {
        this.juego = juego;
        setOpaque(false);
        setVisible(false);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                tocar();
            }
        });
        for (int tecla : new int[] {KeyEvent.VK_SPACE, KeyEvent.VK_ENTER}) {
            getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(tecla, 0), "seguir");
        }
        getActionMap().put("seguir", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isVisible()) {
                    tocar();
                }
            }
        });
        for (int k = 0; k < 9; k++) { // con los números también se elige
            int cual = k;
            getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke((char) ('1' + k)), "opcion" + k);
            getActionMap().put("opcion" + k, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (isVisible() && cual < botones.longitud() && botones.obtener(cual).isVisible()) {
                        botones.obtener(cual).doClick();
                    }
                }
            });
        }
    }

    /**
     * Alguien dice algo y se puede responder.
     *
     * @param quien    quién es (con su dibujo y su gesto)
     * @param nota     algo pequeño al lado del nombre (por ejemplo, la sospecha), o ""
     * @param llamada  true si habla por teléfono
     * @param opciones las respuestas (al menos una)
     * @param alElegir qué hacer con la que se elija (el número, desde 0)
     */
    void mostrar(Guion.Linea quien, String nota, boolean llamada, Arreglo<String> opciones, IntConsumer alElegir) {
        version++;
        boolean nuevo = !isVisible() || !dibujo.equals(quien.dibujo());
        nombre = quien.quien();
        dibujo = quien.dibujo();
        gesto = quien.gesto();
        texto = quien.texto();
        this.nota = nota;
        this.llamada = llamada;
        for (int k = 0; k < botones.longitud(); k++) {
            remove(botones.obtener(k));
        }
        botones = new Arreglo<>();
        for (int k = 0; k < opciones.longitud(); k++) {
            BotonJuego b = new BotonJuego(opciones.longitud() == 1 ? opciones.obtener(k) : (k + 1) + ".  " + opciones.obtener(k),
                    opciones.longitud() == 1 ? Tema.PUESTO_HECHO : Tema.PUESTO_RUTAS);
            b.setFont(Tema.NEGRITA.deriveFont(16f));
            b.setToolTipText(opciones.obtener(k));
            int cual = k;
            int esta = version;
            b.addActionListener(e -> {
                if (version != esta || respondida == esta) {
                    return; // ya se respondió (un doble clic, por ejemplo)
                }
                respondida = esta;
                alElegir.accept(cual);
                if (version == esta) { // no siguió hablando: se va
                    setVisible(false);
                }
                juego.actualizarPausa();
            });
            b.setVisible(false); // sale cuando se termina de escribir
            botones.agregar(b);
            add(b);
        }
        if (nuevo) {
            reiniciarTiempo();
        }
        entro = nuevo ? segundos() : entro;
        inicioTexto = segundos();
        setVisible(true);
        doLayout();
        juego.actualizarPausa();
        repaint();
    }

    /** La quita de una vez, sin responder. */
    void cancelar() {
        setVisible(false);
    }

    /** Un clic o el espacio: termina de escribir o, si solo hay una respuesta, la da. */
    private void tocar() {
        if (!escrito()) {
            inicioTexto = -1000;
            avanzar();
        } else if (botones.longitud() == 1 && botones.obtener(0).isVisible()) {
            botones.obtener(0).doClick();
        }
    }

    private boolean escrito() {
        return (segundos() - inicioTexto) * LETRAS_POR_SEGUNDO >= texto.length();
    }

    @Override
    void avanzar() {
        if (escrito()) {
            for (int k = 0; k < botones.longitud(); k++) {
                botones.obtener(k).setVisible(true);
            }
        }
    }

    // --- Dónde va cada cosa ---

    private int altoCuadro() {
        return 128 + Math.max(1, botones.longitud()) * (ALTO_BOTON + ENTRE);
    }

    private int xCuadro() {
        return Math.max(20, getWidth() / 22);
    }

    private int yCuadro() {
        return getHeight() - altoCuadro() - 22;
    }

    private int anchoCuadro() {
        return getWidth() - 2 * xCuadro();
    }

    @Override
    public void doLayout() {
        int n = botones.longitud();
        int x = xCuadro() + RELLENO;
        int w = anchoCuadro() - 2 * RELLENO;
        for (int k = 0; k < n; k++) {
            BotonJuego b = botones.obtener(k);
            int an = n == 1 ? Math.min(w, b.getPreferredSize().width + 40) : w;
            b.setBounds(n == 1 ? x + w - an : x, yCuadro() + altoCuadro() - 16 - (n - k) * (ALTO_BOTON + ENTRE) + ENTRE, an, ALTO_BOTON);
        }
    }

    // --- Dibujo ---

    @Override
    void dibujar(Graphics2D g2, double t) {
        int w = getWidth();
        int h = getHeight();
        double u = Lapiz.suave((t - entro) / 0.35);
        Lapiz.conAlfa(g2, 0.62 * u, () -> {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fillRect(0, 0, w, h);
        });
        int x = xCuadro();
        int y = yCuadro();
        int ancho = anchoCuadro();
        int alto = altoCuadro();
        // Quien habla, de pie detrás del cuadro, con las piernas (o, si es de busto, la cintura) tapadas por el cuadro,
        // como en las novelas visuales; el jugador no se ve. Nunca más arriba que la cabecera: la caja y el ciclo se
        // siguen viendo. Así, aunque el cuadro sea alto (muchas respuestas), no queda diminuto
        boolean hablando = !escrito();
        if (Personajes.seVe(dibujo)) {
            boolean busto = Personajes.esBusto(dibujo);
            int techo = juego.altoCabecera() + 12;
            int piso = y + Math.min(alto / 2, busto ? 90 : 110);
            int disponible = Math.max(80, busto ? Math.min((int) (h * 0.66), piso - techo) : piso - techo);
            double escala = Personajes.escala(new String[] {dibujo}, disponible);
            int altoFigura = Personajes.alto(dibujo, gesto, escala, disponible);
            double vibra = llamada && t - entro < 0.7 ? 3 * Math.sin(t * 70) : 0;
            Lapiz.conAlfa(g2, u, () -> Personajes.dibujar(g2, dibujo, gesto, w * 0.5 + (1 - u) * 120 + vibra, piso, altoFigura,
                    hablando, t));
        }
        if (!Sprites.marco(g2, "juego/dialogo", x, y, ancho, alto)) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x - 3, y - 3, ancho + 6, alto + 6, 26, 26));
            g2.setColor(Tema.DIALOGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x, y, ancho, alto, 22, 22));
            g2.setColor(Tema.DIALOGO_FONDO);
            g2.fill(new RoundRectangle2D.Double(x + 5, y + 5, ancho - 10, alto - 10, 16, 16));
        }
        letrero(g2, nombre, x + 24, y - 20, PantallaDialogo.colorDe(dibujo));
        if (!nota.isEmpty()) {
            g2.setFont(Tema.JUEGO_BOTON);
            int an = g2.getFontMetrics().stringWidth(nota) + 40;
            letrero(g2, nota, x + ancho - 24 - an, y - 20, Tema.PELIGRO);
        }
        g2.setFont(Tema.JUEGO_DIALOGO);
        FontMetrics fm = g2.getFontMetrics();
        Arreglo<String> renglones = Lapiz.partir(fm, texto, ancho - 2 * RELLENO);
        int faltan = (int) Math.min(texto.length(), Math.max(0, (t - inicioTexto) * LETRAS_POR_SEGUNDO));
        int paso = fm.getHeight() + (renglones.longitud() > 3 ? -2 : 2);
        g2.setColor(Tema.DIALOGO_TEXTO);
        for (int k = 0; k < renglones.longitud() && faltan > 0; k++) {
            String r = renglones.obtener(k);
            g2.drawString(r.substring(0, Math.min(r.length(), faltan)), x + RELLENO, y + 26 + fm.getAscent() + k * paso);
            faltan -= r.length() + 1;
        }
    }

    /** Un letrero con borde, como el del nombre en los diálogos. */
    private static void letrero(Graphics2D g2, String texto, int x, int y, Color color) {
        g2.setFont(Tema.JUEGO_BOTON);
        int an = g2.getFontMetrics().stringWidth(texto) + 40;
        if (!Sprites.marco(g2, "juego/nombre", x, y, an, 38)) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x - 2, y - 2, an + 4, 42, 20, 20));
            g2.setColor(color);
            g2.fill(new RoundRectangle2D.Double(x, y, an, 38, 18, 18));
        }
        g2.setColor(Tema.JUEGO_TEXTO);
        Lapiz.centrado(g2, texto, x + an / 2.0, y + 19);
    }
}
