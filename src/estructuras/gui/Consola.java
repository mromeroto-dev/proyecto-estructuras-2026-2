package estructuras.gui;

import estructuras.datos.Arreglo;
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
import estructuras.gui.paneles.PanelPista;
import estructuras.gui.paneles.PanelRutas;
import estructuras.gui.paneles.PanelVuelo;
import estructuras.modelo.Ruta;
import estructuras.simulacion.Progreso;
import estructuras.simulacion.Simulador;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * La vista de consola: cada módulo por su cuenta, con todos sus controles, y
 * la configuración. A la izquierda, el menú con las secciones y, abajo, el
 * botón para volver al menú del juego; a la derecha, la sección elegida. Para
 * agregar una sección nueva basta con una línea más de agregarSeccion(...).
 */
public class Consola extends JPanel {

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
    /** Qué hacer al abrir una sección (recibe su nombre). */
    private Consumer<String> alAbrir = nombre -> { };

    /**
     * Crea la consola con todas las secciones.
     *
     * @param simulador la simulación que comparten todas las secciones (las partidas del juego tienen la suya)
     * @param progreso  los finales y los logros que se llevan en el juego
     * @param alSalir   qué hacer al pulsar «Menú del juego»
     */
    public Consola(Simulador simulador, Progreso progreso, Runnable alSalir) {
        super(new BorderLayout());
        construirMenu(simulador);
        agregarSeccion("Inicio", new PanelInicio());
        agregarSeccion("Índice", new PanelIndice(simulador));
        agregarSeccion("Destinos", new PanelDestinos(simulador));
        agregarSeccion("Rutas", new PanelRutas(simulador));
        agregarSeccion("Pista", new PanelPista(simulador));
        agregarSeccion("Asientos", new PanelAsientos(simulador));
        agregarSeccion("Migración", new PanelMigracion(simulador));
        agregarSeccion("Abordaje", new PanelAbordaje(simulador));
        agregarSeccion("Vuelo", new PanelVuelo(simulador));
        agregarSeccion("Historia", new PanelHistoria(simulador, progreso));
        menu.add(Box.createVerticalGlue()); // Configuración y la salida quedan abajo del todo
        agregarSeccion("Configuración", new PanelConfiguracion(simulador));

        BotonMenu salir = new BotonMenu("Menú del juego");
        salir.setToolTipText("Dejar la consola y volver al menú inicial");
        salir.setAlignmentX(Component.LEFT_ALIGNMENT);
        salir.setMaximumSize(new Dimension(Integer.MAX_VALUE, salir.getPreferredSize().height));
        salir.addActionListener(e -> {
            salir.setSelected(false); // no es una sección: no queda marcado
            alSalir.run();
        });
        menu.add(salir);

        add(menu, BorderLayout.WEST);
        add(contenido, BorderLayout.CENTER);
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
                abrir(nombre);
            }
        }
    }

    /**
     * Pone qué hacer cada vez que se abre una sección.
     *
     * @param accion recibe el nombre de la sección
     */
    public void alAbrir(Consumer<String> accion) {
        alAbrir = accion;
    }

    private void abrir(String nombre) {
        tarjetas.show(contenido, nombre);
        alAbrir.accept(nombre);
    }

    private void construirMenu(Simulador simulador) {
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Tema.MENU_FONDO);
        menu.setBorder(BorderFactory.createEmptyBorder(20, 12, 16, 12));
        menu.setPreferredSize(new Dimension(220, 0));

        JLabel titulo = new JLabel(Simulador.AEROLINEA);
        titulo.setFont(Tema.SUBTITULO);
        titulo.setForeground(Tema.TEXTO_SOBRE_COLOR);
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
        menu.add(Box.createVerticalStrut(20));
    }

    private void agregarSeccion(String nombre, JPanel panel) {
        contenido.add(panel, nombre);
        BotonMenu boton = new BotonMenu(nombre);
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, boton.getPreferredSize().height));
        boton.addActionListener(e -> abrir(nombre));
        grupoMenu.add(boton);
        if (grupoMenu.getButtonCount() == 1) {
            boton.setSelected(true);
        }
        botones.agregar(boton);
        menu.add(boton);
        menu.add(Box.createVerticalStrut(4));
    }
}
