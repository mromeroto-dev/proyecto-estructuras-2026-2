package estructuras.gui.juego;

import estructuras.gui.Dinero;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Partida;
import estructuras.simulacion.Partidas;
import estructuras.simulacion.Partidas.Casilla;
import estructuras.simulacion.Simulador;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JTextField;
import javax.swing.KeyStroke;

/**
 * El menú inicial del juego: el título, las tres casillas de guardado y, abajo,
 * los logros, los créditos, la consola y salir. Una casilla vacía pide el nombre del
 * jugador y empieza una partida; una ocupada la retoma (o, si ya terminó,
 * muestra su final) y se puede borrar con la caneca, que pide confirmación.
 *
 * Si hay animación de título (animaciones/menu), al abrir el juego se ve sola,
 * a toda la pantalla, hasta el primer clic (o Enter, o espacio); después sigue
 * pasando, oscurecida, detrás de las casillas, y ocupa el lugar del fondo y del
 * título de siempre (la animación trae el suyo).
 */
final class PantallaMenu extends Animada {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int ANCHO_CASILLA = 300;
    private static final int ALTO_CASILLA = 212;
    /** La animación de título (ver Sprites.animacion). */
    private static final String ANIMACION = "animaciones/menu";
    /** Cuánto se oscurece la animación detrás de las casillas (0 nada, 1 del todo). */
    private static final double VELO = 0.55;
    /** En cuántos segundos entra el velo al salir de la pantalla de título. */
    private static final double ENTRA_EL_VELO = 0.4;

    private final Partidas partidas;
    private final Consumer<Partida> alJugar;
    private final TarjetaCasilla[] casillas = new TarjetaCasilla[Partidas.CASILLAS];
    private final BotonJuego logros = new BotonJuego("Logros", Tema.PUESTO_ABORDAJE);
    private final BotonJuego creditos = new BotonJuego("Créditos", Tema.PUESTO_INDICE);
    private final BotonJuego consola = new BotonJuego("Consola", Tema.PUESTO_RUTAS);
    private final BotonJuego salir = new BotonJuego("Salir", Tema.PUESTO_BLOQUEADO);
    private final Aviso aviso = new Aviso();
    private boolean enTitulo = true;     // todavía no se ha pasado de la pantalla de título
    private double salioDelTitulo;       // el segundo (de la animación) en que se pasó

