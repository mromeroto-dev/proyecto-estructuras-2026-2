package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.gui.Tema;
import estructuras.gui.componentes.BotonRedondeado;
import estructuras.gui.componentes.Encabezado;
import estructuras.gui.componentes.BordeSprite;
import estructuras.gui.componentes.Fondo;
import estructuras.gui.componentes.LineaMensaje;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Simulador;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

/**
 * Base común de los paneles de cada módulo, para que todos se vean igual:
 * encabezado arriba, controles a la izquierda, lienzo en el centro y una
 * línea de mensajes abajo.
 *
 * Las subclases solo agregan sus controles con agregarTitulo / agregarBoton /
 * agregarContador. Con agregarBotonHistoria van los que solo se ven en el modo
 * historia (arriba, en naranja), y dentro de soloEnModoLibre los que en la
 * historia sobran. Si los controles no caben a lo alto, su columna se puede
 * desplazar.
 */
public abstract class PanelModulo extends Fondo {

    private static final int ANCHO_COLUMNA_MINIMO = 230;
    private static final int ANCHO_COLUMNA_MAXIMO = 300;

    /** La simulación, para que la subclase llegue a su módulo. */
    protected final Simulador simulador;
    /** El área de dibujo del centro; se redibuja después de cada acción. */
    protected final PanelLienzo lienzo;
    /** Columna de controles de la izquierda. */
    private final JPanel controles = new ColumnaControles();
    /** Línea de mensajes de abajo. */
    private final JLabel mensaje = new LineaMensaje();
    /** Acciones que vuelven a leer los valores de los contadores (tras cada acción). */
    private final Arreglo<Runnable> refrescos = new Arreglo<>();
    /** Abre una sección de la ventana por su nombre (lo pone VentanaPrincipal). */
    private Consumer<String> navegador = seccion -> { };
    /** Los botones del modo historia, arriba de la columna; null si el panel no tiene. */
    private JPanel grupoHistoria;
    /** Dentro del grupo del modo historia, donde van sus botones. */
    private JPanel botonesHistoria;
    /** El "Jornada n de 3" de arriba del grupo del modo historia. */
    private JLabel tituloHistoria;
    /** Los controles que solo se ven en el modo libre (en la historia sobran). */
    private final Arreglo<Component> soloModoLibre = new Arreglo<>();

