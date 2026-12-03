package estructuras.gui;

import estructuras.datos.Arreglo;
import estructuras.gui.componentes.BarraDesplazamiento;
import estructuras.gui.componentes.BotonMenu;
import estructuras.gui.componentes.Fondo;
import estructuras.gui.paneles.PanelAbordaje;
import estructuras.gui.paneles.PanelAsientos;
import estructuras.gui.paneles.PanelConfiguracion;
import estructuras.gui.paneles.PanelDestinos;
import estructuras.gui.paneles.PanelHistoria;
import estructuras.gui.paneles.PanelIndice;
import estructuras.gui.paneles.PanelInicio;
import estructuras.gui.paneles.PanelMigracion;
import estructuras.gui.paneles.PanelModulo;
import estructuras.gui.paneles.PanelPista;
import estructuras.gui.paneles.PanelRutas;
import estructuras.gui.paneles.PanelVuelo;
import estructuras.modelo.Ruta;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Simulador;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;

/**
 * Ventana principal: menú lateral a la izquierda y, a la derecha, el panel
 * de la sección elegida. Para agregar una sección nueva basta con una
 * línea más de agregarSeccion(...).
 *
 * En el modo historia, el menú marca con un punto la sección donde sigue la jornada.
 */
public class VentanaPrincipal extends JFrame {

    /** Muestra una sola sección a la vez, como un mazo de tarjetas. */
    private final CardLayout tarjetas = new CardLayout();
    /** Contenedor de las secciones (a la derecha). */
    private final JPanel contenido = new JPanel(tarjetas);
    /** Menú lateral (a la izquierda). */
    private final JPanel menu = new Fondo(null, "ui/fondo_menu", Tema.MENU_FONDO);
    /** Hace que solo un botón del menú esté seleccionado. */
    private final ButtonGroup grupoMenu = new ButtonGroup();
    /** Los botones del menú, en orden (su texto es el nombre de la sección). */
    private final Arreglo<BotonMenu> botones = new Arreglo<>();

