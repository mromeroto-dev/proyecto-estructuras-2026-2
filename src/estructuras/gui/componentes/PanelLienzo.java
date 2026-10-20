package estructuras.gui.componentes;

import estructuras.gui.Tema;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/**
 * Área de dibujo donde se representarán gráficamente las estructuras
 * de datos. Por ahora solo pinta una cuadrícula y un mensaje.
 */
public class PanelLienzo extends JPanel {

    private static final int TAM_CELDA = 24;

    public PanelLienzo() {
        setBackground(Tema.PANEL);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g2.setColor(Tema.CUADRICULA);
        for (int x = 0; x < getWidth(); x += TAM_CELDA) {
            g2.drawLine(x, 0, x, getHeight());
        }
        for (int y = 0; y < getHeight(); y += TAM_CELDA) {
            g2.drawLine(0, y, getWidth(), y);
        }

        String mensaje = "Aquí se dibujarán las estructuras";
        g2.setFont(Tema.NORMAL);
        g2.setColor(Tema.TEXTO_SUAVE);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(mensaje, (getWidth() - fm.stringWidth(mensaje)) / 2, getHeight() / 2);

        g2.dispose();
    }

    /**
     * Dibuja un nodo circular con su valor centrado. Pensado para
     * reutilizarse al pintar listas, árboles, grafos, etc.
     */
    protected void dibujarNodo(Graphics2D g2, int centroX, int centroY, int radio, String valor) {
        g2.setColor(Tema.PRIMARIO);
        g2.fillOval(centroX - radio, centroY - radio, radio * 2, radio * 2);
        g2.setColor(java.awt.Color.WHITE);
        g2.setFont(Tema.NEGRITA);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(valor, centroX - fm.stringWidth(valor) / 2, centroY - fm.getHeight() / 2 + fm.getAscent());
    }
}
