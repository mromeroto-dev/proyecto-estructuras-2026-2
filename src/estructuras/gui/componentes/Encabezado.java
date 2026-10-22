package estructuras.gui.componentes;

import estructuras.gui.Tema;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Título y descripción corta que van arriba de cada sección.
 */
public class Encabezado extends JPanel {

    /**
     * Crea el encabezado.
     *
     * @param titulo      el título de la sección
     * @param descripcion una línea que explica la sección
     */
    public Encabezado(String titulo, String descripcion) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));

        JLabel etiquetaTitulo = new JLabel(titulo);
        etiquetaTitulo.setFont(Tema.TITULO);
        etiquetaTitulo.setForeground(Tema.TEXTO);
        // Margen a la derecha: con el escalado de pantalla de Windows (125 %, 150 %) el texto
        // puede quedar un poco más ancho de lo medido y se cortaría la última letra
        etiquetaTitulo.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
        add(etiquetaTitulo);

        JLabel etiquetaDescripcion = new JLabel(descripcion);
        etiquetaDescripcion.setFont(Tema.NORMAL);
        etiquetaDescripcion.setForeground(Tema.TEXTO_SUAVE);
        etiquetaDescripcion.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        add(etiquetaDescripcion);
    }
}