    /**
     * Crea la ventana con todas las secciones.
     *
     * @param simulador la simulación que comparten todas las secciones
     */
    public VentanaPrincipal(Simulador simulador) {
        super(Simulador.AEROLINEA + " · Simulador de aerolínea");
        estiloDeSwing();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 680));
        // Arranca más grande si la pantalla lo permite, para que los aviones de 9 columnas
        // quepan junto a la cola de abordaje sin barra de desplazamiento horizontal
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.max(1100, Math.min(1320, pantalla.width - 40)), Math.max(680, Math.min(820, pantalla.height - 40)));
        setLocationRelativeTo(null);

        construirMenu(simulador);
        agregarSeccion("Inicio", new PanelInicio(simulador));
        agregarSeccion("Historia", new PanelHistoria(simulador));
        agregarSeccion("Índice", new PanelIndice(simulador));
        agregarSeccion("Destinos", new PanelDestinos(simulador));
        agregarSeccion("Rutas", new PanelRutas(simulador));
        agregarSeccion("Pista", new PanelPista(simulador));
        agregarSeccion("Asientos", new PanelAsientos(simulador));
        agregarSeccion("Migración", new PanelMigracion(simulador));
        agregarSeccion("Abordaje", new PanelAbordaje(simulador));
        agregarSeccion("Vuelo", new PanelVuelo(simulador));
        menu.add(Box.createVerticalGlue()); // Configuración queda abajo del todo
        agregarSeccion("Configuración", new PanelConfiguracion(simulador));

        Historia historia = simulador.getHistoria();
        historia.alCambiar(() -> marcarPasoActual(historia));

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(menu, BorderLayout.WEST);
        raiz.add(contenido, BorderLayout.CENTER);
        setContentPane(raiz);
    }

    /**
     * Abre una sección, como si se hubiera pulsado su botón del menú.
     *
     * @param nombre el nombre de la sección, por ejemplo "Migración"
     */
    public void mostrarSeccion(String nombre) {
        for (int i = 0; i < botones.longitud(); i++) {
            if (botones.obtener(i).getText().equals(nombre)) {
                botones.obtener(i).setSelected(true);
                tarjetas.show(contenido, nombre);
            }
        }
    }

    /** Pone el punto de aviso en la sección donde sigue la jornada (y en ninguna si no hay historia). */
    private void marcarPasoActual(Historia historia) {
        String seccion = historia.isActiva() ? PanelHistoria.seccionDe(historia.getEtapa()) : null;
        for (int i = 0; i < botones.longitud(); i++) {
            botones.obtener(i).setAviso(botones.obtener(i).getText().equals(seccion));
        }
    }

    /**
     * Lo que Swing dibuja por su cuenta también sigue a Tema: las barras de
     * desplazamiento (BarraDesplazamiento, con sus sprites), los mensajes que
     * aparecen al pasar el mouse y las ventanas de aviso. Se llama antes de
     * crear las pantallas, porque solo afecta a lo que se cree después.
     */
    private static void estiloDeSwing() {
        UIManager.put("ScrollBarUI", BarraDesplazamiento.class.getName());
        UIManager.put("ToolTip.background", Tema.PANEL);
        UIManager.put("ToolTip.foreground", Tema.TEXTO);
        UIManager.put("ToolTip.font", Tema.PEQUENA);
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Tema.BORDE),
                BorderFactory.createEmptyBorder(3, 6, 3, 6)));
        UIManager.put("OptionPane.messageFont", Tema.NORMAL);
        UIManager.put("OptionPane.buttonFont", Tema.NEGRITA);
    }

    private void construirMenu(Simulador simulador) {
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Tema.MENU_FONDO);
        menu.setBorder(BorderFactory.createEmptyBorder(20, 12, 20, 12));
        menu.setPreferredSize(new Dimension(220, 0));

        JLabel titulo = new JLabel(Simulador.AEROLINEA);
        titulo.setFont(Tema.SUBTITULO);
        titulo.setForeground(java.awt.Color.WHITE);
        titulo.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 8)); // margen derecho: ver Encabezado
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(titulo);

        JLabel vuelo = new JLabel();
        vuelo.setFont(Tema.PEQUENA);
        vuelo.setForeground(Tema.MENU_TEXTO_SUAVE);
        vuelo.setBorder(BorderFactory.createEmptyBorder(4, 4, 0, 0));
        vuelo.setAlignmentX(Component.LEFT_ALIGNMENT);
        // La ruta cambia cuando se elige otro destino o se cierra una ruta (con escalas, van los códigos)
        Runnable escribirRuta = () -> {
            Ruta r = simulador.getRutas().getRuta();
            vuelo.setText("<html>Vuelo " + simulador.getVuelo().getCodigo() + "<br>" + (r == null || r.esDirecta()
                    ? simulador.getVuelo().getOrigen() + " → " + simulador.getVuelo().getDestino() : r.codigos()) + "</html>");
        };
        escribirRuta.run();
        simulador.getDestinos().alCambiar(escribirRuta);
        simulador.getRutas().alCambiar(escribirRuta);
        menu.add(vuelo);
        menu.add(Box.createVerticalStrut(24));
    }

    private void agregarSeccion(String nombre, JPanel panel) {
        contenido.add(panel, nombre);
        if (panel instanceof PanelModulo modulo) {
            modulo.setNavegador(this::mostrarSeccion); // para los botones que llevan a otra sección
        }

        BotonMenu boton = new BotonMenu(nombre);
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, boton.getPreferredSize().height));
        boton.addActionListener(e -> tarjetas.show(contenido, nombre));
        grupoMenu.add(boton);
        if (grupoMenu.getButtonCount() == 1) {
            boton.setSelected(true);
        }
        botones.agregar(boton);
        menu.add(boton);
        menu.add(Box.createVerticalStrut(4));
    }
}
