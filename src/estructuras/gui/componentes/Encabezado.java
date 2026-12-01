package estructuras.gui.componentes;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.AlphaComposite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Encabezado de cada pantalla: el título grande y una línea que la explica.
 * Si el fondo de la pantalla es un sprite (ui/fondo, en pixel art), detrás
 * del texto va un velo claro (ver Tema.VELO) para que se lea sobre cualquier fondo.
 */
public class Encabezado extends JPanel {

    private final JLabel etiquetaTitulo;
    private final JLabel etiquetaDescripcion;

    /**
     * Crea el encabezado.
     *
     * @param titulo      el título de la pantalla
     * @param descripcion una línea que la explica
     */
    public Encabezado(String titulo, String descripcion) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(2, 8, 6, 8)); // con aire a los lados, para el velo

        etiquetaTitulo = new JLabel(titulo);
        etiquetaTitulo.setFont(Tema.TITULO);
        etiquetaTitulo.setForeground(Tema.TEXTO);
        // Margen a la derecha: con el escalado de pantalla de Windows (125 %, 150 %) el texto
        // puede quedar un poco más ancho de lo medido y se cortaría la última letra
        etiquetaTitulo.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
        add(etiquetaTitulo);

        etiquetaDescripcion = new JLabel(descripcion);
        etiquetaDescripcion.setFont(Tema.NORMAL);
        etiquetaDescripcion.setForeground(Tema.TEXTO_SUAVE);
        etiquetaDescripcion.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        add(etiquetaDescripcion);
    }

    /** Con un fondo de sprite, un velo claro detrás del título y de la descripción (solo lo que ocupan). */
    @Override
    protected void paintComponent(Graphics g) {
        if (Tema.VELO > 0 && Tema.isPixelArt() && Sprites.real("ui/fondo") != null) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.configurar(g2);
            int ancho = Math.min(getWidth(), 24 + Math.max(etiquetaTitulo.getPreferredSize().width,
                    etiquetaDescripcion.getPreferredSize().width));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Tema.VELO / 100f));
            g2.setColor(Tema.PANEL);
            g2.fillRoundRect(0, 0, ancho, getHeight(), 10, 10);
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
