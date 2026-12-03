package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.Simulador;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.geom.RoundRectangle2D;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * Base de los puestos del juego: el dibujo del módulo (el mismo lienzo de la
 * consola) ocupa la pantalla y, a la derecha, va el mostrador, con los pocos
 * controles que hacen falta. Lo que se dice va en la línea de mensajes de la
 * pantalla, y el botón grande de abajo es el de seguir.
 *
 * Un puesto que ya se hizo se puede volver a mirar, pero no se puede cambiar
 * (ver enCurso).
 */
abstract class Estacion extends JPanel {

    private static final int ANCHO_MOSTRADOR = 272;
    private static final int CARA = 58;

    /** La pantalla del juego donde está. */
    protected final PantallaJuego juego;
    /** La simulación de la partida. */
    protected final Simulador simulador;
    /** La historia de la partida. */
    protected final Historia historia;
    /** Qué puesto es. */
    protected final Etapa etapa;
    /** El dibujo del módulo. */
    protected final PanelLienzo lienzo;

    private final JPanel mostrador = new Columna();
    private final JScrollPane desplazamiento;
    private final Arreglo<Runnable> refrescos = new Arreglo<>();
    private final Arreglo<Component> controles = new Arreglo<>(); // los que se apagan si el puesto no está en curso

    /**
     * Arma el puesto.
     *
     * @param juego  la pantalla del juego
     * @param etapa  qué puesto es
     * @param lienzo el dibujo del módulo
     */
    protected Estacion(PantallaJuego juego, Etapa etapa, PanelLienzo lienzo) {
        super(new BorderLayout(10, 0));
        this.juego = juego;
        this.simulador = juego.getSimulador();
        this.historia = simulador.getHistoria();
        this.etapa = etapa;
        this.lienzo = lienzo;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(6, 10, 4, 10));