    /**
     * Arma la estructura común del panel.
     *
     * @param simulador   la simulación compartida
     * @param titulo      el título de la pantalla
     * @param descripcion una línea que explica la pantalla
     * @param lienzo      el área de dibujo del módulo
     */
    protected PanelModulo(Simulador simulador, String titulo, String descripcion, PanelLienzo lienzo) {
        super(new BorderLayout(12, 12), "ui/fondo", Tema.FONDO);
        this.simulador = simulador;
        this.lienzo = lienzo;

        setBorder(BorderFactory.createEmptyBorder(20, 20, 16, 20));

        controles.setLayout(new BoxLayout(controles, BoxLayout.Y_AXIS));
        controles.setBackground(Tema.PANEL);
        controles.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));
        JScrollPane columnaControles = new JScrollPane(controles,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(anchoColumna(), 0);
            }
        };
        columnaControles.setBorder(new BordeSprite("ui/tarjeta"));
        columnaControles.getViewport().setBackground(Tema.PANEL);
        columnaControles.getVerticalScrollBar().setUnitIncrement(16);

        // El lienzo va dentro de una barra de desplazamiento: solo aparece si el dibujo no cabe
        JScrollPane desplazamiento = new JScrollPane(lienzo);
        // Al desplazar se redibuja toda la vista (no se copia lo que ya estaba): así un fondo
        // que es una escena (ver Sprites.fondo) se queda quieto detrás del dibujo
        desplazamiento.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.getViewport().setBackground(Tema.PANEL);
        desplazamiento.getVerticalScrollBar().setUnitIncrement(16);
        desplazamiento.getHorizontalScrollBar().setUnitIncrement(16);

        JPanel contenedorLienzo = new JPanel(new BorderLayout());
        contenedorLienzo.setBorder(new BordeSprite("ui/tarjeta"));
        contenedorLienzo.add(desplazamiento, BorderLayout.CENTER);

        mensaje.setFont(Tema.NORMAL);
        mensaje.setForeground(Tema.TEXTO_SUAVE);

        add(new Encabezado(titulo, descripcion), BorderLayout.NORTH);
        add(columnaControles, BorderLayout.WEST);
        add(contenedorLienzo, BorderLayout.CENTER);
        add(mensaje, BorderLayout.SOUTH);

        simulador.getHistoria().alCambiar(() -> {
            refrescarHistoria();
            refrescarValores();
        });
        // Otros paneles también cambian los módulos (la historia, por ejemplo): al volver aquí se releen los valores
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refrescarValores();
            }
        });
    }

    /**
     * Agrega un subtítulo a la columna de controles.
     *
     * @param texto el subtítulo
     */
    protected void agregarTitulo(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(Tema.NEGRITA);
        etiqueta.setForeground(Tema.TEXTO);
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (controles.getComponentCount() > 0) {
            controles.add(Box.createVerticalStrut(12));
        }
        controles.add(etiqueta);
        controles.add(Box.createVerticalStrut(8));
    }

    /**
     * Agrega un botón que ejecuta la acción y luego redibuja el lienzo. Si la
     * acción lanza un error, se muestra abajo en rojo en vez de romper la aplicación.
     *
     * @param texto  el texto del botón
     * @param accion lo que hace el botón
     */
    protected void agregarBoton(String texto, Runnable accion) {
        BotonRedondeado boton = new BotonRedondeado(texto);
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, boton.getPreferredSize().height));
        boton.addActionListener(e -> ejecutar(accion));
        controles.add(boton);
        controles.add(Box.createVerticalStrut(8));
    }

    /**
     * Agrega una fila "texto: valor" con dos botones, − y +, para ajustar un
     * número. cambiar recibe el valor que se quiere y devuelve el que quedó (el
     * módulo lo puede limitar); el valor se vuelve a leer después de cada acción
     * del panel, porque otros botones también lo pueden cambiar.
     *
     * @param texto   lo que se ajusta, por ejemplo "Lujo"
     * @param valor   de dónde se lee el valor actual
     * @param cambiar cómo se cambia (si el módulo lanza un error, se muestra abajo)
     */
    protected void agregarContador(String texto, IntSupplier valor, IntUnaryOperator cambiar) {
        agregarContador(texto, valor, cambiar, () -> 1, null);
    }

    /**
     * Como el otro agregarContador, pero con un paso distinto de 1 y con el
     * valor escrito a su manera (por ejemplo en pesos). En ese caso el valor
     * va en una segunda línea, debajo del texto, para que quepa.
     *
     * @param texto   lo que se ajusta, por ejemplo "Económica"
     * @param valor   de dónde se lee el valor actual
     * @param cambiar cómo se cambia (si el módulo lanza un error, se muestra abajo)
     * @param paso    cuánto suben o bajan − y + (se lee cada vez, porque puede cambiar)
     * @param formato cómo se escribe el valor, o null para escribirlo como número después de "texto: "
     */
    protected void agregarContador(String texto, IntSupplier valor, IntUnaryOperator cambiar, IntSupplier paso,
            IntFunction<String> formato) {
        JLabel etiqueta = new JLabel();
        etiqueta.setFont(Tema.NORMAL);
        etiqueta.setForeground(Tema.TEXTO);
        Runnable refrescar = () -> {
            String escrito;
            try {
                escrito = formato == null ? String.valueOf(valor.getAsInt()) : formato.apply(valor.getAsInt());
            } catch (RuntimeException e) {
                escrito = "-"; // todavía no hay de dónde leerlo
            }
            etiqueta.setText(formato == null ? texto + ": " + escrito : "<html>" + texto + "<br><b>" + escrito + "</b></html>");
        };
        refrescar.run();
        refrescos.agregar(refrescar);

        BotonRedondeado menos = botonPequeno("−");
        BotonRedondeado mas = botonPequeno("+");
        menos.addActionListener(e -> ejecutar(() -> cambiar.applyAsInt(valor.getAsInt() - paso.getAsInt())));
        mas.addActionListener(e -> ejecutar(() -> cambiar.applyAsInt(valor.getAsInt() + paso.getAsInt())));
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        botones.setOpaque(false);
        botones.add(menos);
        botones.add(mas);

        JPanel fila = new JPanel(new BorderLayout(8, 0));
        fila.setOpaque(false);
        fila.setAlignmentX(Component.LEFT_ALIGNMENT);
        fila.add(etiqueta, BorderLayout.CENTER);
        fila.add(botones, BorderLayout.EAST);
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, fila.getPreferredSize().height));
        controles.add(fila);
        controles.add(Box.createVerticalStrut(8));
    }

    /**
     * Agrega a la columna una línea de texto que se vuelve a escribir después
     * de cada acción, como los contadores: sirve para un dato que cambia (un
     * total) o para una aclaración fija. Acepta HTML sencillo, por ejemplo
     * {@code "<html>Total: <b>27 filas</b></html>"}.
     *
     * @param texto de dónde sale el texto (si lanza un error, la línea queda en blanco)
     */
    protected void agregarDato(Supplier<String> texto) {
        JLabel etiqueta = new JLabel();
        etiqueta.setFont(Tema.NORMAL);
        etiqueta.setForeground(Tema.TEXTO_SUAVE);
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        Runnable refrescar = () -> {
            try {
                etiqueta.setText(texto.get());
            } catch (RuntimeException e) {
                etiqueta.setText(" "); // todavía no hay de dónde leerlo
            }
        };
        refrescar.run();
        refrescos.agregar(refrescar);
        controles.add(etiqueta);
        controles.add(Box.createVerticalStrut(8));
    }

    /**
     * Agrega un botón al grupo del modo historia, que va arriba de todo en la
     * columna y solo se ve mientras se juega la historia. Sirve para pasar a
     * la siguiente etapa sin ir al menú.
     *
     * @param texto  el texto del botón
     * @param accion lo que hace el botón (si lanza un error, se muestra abajo)
     */
    protected void agregarBotonHistoria(String texto, Runnable accion) {
        if (grupoHistoria == null) {
            crearGrupoHistoria();
        }
        BotonRedondeado boton = new BotonRedondeado(texto, true);
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, boton.getPreferredSize().height));
        boton.addActionListener(e -> ejecutar(accion));
        if (botonesHistoria.getComponentCount() > 0) {
            botonesHistoria.add(Box.createVerticalStrut(8));
        }
        botonesHistoria.add(boton);
    }

    /** El grupo del modo historia: "Jornada n de 3" (en naranja) y sus botones, con espacio abajo. */
    private void crearGrupoHistoria() {
        tituloHistoria = new JLabel();
        tituloHistoria.setFont(Tema.NEGRITA);
        tituloHistoria.setForeground(Tema.ACENTO);
        tituloHistoria.setAlignmentX(Component.LEFT_ALIGNMENT);

        botonesHistoria = new JPanel();
        botonesHistoria.setLayout(new BoxLayout(botonesHistoria, BoxLayout.Y_AXIS));
        botonesHistoria.setOpaque(false);
        botonesHistoria.setAlignmentX(Component.LEFT_ALIGNMENT);

        grupoHistoria = new JPanel() {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); // que no se estire a lo alto
            }
        };
        grupoHistoria.setLayout(new BoxLayout(grupoHistoria, BoxLayout.Y_AXIS));
        grupoHistoria.setOpaque(false);
        grupoHistoria.setAlignmentX(Component.LEFT_ALIGNMENT);
        grupoHistoria.add(tituloHistoria);
        grupoHistoria.add(Box.createVerticalStrut(8));
        grupoHistoria.add(botonesHistoria);
        grupoHistoria.add(Box.createVerticalStrut(20));
        controles.add(grupoHistoria, 0);
        refrescarHistoria();
    }

    /**
     * Marca como "solo del modo libre" los controles que agrega {@code agregar}
     * (títulos, botones o contadores): mientras se juega la historia se
     * esconden, porque ahí sobran.
     *
     * @param agregar las llamadas a agregarTitulo, agregarBoton... de esos controles
     */
    protected void soloEnModoLibre(Runnable agregar) {
        int desde = controles.getComponentCount();
        agregar.run();
        for (int i = desde; i < controles.getComponentCount(); i++) {
            soloModoLibre.agregar(controles.getComponent(i));
        }
        refrescarHistoria();
    }

    /** Muestra el grupo del modo historia solo mientras se juega, y los controles del modo libre solo fuera de él. */
    private void refrescarHistoria() {
        Historia historia = simulador.getHistoria();
        boolean activa = historia.isActiva();
        if (grupoHistoria != null) {
            grupoHistoria.setVisible(activa);
            tituloHistoria.setText("Jornada " + historia.getNumero() + " de " + Historia.JORNADAS);
        }
        for (int i = 0; i < soloModoLibre.longitud(); i++) {
            soloModoLibre.obtener(i).setVisible(!activa);
        }
    }

    /**
     * Le dice al panel cómo abrir otras secciones de la ventana. Lo llama VentanaPrincipal.
     *
     * @param navegador abre una sección por su nombre, por ejemplo "Migración"
     */
    public void setNavegador(Consumer<String> navegador) {
        this.navegador = navegador;
    }

    /**
     * Abre otra sección de la ventana, como si se hubiera pulsado su botón del menú.
     *
     * @param seccion el nombre de la sección, por ejemplo "Abordaje"
     */
    protected void irA(String seccion) {
        navegador.accept(seccion);
    }

    /** Botón angosto, del alto de los demás (para − y +). */
    private static BotonRedondeado botonPequeno(String texto) {
        return new BotonRedondeado(texto) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(34, super.getPreferredSize().height);
            }
        };
    }

    /**
     * Muestra un mensaje normal en la línea de abajo.
     *
     * @param texto el mensaje, en gris
     */
    protected void mostrarMensaje(String texto) {
        mensaje.setForeground(Tema.TEXTO_SUAVE);
        mensaje.setText(texto);
    }

    /**
     * Muestra un aviso de error en la línea de abajo.
     *
     * @param texto el mensaje, en rojo
     */
    protected void mostrarError(String texto) {
        mensaje.setForeground(Tema.PELIGRO);
        mensaje.setText(texto);
    }

    /**
     * Ejecuta una acción de la GUI. Si el módulo lanza un error (cola vacía,
     * asiento ocupado, método aún sin implementar...) se muestra abajo en
     * vez de romper la aplicación. Después se redibuja el lienzo. Los botones
     * ya lo usan; sirve también para otras acciones, como un clic en el lienzo.
     *
     * @param accion lo que se hace
     */
    protected void ejecutar(Runnable accion) {
        try {
            accion.run();
        } catch (UnsupportedOperationException e) {
            mostrarError("Pendiente de implementar: " + e.getMessage());
        } catch (RuntimeException e) {
            mostrarError(e.getMessage() != null ? e.getMessage() : e.toString());
        }
        refrescarValores();
        lienzo.revalidate(); // por si el dibujo cambió de tamaño (por ejemplo, más filas)
        lienzo.repaint();
    }

    /**
     * Ancho de la columna de controles: el mínimo en la ventana más pequeña,
     * y crece con la ventana hasta el máximo (para que los textos respiren
     * sin quitarle demasiado al lienzo).
     */
    private int anchoColumna() {
        int crece = (getWidth() - 950) / 5;
        return Math.max(ANCHO_COLUMNA_MINIMO, Math.min(ANCHO_COLUMNA_MAXIMO, ANCHO_COLUMNA_MINIMO + crece));
    }

    /** Vuelve a leer el valor de los contadores y los datos de la columna. */
    private void refrescarValores() {
        for (int i = 0; i < refrescos.longitud(); i++) {
            refrescos.obtener(i).run();
        }
    }

    /** La columna de controles: toma el ancho de su barra de desplazamiento, y el alto si le alcanza. */
    private static class ColumnaControles extends JPanel implements Scrollable {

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