    /**
     * Crea el menú.
     *
     * @param partidas   las casillas de guardado
     * @param alJugar    qué hacer con la partida que se elige (nueva o guardada)
     * @param alCreditos qué hacer al pulsar «Créditos»
     * @param alLogros   qué hacer al pulsar «Logros»
     * @param alConsola  qué hacer al pulsar «Consola»
     * @param alSalir    qué hacer al pulsar «Salir»
     */
    public PantallaMenu(Partidas partidas, Consumer<Partida> alJugar, Runnable alCreditos, Runnable alLogros, Runnable alConsola,
            Runnable alSalir) {
        this.partidas = partidas;
        this.alJugar = alJugar;
        add(aviso);
        for (int c = 0; c < casillas.length; c++) {
            casillas[c] = new TarjetaCasilla(c + 1);
            add(casillas[c]);
        }
        logros.addActionListener(e -> alLogros.run());
        logros.setToolTipText("Los logros, los finales y los aviones desbloqueados");
        add(logros);
        creditos.addActionListener(e -> alCreditos.run());
        consola.addActionListener(e -> alConsola.run());
        salir.addActionListener(e -> alSalir.run());
        creditos.setToolTipText("Quiénes hicieron el juego");
        consola.setToolTipText("Cada módulo por su cuenta, con todos sus controles, y la configuración");
        add(creditos);
        add(consola);
        add(salir);
        // En la pantalla de título, un clic, Enter o espacio la pasan (después ya no hacen nada aquí)
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                salirDelTitulo();
            }
        });
        AbstractAction pasar = new AbstractAction() {
            @Override
            public boolean isEnabled() {
                return enTitulo(); // desactivada, la tecla le queda a quien la necesite
            }

            @Override
            public void actionPerformed(ActionEvent e) {
                salirDelTitulo();
            }
        };
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "pasar");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "pasar");
        getActionMap().put("pasar", pasar);
        refrescar();
        mostrarMenu(!enTitulo());
    }

    /** Indica si se está en la pantalla de título: no se ha pasado y hay animación. */
    private boolean enTitulo() {
        return enTitulo && Sprites.hay(ANIMACION);
    }

    /** Pasa de la pantalla de título al menú (si se estaba en ella). */
    private void salirDelTitulo() {
        if (enTitulo()) {
            enTitulo = false;
            salioDelTitulo = segundos();
            mostrarMenu(true);
            repaint();
        }
    }

    /** Muestra u oculta las casillas y los botones de abajo. */
    private void mostrarMenu(boolean ver) {
        for (TarjetaCasilla c : casillas) {
            c.setVisible(ver);
        }
        for (BotonJuego b : new BotonJuego[] {logros, creditos, consola, salir}) {
            b.setVisible(ver);
        }
    }

    @Override
    void avanzar() {
        if (enTitulo && !Sprites.hay(ANIMACION)) {
            enTitulo = false; // sin animación (o en la apariencia clásica) no hay pantalla de título
        }
        if (casillas[0].isVisible() == enTitulo()) {
            mostrarMenu(!enTitulo());
        }
    }

    /** Vuelve a leer las casillas (después de jugar o de borrar). */
    public void refrescar() {
        for (TarjetaCasilla c : casillas) {
            c.leer();
        }
        aviso.cerrar();
        repaint();
    }

    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        aviso.setBounds(0, 0, w, h);
        int entre = Math.min(34, (w - 3 * ANCHO_CASILLA) / 4);
        int total = casillas.length * ANCHO_CASILLA + (casillas.length - 1) * entre;
        int y = (int) (h * 0.44);
        for (int c = 0; c < casillas.length; c++) {
            casillas[c].setBounds((w - total) / 2 + c * (ANCHO_CASILLA + entre), y, ANCHO_CASILLA, ALTO_CASILLA);
        }
        int bw = 190;
        int bh = creditos.getPreferredSize().height + 6;
        int yb = Math.min(h - bh - 28, y + ALTO_CASILLA + Math.max(26, (h - y - ALTO_CASILLA - bh) / 2));
        BotonJuego[] abajo = {logros, creditos, consola, salir};
        for (int k = 0; k < abajo.length; k++) {
            abajo[k].setBounds(w / 2 - (abajo.length * bw + (abajo.length - 1) * 20) / 2 + k * (bw + 20), yb, bw, bh);
        }
    }

    @Override
    void dibujar(Graphics2D g2, double t) {
        int w = getWidth();
        int h = getHeight();
        // La animación de título, si la hay, recortada solo por abajo (el título va arriba)
        if (Sprites.animacion(g2, ANIMACION, 0, 0, w, h, t, 0)) {
            if (enTitulo()) {
                g2.setFont(Tema.JUEGO_SUBTITULO.deriveFont(26f));
                Lapiz.conAlfa(g2, 0.7 + 0.3 * Math.sin(t * 3), () -> Lapiz.conBordeCentrado(g2,
                        "Haz clic o pulsa Enter para empezar", w / 2.0, h - 52, Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 4));
                return;
            }
            double velo = VELO * Math.min(1, Math.max(0, (t - salioDelTitulo) / ENTRA_EL_VELO));
            Lapiz.conAlfa(g2, velo, () -> {
                g2.setColor(Tema.JUEGO_BORDE);
                g2.fillRect(0, 0, w, h);
            });
            g2.setFont(Tema.JUEGO_BOTON);
            Lapiz.conBordeCentrado(g2, "Elige una casilla", w / 2.0, h * 0.44 - 26, Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 3);
            return;
        }
        Escenarios.dibujar(g2, "menu", w, h, t);
        double cy = h * 0.2 + 5 * Math.sin(t * 1.3);
        if (!Sprites.centrado(g2, "juego/titulo", w / 2.0, cy, 480, 160)) {
            g2.setFont(Tema.JUEGO_TITULO.deriveFont(Math.min(72f, w / 17f)));
            Lapiz.conBordeCentrado(g2, Simulador.AEROLINEA, w / 2.0, cy, Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 6);
            g2.setFont(Tema.JUEGO_SUBTITULO.deriveFont(22f));
            Lapiz.conBordeCentrado(g2, "Cinco ciclos, una aerolínea y muchas estructuras de datos", w / 2.0, cy + 64,
                    Tema.JUEGO_ORO, Tema.JUEGO_BORDE, 4);
        }
        g2.setFont(Tema.JUEGO_BOTON);
        Lapiz.conBordeCentrado(g2, "Elige una casilla", w / 2.0, h * 0.44 - 26, Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 3);
    }

    // --- Elegir una casilla ---

    private void elegir(int casilla) {
        Partida p = partidas.abrir(casilla);
        if (p != null) {
            alJugar.accept(p);
        } else {
            aviso.pedirNombre(casilla);
        }
    }

    /** Una casilla de guardado. */
    private final class TarjetaCasilla extends JComponent {

        private final int numero;
        private Casilla datos;   // null si está vacía
        private boolean encima;
        private boolean enLaCaneca;

        TarjetaCasilla(int numero) {
            this.numero = numero;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("");
            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    encima = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    encima = false;
                    enLaCaneca = false;
                    repaint();
                }

                @Override
                public void mouseMoved(MouseEvent e) {
                    enLaCaneca = caneca(e);
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    if (caneca(e)) {
                        aviso.pedirBorrar(numero, datos.jugador());
                    } else {
                        elegir(numero);
                    }
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        void leer() {
            datos = partidas.ver(numero);
            repaint();
        }

        private boolean caneca(MouseEvent e) {
            return datos != null && e.getX() > getWidth() - 48 && e.getY() < 48;
        }

        @Override
        public String getToolTipText(MouseEvent e) {
            return datos == null ? "Empezar una partida nueva" : caneca(e) ? "Borrar esta partida"
                    : datos.terminada() ? "Ver el final" : "Continuar la partida";
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.configurar(g2);
            int w = getWidth();
            int h = getHeight();
            int sube = encima && !enLaCaneca ? 0 : 4;
            Color color = datos == null ? Tema.JUEGO_BARRA : datos.terminada() ? Tema.PUESTO_HECHO : Tema.PUESTO_RUTAS;
            // Con el sprite no hay franja de color arriba: si es claro, el título va oscuro
            boolean conSprite = Sprites.marco(g2, "juego/casilla", 0, sube, w, h - 4);
            boolean claro = conSprite && !Sprites.esOscuro("juego/casilla");
            if (!conSprite) {
                g2.setColor(Tema.JUEGO_BORDE);
                g2.fill(new RoundRectangle2D.Double(0, sube, w, h - 4, 26, 26));
                g2.setColor(encima ? Lapiz.aclarar(Tema.DIALOGO_FONDO, 0.5) : Tema.DIALOGO_FONDO);
                g2.fill(new RoundRectangle2D.Double(4, 4 + sube, w - 8, h - 12, 20, 20));
                g2.setColor(color);
                g2.fill(new RoundRectangle2D.Double(4, 4 + sube, w - 8, 46, 20, 20));
                g2.fill(new java.awt.geom.Rectangle2D.Double(4, 28 + sube, w - 8, 22));
            }
            g2.setFont(Tema.JUEGO_BOTON);
            g2.setColor(claro ? Tema.DIALOGO_TEXTO : Tema.JUEGO_TEXTO);
            g2.drawString("Casilla " + numero, 20, 34 + sube);
            if (datos == null) {
                vacia(g2, w, sube);
            } else {
                ocupada(g2, w, sube);
                if (claro) {
                    Iconos.dibujarTenido(g2, "basura", w - 28, 27 + sube, 22, enLaCaneca ? Tema.PELIGRO : Tema.DIALOGO_BORDE);
                } else {
                    Iconos.dibujar(g2, "basura", w - 28, 27 + sube, 22, enLaCaneca ? Tema.JUEGO_ORO : Tema.JUEGO_TEXTO);
                }
            }
            g2.dispose();
        }

        private void vacia(Graphics2D g2, int w, int sube) {
            double r = encima ? 30 : 26;
            g2.setColor(Tema.PUESTO_HECHO);
            g2.fill(new Ellipse2D.Double(w / 2.0 - r, 105 + sube - r, 2 * r, 2 * r));
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Double(w / 2.0 - 14, 102 + sube, 28, 6, 4, 4));
            g2.fill(new RoundRectangle2D.Double(w / 2.0 - 3, 91 + sube, 6, 28, 4, 4));
            g2.setFont(Tema.JUEGO_BOTON);
            g2.setColor(Tema.DIALOGO_TEXTO);
            Lapiz.centrado(g2, "Partida nueva", w / 2.0, 164 + sube);
        }

        private void ocupada(Graphics2D g2, int w, int sube) {
            g2.setFont(Tema.JUEGO_SUBTITULO.deriveFont(22f));
            g2.setColor(Tema.DIALOGO_TEXTO);
            g2.drawString(Lapiz.recortar(g2.getFontMetrics(), datos.jugador(), w - 40), 20, 82 + sube);
            // Los ciclos: un punto por cada uno
            int n = Historia.JORNADAS;
            double paso = (w - 72.0) / (n - 1);
            for (int c = 1; c <= n; c++) {
                double x = 36 + (c - 1) * paso;
                boolean hecho = datos.terminada() || c < datos.ciclo();
                boolean actual = !datos.terminada() && c == datos.ciclo();
                if (c < n) {
                    g2.setColor(hecho ? Tema.PUESTO_HECHO : Tema.PUESTO_BLOQUEADO);
                    g2.fill(new RoundRectangle2D.Double(x, 104 + sube, paso, 5, 3, 3));
                }
                double r = actual ? 13 : 10;
                g2.setColor(hecho ? Tema.PUESTO_HECHO : actual ? Tema.PUESTO_RUTAS : Tema.PUESTO_BLOQUEADO);
                g2.fill(new Ellipse2D.Double(x - r, 106.5 + sube - r, 2 * r, 2 * r));
                g2.setFont(Tema.PEQUENA_NEGRITA);
                g2.setColor(Color.WHITE);
                Lapiz.centrado(g2, String.valueOf(c), x, 106.5 + sube);
            }
            g2.setFont(Tema.NEGRITA);
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(Tema.DIALOGO_TEXTO);
            String estado = datos.terminada() ? "Final: " + datos.fin().getTitulo() : "Ciclo " + datos.ciclo() + " de " + n;
            g2.drawString(Lapiz.recortar(fm, estado, w - 40), 20, 148 + sube);
            g2.setFont(Tema.NORMAL);
            g2.setColor(datos.caja() < 0 ? Tema.PELIGRO : Tema.DIALOGO_TEXTO);
            g2.drawString("Caja: " + Dinero.corto(datos.caja()), 20, 170 + sube);
            g2.setColor(Tema.DIALOGO_BORDE);
            String aciertos = datos.decisiones() == 0 ? "Sin decisiones en migración"
                    : "Migración: " + Math.round(100f * datos.aciertos() / datos.decisiones()) + " % de aciertos";
            g2.drawString(aciertos, 20, 190 + sube);
            g2.setFont(Tema.PEQUENA);
            String fecha = datos.guardada().format(FECHA);
            g2.drawString(fecha, w - 20 - g2.getFontMetrics().stringWidth(fecha), 170 + sube);
        }
    }

    // --- El cuadro que pide el nombre o confirma el borrado ---

    /** Tapa el menú con un velo y muestra una pregunta en el centro. */
    private final class Aviso extends JComponent {

        private final JTextField nombre = new JTextField();
        private final BotonJuego si = new BotonJuego("", Tema.PUESTO_HECHO);
        private final BotonJuego no = new BotonJuego("Cancelar", Tema.PUESTO_BLOQUEADO);
        private String titulo = "";
        private String texto = "";
        private Runnable alAceptar = () -> { };

        Aviso() {
            setVisible(false);
            add(nombre);
            add(si);
            add(no);
            nombre.setFont(Tema.JUEGO_DIALOGO);
            nombre.setForeground(Tema.DIALOGO_TEXTO);
            nombre.setBackground(Color.WHITE);
            nombre.setHorizontalAlignment(JTextField.CENTER);
            nombre.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Tema.DIALOGO_BORDE, 2),
                    BorderFactory.createEmptyBorder(4, 8, 4, 8)));
            nombre.addActionListener(e -> si.doClick());
            si.addActionListener(e -> {
                Runnable accion = alAceptar;
                cerrar();
                accion.run();
            });
            no.addActionListener(e -> cerrar());
            addMouseListener(new MouseAdapter() { }); // que los clics no pasen al menú
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cerrar");
            getActionMap().put("cerrar", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (isVisible()) {
                        cerrar();
                    }
                }
            });
        }

        void pedirNombre(int casilla) {
            titulo = "Partida nueva";
            texto = "¿Cómo te llamas?";
            nombre.setVisible(true);
            nombre.setText("");
            si.setText("¡Empezar!");
            si.setColor(Tema.PUESTO_HECHO);
            alAceptar = () -> alJugar.accept(partidas.nueva(casilla, nombre.getText()));
            abrir();
            nombre.requestFocusInWindow();
        }

        void pedirBorrar(int casilla, String jugador) {
            titulo = "Borrar la casilla " + casilla;
            texto = "¿Borrar la partida de " + jugador + "? No se puede deshacer.";
            nombre.setVisible(false);
            si.setText("Borrar");
            si.setColor(Tema.PELIGRO);
            alAceptar = () -> {
                partidas.borrar(casilla);
                refrescar();
            };
            abrir();
        }

        private void abrir() {
            setVisible(true);
            revalidate();
            doLayout();
            repaint();
        }

        void cerrar() {
            setVisible(false);
        }

        private RoundRectangle2D cuadro() {
            int an = Math.min(520, getWidth() - 40);
            int al = nombre.isVisible() ? 250 : 200;
            return new RoundRectangle2D.Double((getWidth() - an) / 2.0, (getHeight() - al) / 2.0, an, al, 24, 24);
        }

        @Override
        public void doLayout() {
            RoundRectangle2D c = cuadro();
            int cx = (int) c.getCenterX();
            nombre.setBounds(cx - 150, (int) c.getY() + 106, 300, 42);
            int y = (int) c.getMaxY() - 68;
            Dimension d = si.getPreferredSize();
            si.setBounds(cx - 180, y, 170, d.height + 4);
            no.setBounds(cx + 10, y, 170, d.height + 4);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.configurar(g2);
            Lapiz.conAlfa(g2, 0.6, () -> {
                g2.setColor(Tema.JUEGO_BORDE);
                g2.fillRect(0, 0, getWidth(), getHeight());
            });
            RoundRectangle2D c = cuadro();
            if (!Sprites.marco(g2, "juego/dialogo", (int) c.getX(), (int) c.getY(), (int) c.getWidth(), (int) c.getHeight())) {
                g2.setColor(Tema.JUEGO_BORDE);
                g2.fill(new RoundRectangle2D.Double(c.getX() - 4, c.getY() - 4, c.getWidth() + 8, c.getHeight() + 8, 30, 30));
                g2.setColor(Tema.DIALOGO_FONDO);
                g2.fill(c);
            }
            g2.setFont(Tema.JUEGO_SUBTITULO);
            g2.setColor(Tema.DIALOGO_TEXTO);
            Lapiz.centrado(g2, titulo, c.getCenterX(), c.getY() + 40);
            g2.setFont(Tema.JUEGO_DIALOGO);
            Lapiz.centrado(g2, Lapiz.recortar(g2.getFontMetrics(), texto, (int) c.getWidth() - 30), c.getCenterX(), c.getY() + 84);
            g2.dispose();
        }
    }
}
