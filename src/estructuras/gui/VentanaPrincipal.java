package estructuras.gui;

import estructuras.gui.componentes.BotonMenu;
import estructuras.gui.paneles.PanelAbordaje;
import estructuras.gui.paneles.PanelAsientos;
import estructuras.gui.paneles.PanelConfiguracion;
import estructuras.gui.paneles.PanelInicio;
import estructuras.gui.paneles.PanelMigracion;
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

/**
 * Ventana principal: menú lateral a la izquierda y, a la derecha, el panel
 * de la sección elegida. Para agregar una sección nueva basta con una
 * línea más de agregarSeccion(...).
 */
public class VentanaPrincipal extends JFrame {

    /** Muestra una sola sección a la vez, como un mazo de tarjetas. */
    private final CardLayout tarjetas = new CardLayout();
    /** Contenedor de las secciones (a la derecha). */
    private final JPanel contenido = new JPanel(tarjetas);
    /** Menú lateral (a la izquierda). */
    private final JPanel menu = new JPanel();
    /** Hace que solo un botón del menú esté seleccionado. */
    private final ButtonGroup grupoMenu = new ButtonGroup();

    /**
     * Crea la ventana con todas las secciones.
     *
     * @param simulador la simulación que comparten todas las secciones
     */
    public VentanaPrincipal(Simulador simulador) {
        super("Simulador de Aerolínea");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 680));
        // Arranca más grande si la pantalla lo permite, para que los aviones de 9 columnas
        // quepan junto a la cola de abordaje sin barra de desplazamiento horizontal
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.max(1100, Math.min(1320, pantalla.width - 40)), Math.max(680, Math.min(820, pantalla.height - 40)));
        setLocationRelativeTo(null);

        construirMenu(simulador);
        agregarSeccion("Inicio", new PanelInicio(simulador));
        agregarSeccion("Asientos", new PanelAsientos(simulador));
        agregarSeccion("Migración", new PanelMigracion(simulador));
        agregarSeccion("Abordaje", new PanelAbordaje(simulador));
        menu.add(Box.createVerticalGlue()); // Configuración queda abajo del todo
        agregarSeccion("Configuración", new PanelConfiguracion(simulador));

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(menu, BorderLayout.WEST);
        raiz.add(contenido, BorderLayout.CENTER);
        setContentPane(raiz);
    }

    private void construirMenu(Simulador simulador) {
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Tema.MENU_FONDO);
        menu.setBorder(BorderFactory.createEmptyBorder(20, 12, 20, 12));
        menu.setPreferredSize(new Dimension(220, 0));

        JLabel titulo = new JLabel("Simulador de Aerolínea");
        titulo.setFont(Tema.SUBTITULO);
        titulo.setForeground(java.awt.Color.WHITE);
        titulo.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 8)); // margen derecho: ver Encabezado
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(titulo);

        JLabel vuelo = new JLabel("<html>Vuelo " + simulador.getVuelo().getCodigo() + "<br>"
                + simulador.getVuelo().getOrigen() + " → " + simulador.getVuelo().getDestino() + "</html>");
        vuelo.setFont(Tema.PEQUENA);
        vuelo.setForeground(Tema.MENU_TEXTO_SUAVE);
        vuelo.setBorder(BorderFactory.createEmptyBorder(4, 4, 0, 0));
        vuelo.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(vuelo);
        menu.add(Box.createVerticalStrut(24));
    }

    private void agregarSeccion(String nombre, JPanel panel) {
        contenido.add(panel, nombre);

        BotonMenu boton = new BotonMenu(nombre);
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, boton.getPreferredSize().height));
        boton.addActionListener(e -> tarjetas.show(contenido, nombre));
        grupoMenu.add(boton);
        if (grupoMenu.getButtonCount() == 1) {
            boton.setSelected(true);
        }
        menu.add(boton);
        menu.add(Box.createVerticalStrut(4));
    }
}
