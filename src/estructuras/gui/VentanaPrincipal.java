package estructuras.gui;

import estructuras.gui.componentes.BotonRedondeado;
import estructuras.gui.componentes.PanelLienzo;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

/**
 * Ventana principal: encabezado arriba, panel de controles a la izquierda,
 * lienzo de dibujo en el centro y barra de estado abajo.
 */
public class VentanaPrincipal extends JFrame {

    private final JTextField campoValor = new JTextField();
    private final JLabel barraEstado = new JLabel("Listo");
    private final PanelLienzo lienzo = new PanelLienzo();

    public VentanaPrincipal() {
        super("Proyecto Estructuras de Datos 2026-2");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);

        JPanel raiz = new JPanel(new BorderLayout(12, 12));
        raiz.setBackground(Tema.FONDO);
        raiz.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        raiz.add(crearEncabezado(), BorderLayout.NORTH);
        raiz.add(crearPanelControles(), BorderLayout.WEST);
        raiz.add(envolverConBorde(lienzo), BorderLayout.CENTER);
        raiz.add(crearBarraEstado(), BorderLayout.SOUTH);
        setContentPane(raiz);
    }

    private JLabel crearEncabezado() {
        JLabel titulo = new JLabel("Estructuras de Datos");
        titulo.setFont(Tema.TITULO);
        titulo.setForeground(Tema.TEXTO);
        return titulo;
    }

    private JPanel crearPanelControles() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Tema.PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Tema.BORDE),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));
        panel.setPreferredSize(new Dimension(200, 0));

        JLabel etiqueta = new JLabel("Valor");
        etiqueta.setFont(Tema.NEGRITA);
        etiqueta.setForeground(Tema.TEXTO);
        etiqueta.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(etiqueta);
        panel.add(Box.createVerticalStrut(6));

        campoValor.setFont(Tema.NORMAL);
        campoValor.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        campoValor.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(campoValor);
        panel.add(Box.createVerticalStrut(16));

        panel.add(crearBotonAccion("Insertar"));
        panel.add(Box.createVerticalStrut(8));
        panel.add(crearBotonAccion("Eliminar"));
        panel.add(Box.createVerticalStrut(8));
        panel.add(crearBotonAccion("Buscar"));

        return panel;
    }

    // Por ahora las acciones solo informan en la barra de estado;
    // aquí se conectarán con las estructuras de estructuras.datos
    private JButton crearBotonAccion(String accion) {
        BotonRedondeado boton = new BotonRedondeado(accion);
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, boton.getPreferredSize().height));
        boton.addActionListener(e -> {
            String valor = campoValor.getText().trim();
            if (valor.isEmpty()) {
                barraEstado.setText("Escribe un valor primero");
            } else {
                barraEstado.setText(accion + " \"" + valor + "\": pendiente de implementar");
            }
        });
        return boton;
    }

    private JLabel crearBarraEstado() {
        barraEstado.setFont(Tema.NORMAL);
        barraEstado.setForeground(Tema.TEXTO_SUAVE);
        return barraEstado;
    }

    private JPanel envolverConBorde(Component componente) {
        JPanel contenedor = new JPanel(new BorderLayout());
        contenedor.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        contenedor.add(componente, BorderLayout.CENTER);
        return contenedor;
    }
}
