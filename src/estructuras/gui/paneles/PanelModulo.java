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

/**
 * Base común de los paneles de cada módulo, para que todos se vean igual:
 * encabezado arriba, controles a la izquierda, lienzo en el centro y una
 * línea de mensajes abajo.
 *
 * Las subclases solo agregan sus controles con agregarTitulo / agregarBoton.
 */
public abstract class PanelModulo extends JPanel {

    protected final Simulador simulador;
    protected final PanelLienzo lienzo;
    private final JPanel controles = new JPanel();
    private final JLabel mensaje = new JLabel(" ");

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

        JPanel contenedorLienzo = new JPanel(new BorderLayout());
        contenedorLienzo.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        contenedorLienzo.add(lienzo, BorderLayout.CENTER);

        mensaje.setFont(Tema.NORMAL);
        mensaje.setForeground(Tema.TEXTO_SUAVE);

        add(new Encabezado(titulo, descripcion), BorderLayout.NORTH);
        add(controles, BorderLayout.WEST);
        add(contenedorLienzo, BorderLayout.CENTER);
        add(mensaje, BorderLayout.SOUTH);
    }

    /** Agrega un subtítulo a la columna de controles. */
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

    /** Agrega un botón que ejecuta la acción y luego redibuja el lienzo. */
    protected void agregarBoton(String texto, Runnable accion) {
        BotonRedondeado boton = new BotonRedondeado(texto);
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, boton.getPreferredSize().height));
        boton.addActionListener(e -> ejecutar(accion));
        controles.add(boton);
        controles.add(Box.createVerticalStrut(8));
    }

    protected void mostrarMensaje(String texto) {
        mensaje.setForeground(Tema.TEXTO_SUAVE);
        mensaje.setText(texto);
    }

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
        lienzo.repaint();
    }
}
