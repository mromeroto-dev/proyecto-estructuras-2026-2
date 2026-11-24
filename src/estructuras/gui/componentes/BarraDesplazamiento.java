package estructuras.gui.componentes;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * Las barras de desplazamiento de toda la aplicación, dibujadas a mano y sin
 * flechas: el riel es el sprite ui/barra y lo que se arrastra, ui/barra_perilla
 * (ver Sprites); si no existen, un riel del color del fondo y una perilla
 * redondeada gris. VentanaPrincipal la registra para todas (UIManager).
 */
public class BarraDesplazamiento extends BasicScrollBarUI {

    /** Crea la apariencia de una barra (Swing la crea con createUI). */
    public BarraDesplazamiento() {
        super();
    }

    /**
     * Crea la apariencia de una barra (así la pide Swing al registrarla en UIManager).
     *
     * @param c la barra
     * @return su apariencia
     */
    public static ComponentUI createUI(JComponent c) {
        return new BarraDesplazamiento();
    }

    @Override
    protected JButton createDecreaseButton(int orientacion) {
        return sinBoton();
    }

    @Override
    protected JButton createIncreaseButton(int orientacion) {
        return sinBoton();
    }

    /** Un botón de tamaño cero: las barras no llevan flechas. */
    private static JButton sinBoton() {
        JButton boton = new JButton();
        Dimension cero = new Dimension(0, 0);
        boton.setPreferredSize(cero);
        boton.setMinimumSize(cero);
        boton.setMaximumSize(cero);
        return boton;
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.configurar(g2);
        if (!Sprites.marco(g2, "ui/barra", r.x, r.y, r.width, r.height)) {
            g2.setColor(Tema.FONDO);
            g2.fillRect(r.x, r.y, r.width, r.height);
        }
        g2.dispose();
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
        if (r.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.configurar(g2);
        if (!Sprites.marco(g2, "ui/barra_perilla", r.x + 2, r.y + 2, r.width - 4, r.height - 4)) {
            g2.setColor(isDragging || isThumbRollover() ? Tema.TEXTO_SUAVE : Tema.BORDE);
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
        }
        g2.dispose();
    }

    @Override
    protected Dimension getMinimumThumbSize() {
        return new Dimension(12, 24);
    }
}