        desplazamiento = new JScrollPane(lienzo);
        desplazamiento.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.getViewport().setBackground(Tema.PANEL);
        desplazamiento.getVerticalScrollBar().setUnitIncrement(16);
        desplazamiento.getHorizontalScrollBar().setUnitIncrement(16);
        JPanel marco = new Marco();
        marco.add(desplazamiento, BorderLayout.CENTER);
        add(marco, BorderLayout.CENTER);
    }

    /** Pone el mostrador a la derecha (lo llama la subclase después de agregar sus controles). */
    protected void ponerMostrador() {
        JScrollPane columna = new JScrollPane(mostrador, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        columna.setBorder(BorderFactory.createEmptyBorder());
        columna.setOpaque(false);
        columna.getViewport().setOpaque(false);
        columna.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        columna.getVerticalScrollBar().setUnitIncrement(16);
        JPanel caja = new Mostrador();
        caja.add(columna, BorderLayout.CENTER);
        add(caja, BorderLayout.EAST);
    }

    // --- Lo que define cada puesto ---

    /** El texto del botón grande mientras el puesto está en curso, o null si no hay nada que confirmar todavía. */
    abstract String textoSeguir();

    /** true si ya se puede seguir (el botón late). */
    abstract boolean listo();

    /** Lo que hace el botón grande mientras el puesto está en curso. */
    abstract void seguir();

    /** Empieza el puesto en este ciclo (la primera vez que se abre); lo que dice queda en la línea de mensajes. */
    abstract void empezar();

    /** Se vuelve a mirar (o a seguir) después de haber estado en otro puesto. */
    void volver() {
    }

    /** Al empezar un ciclo, antes de abrir el puesto. */
    void reiniciar() {
    }

    /** El juego se pone en pausa o se reanuda. */
    void pausar(boolean pausa) {
    }

    /**
     * Dónde está algo que señala el tutorial, en coordenadas del puesto.
     *
     * @param nombre su nombre en tutorial.txt; cada puesto tiene los suyos
     * @return su lugar, o null si no está (el paso se muestra en el centro)
     */
    Rectangle lugar(String nombre) {
        if (nombre.equals("lienzo")) {
            return desplazamiento.getParent().getBounds();
        }
        if (nombre.equals("mostrador") && mostrador.getComponentCount() > 0) {
            Container caja = SwingUtilities.getAncestorOfClass(Mostrador.class, mostrador);
            return caja == null ? null : caja.getBounds();
        }
        if (nombre.startsWith("boton ")) {
            for (int k = 0; k < controles.longitud(); k++) {
                if (controles.obtener(k) instanceof BotonJuego b && b.getText().startsWith(nombre.substring(6))) {
                    return SwingUtilities.convertRectangle(b.getParent(), b.getBounds(), this);
                }
            }
        }
        return null;
    }

    /** true si ya se hizo lo que pide un paso del tutorial (los que empiezan con «>»). */
    boolean hecho(String nombre) {
        return !enCurso();
    }

    /** Un rectángulo del lienzo, en coordenadas del puesto (recortado a lo que se ve). */
    protected Rectangle delLienzo(Rectangle r) {
        if (r == null) {
            return null;
        }
        Rectangle visto = r.intersection(lienzo.getVisibleRect());
        return visto.isEmpty() ? null : SwingUtilities.convertRectangle(lienzo, visto, this);
    }

    // --- Actuar ---

    /** true si este es el puesto que se está haciendo. */
    protected boolean enCurso() {
        return historia.getEtapa() == etapa;
    }

    /**
     * Hace algo que cambia el puesto, si está en curso. Si el módulo lanza un
     * error, sale en la línea de mensajes.
     *
     * @param accion lo que se hace
     */
    protected void actuar(Runnable accion) {
        if (!enCurso()) {
            juego.error("Este puesto ya está hecho: por aquí solo puedes mirar.");
            return;
        }
        mirar(accion);
    }

    /** Hace algo que no cambia el puesto (moverse por el dibujo), esté en curso o no. */
    protected void mirar(Runnable accion) {
        try {
            accion.run();
        } catch (RuntimeException e) {
            juego.error(e.getMessage() != null ? e.getMessage() : e.toString());
        }
        refrescar();
        lienzo.revalidate();
        lienzo.repaint();
        juego.refrescar();
    }

    /** Vuelve a leer los valores del mostrador y apaga los controles si el puesto no está en curso. */
    void refrescar() {
        for (int k = 0; k < refrescos.longitud(); k++) {
            refrescos.obtener(k).run();
        }
        for (int k = 0; k < controles.longitud(); k++) {
            controles.obtener(k).setEnabled(enCurso() || controles.obtener(k) instanceof BotonJuego b && b.getClientProperty("mirar") != null);
        }
    }

    // --- Los controles del mostrador ---

    /** Un subtítulo, del color del puesto. */
    protected void titulo(String texto) {
        JComponent t = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(100, 26);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Tema.configurar(g2);
                g2.setFont(Tema.JUEGO_BOTON);
                Lapiz.conBorde(g2, texto, 2, 20, Lapiz.aclarar(Iconos.colorDe(etapa), 0.45), Tema.JUEGO_BORDE, 1.5);
                g2.dispose();
            }
        };
        if (mostrador.getComponentCount() > 0) {
            mostrador.add(Box.createVerticalStrut(8));
        }
        agregar(t);
    }

    /** Un botón que cambia el puesto. */
    protected BotonJuego boton(String texto, Color color, Runnable accion) {
        BotonJuego b = new BotonJuego(texto, color);
        b.setFont(Tema.NEGRITA);
        b.addActionListener(e -> actuar(accion));
        controles.agregar(b);
        agregar(b);
        return b;
    }

    /** Un botón que no cambia el puesto: sirve también cuando ya está hecho. */
    protected BotonJuego botonDeMirar(String texto, Runnable accion) {
        BotonJuego b = new BotonJuego(texto, Tema.JUEGO_BARRA);
        b.setFont(Tema.NEGRITA);
        b.putClientProperty("mirar", true);
        b.addActionListener(e -> mirar(accion));
        controles.agregar(b);
        agregar(b);
        return b;
    }

    /**
     * Una fila con un valor y los botones − y +.
     *
     * @param texto   qué es
     * @param valor   de dónde se lee
     * @param cambiar cómo se cambia
     * @param paso    cuánto suben o bajan − y +
     * @param formato cómo se escribe
     */
    protected void contador(String texto, IntSupplier valor, IntUnaryOperator cambiar, IntSupplier paso, IntFunction<String> formato) {
        BotonJuego menos = new BotonJuego("−", Tema.JUEGO_BARRA);
        BotonJuego mas = new BotonJuego("+", Tema.JUEGO_BARRA);
        menos.addActionListener(e -> actuar(() -> cambiar.applyAsInt(valor.getAsInt() - paso.getAsInt())));
        mas.addActionListener(e -> actuar(() -> cambiar.applyAsInt(valor.getAsInt() + paso.getAsInt())));
        controles.agregar(menos);
        controles.agregar(mas);
        Dato etiqueta = new Dato(() -> {
            String escrito;
            try {
                escrito = formato.apply(valor.getAsInt());
            } catch (RuntimeException e) {
                escrito = "–"; // todavía no hay de dónde leerlo
            }
            return texto + "\n*" + escrito;
        });
        refrescos.agregar(etiqueta::leer);
        JPanel botones = new JPanel(null) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(82, 40);
            }

            @Override
            public void doLayout() {
                menos.setBounds(2, 2, 38, 36);
                mas.setBounds(44, 2, 38, 36);
            }
        };
        botones.setOpaque(false);
        botones.add(menos);
        botones.add(mas);
        JPanel fila = new JPanel(new BorderLayout(6, 0)) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(100, 42);
            }
        };
        fila.setOpaque(false);
        fila.add(etiqueta, BorderLayout.CENTER);
        fila.add(botones, BorderLayout.EAST);
        agregar(fila);
    }

    /**
     * Alguien que habla desde el mostrador: su cara y, al lado, lo que dice (se
     * vuelve a leer después de cada acción, como un dato).
     */
    protected void alguien(String dibujo, Supplier<String> gesto, Supplier<String> texto) {
        Dato d = new Dato(texto);
        refrescos.agregar(d::leer);
        JComponent cara = new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(CARA + 12, CARA + 10);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Tema.configurar(g2);
                Personajes.cara(g2, dibujo, gesto.get(), CARA / 2.0 + 4, CARA / 2.0 + 4, CARA, false, 0);
                g2.dispose();
            }
        };
        refrescos.agregar(cara::repaint);
        JPanel fila = new JPanel(new BorderLayout(6, 0)) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(100, Math.max(CARA + 12, d.getPreferredSize().height + 6));
            }

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        fila.setOpaque(false);
        JPanel izquierda = new JPanel(new BorderLayout());
        izquierda.setOpaque(false);
        izquierda.add(cara, BorderLayout.NORTH);
        fila.add(izquierda, BorderLayout.WEST);
        fila.add(d, BorderLayout.CENTER);
        fila.setAlignmentX(Component.LEFT_ALIGNMENT);
        mostrador.add(fila);
        mostrador.add(Box.createVerticalStrut(6));
    }

    /** Un texto que se vuelve a leer después de cada acción (ver Dato). */
    protected void dato(Supplier<String> texto) {
        Dato d = new Dato(() -> {
            try {
                return texto.get();
            } catch (RuntimeException e) {
                return " ";
            }
        });
        refrescos.agregar(d::leer);
        agregar(d);
    }

    private void agregar(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (!(c instanceof Dato)) {
            c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        }
        mostrador.add(c);
        mostrador.add(Box.createVerticalStrut(6));
    }

    // --- Piezas ---

    /**
     * Un texto en varios renglones, sobre lo oscuro. Los párrafos van separados
     * con saltos de línea, y los que empiezan con * van resaltados.
     */
    static final class Dato extends JComponent {

        private final Supplier<String> fuente;
        private String texto = "";

        Dato(Supplier<String> fuente) {
            this.fuente = fuente;
            setFont(Tema.NORMAL);
            leer();
        }

        void leer() {
            String nuevo = fuente.get();
            if (!nuevo.equals(texto)) {
                texto = nuevo;
                revalidate();
                repaint();
            }
        }

        private int anchoTexto() {
            int w = getWidth() > 0 ? getWidth() : getParent() != null && getParent().getWidth() > 0 ? getParent().getWidth() - 24
                    : ANCHO_MOSTRADOR - 44;
            return Math.max(60, w - 4);
        }

        private int alto() {
            int alto = 2;
            for (String p : texto.split("\n")) {
                FontMetrics fm = getFontMetrics(p.startsWith("*") ? Tema.NEGRITA : Tema.NORMAL);
                alto += Lapiz.partir(fm, p.startsWith("*") ? p.substring(1) : p, anchoTexto()).longitud() * (fm.getHeight() + 1);
            }
            return alto;
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(80, alto());
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, alto());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.configurar(g2);
            int y = 1;
            for (String p : texto.split("\n")) {
                boolean resaltado = p.startsWith("*");
                g2.setFont(resaltado ? Tema.NEGRITA : Tema.NORMAL);
                g2.setColor(resaltado ? Tema.JUEGO_ORO : Tema.JUEGO_TEXTO);
                FontMetrics fm = g2.getFontMetrics();
                Arreglo<String> renglones = Lapiz.partir(fm, resaltado ? p.substring(1) : p, anchoTexto());
                for (int k = 0; k < renglones.longitud(); k++) {
                    g2.drawString(renglones.obtener(k), 2, y + fm.getAscent());
                    y += fm.getHeight() + 1;
                }
            }
            g2.dispose();
            if (getHeight() < alto()) {
                SwingUtilities.invokeLater(this::revalidate); // el ancho cambió: ahora necesita más renglones
            }
        }
    }

    /** El marco del dibujo, con el borde del color del puesto. */
    private final class Marco extends JPanel {

        Marco() {
            super(new BorderLayout());
            setOpaque(false);
        }

        @Override
        public Insets getInsets() {
            return new Insets(5, 5, 5, 5);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.configurar(g2);
            if (!Sprites.marco(g2, "juego/pantalla", 0, 0, getWidth(), getHeight())) {
                g2.setColor(Tema.JUEGO_BORDE);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 14, 14));
                g2.setColor(enCurso() ? Iconos.colorDe(etapa) : Tema.PUESTO_HECHO);
                g2.fill(new RoundRectangle2D.Double(2, 2, getWidth() - 4, getHeight() - 4, 12, 12));
            }
            g2.dispose();
        }
    }

    /** La caja del mostrador. */
    private static final class Mostrador extends JPanel {

        Mostrador() {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 6));
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(ANCHO_MOSTRADOR, 100);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.configurar(g2);
            if (!Sprites.marco(g2, "juego/mostrador", 0, 0, getWidth(), getHeight())) {
                g2.setColor(Tema.JUEGO_BORDE);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 18, 18));
                g2.setColor(Lapiz.mezclar(Tema.JUEGO_BARRA, Tema.JUEGO_FONDO, 0.35));
                g2.fill(new RoundRectangle2D.Double(3, 3, getWidth() - 6, getHeight() - 6, 15, 15));
            }
            g2.dispose();
        }
    }

    /** La columna de controles: toma el ancho de su barra de desplazamiento. */
    private static final class Columna extends JPanel implements Scrollable {

        Columna() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientacion, int direccion) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientacion, int direccion) {
            return (orientacion == SwingConstants.VERTICAL ? visible.height : visible.width) - 32;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport v && v.getHeight() >= getPreferredSize().height;
        }
    }
}
