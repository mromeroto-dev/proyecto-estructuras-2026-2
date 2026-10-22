package estructuras.gui.paneles;

import estructuras.gui.Tema;
import estructuras.gui.componentes.BotonRedondeado;
import estructuras.gui.componentes.Encabezado;
import estructuras.gui.componentes.PanelLienzo;
import estructuras.simulacion.Simulador;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * Base común de los paneles de cada módulo, para que todos se vean igual:
 * encabezado arriba, controles a la izquierda, lienzo en el centro y una
 * línea de mensajes abajo.
 *
 * Las subclases solo agregan sus controles con agregarTitulo / agregarBoton.
 */
public abstract class PanelModulo extends JPanel {

    /** La simulación, para que la subclase llegue a su módulo. */
    protected final Simulador simulador;
    /** El área de dibujo del centro; se redibuja después de cada acción. */
    protected final PanelLienzo lienzo;
    /** Columna de controles de la izquierda. */
    private final JPanel controles = new JPanel();
    /** Línea de mensajes de abajo. */
    private final JLabel mensaje = new JLabel(" ");

    /**
     * Arma la estructura común del panel.
     *
     * @param simulador   la simulación compartida
     * @param titulo      el título de la pantalla
     * @param descripcion una línea que explica la pantalla
     * @param lienzo      el área de dibujo del módulo
     */
    protected PanelModulo(Simulador simulador, String titulo, String descripcion, PanelLienzo lienzo) {
        this.simulador = simulador;
        this.lienzo = lienzo;

        setLayout(new BorderLayout(12, 12));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 16, 20));

        controles.setLayout(new BoxLayout(controles, BoxLayout.Y_AXIS));
        controles.setBackground(Tema.PANEL);
        controles.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Tema.BORDE),
                BorderFactory.createEmptyBorder(12, 16, 16, 16)));
        controles.setPreferredSize(new Dimension(230, 0));

        // El lienzo va dentro de una barra de desplazamiento: solo aparece si el dibujo no cabe
        JScrollPane desplazamiento = new JScrollPane(lienzo);
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.getViewport().setBackground(Tema.PANEL);
        desplazamiento.getVerticalScrollBar().setUnitIncrement(16);
        desplazamiento.getHorizontalScrollBar().setUnitIncrement(16);

        JPanel contenedorLienzo = new JPanel(new BorderLayout());
        contenedorLienzo.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        contenedorLienzo.add(desplazamiento, BorderLayout.CENTER);

        mensaje.setFont(Tema.NORMAL);
        mensaje.setForeground(Tema.TEXTO_SUAVE);

        add(new Encabezado(titulo, descripcion), BorderLayout.NORTH);
        add(controles, BorderLayout.WEST);
        add(contenedorLienzo, BorderLayout.CENTER);
        add(mensaje, BorderLayout.SOUTH);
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
     * vez de romper la aplicación.
     */
    private void ejecutar(Runnable accion) {
        try {
            accion.run();
        } catch (UnsupportedOperationException e) {
            mostrarError("Pendiente de implementar: " + e.getMessage());
        } catch (RuntimeException e) {
            mostrarError(e.getMessage() != null ? e.getMessage() : e.toString());
        }
        lienzo.revalidate(); // por si el dibujo cambió de tamaño (por ejemplo, más filas)
        lienzo.repaint();
    }
}
