package estructuras.gui.componentes;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.text.Normalizer;
import javax.swing.JToggleButton;

/**
 * Botón del menú lateral, dibujado a mano. Queda resaltado (con una barra
 * de color a la izquierda) mientras su sección está seleccionada. Se agrupa
 * con un ButtonGroup para que solo uno esté activo.
 */
public class BotonMenu extends JToggleButton {

    private static final int RADIO = 10;
    private static final int MARGEN_TEXTO = 16;

    private static final int TAM_ICONO = 24;  // el ícono de la sección (iconos/), si existe


    /**
     * Crea un botón del menú.
     *
     * @param texto el nombre de la sección
     */
    public BotonMenu(String texto) {
        super(texto);
        setFont(Tema.NEGRITA);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
    }


    /**
     * Devuelve el sprite del ícono de la sección (iconos/ y el nombre sin
     * tildes ni espacios, por ejemplo "iconos/migracion").
     *
     * @return el nombre del sprite
     */
    public String nombreIcono() {
        String sinTildes = Normalizer.normalize(getText(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return "iconos/" + sinTildes.toLowerCase().replace(" ", "_");
    }

    /** Dónde empieza el texto: más a la derecha si la sección tiene ícono. */
    private int xTexto() {
        return Sprites.hay(nombreIcono()) ? MARGEN_TEXTO + TAM_ICONO + 8 : MARGEN_TEXTO;
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(getText()) + xTexto() + MARGEN_TEXTO, Math.max(fm.getHeight(), TAM_ICONO) + 20);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.configurar(g2);

        if (isSelected()) {
            if (!Sprites.marco(g2, "ui/menu_elegido", 0, 0, getWidth(), getHeight())) {
                g2.setColor(Tema.MENU_SELECCION);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), RADIO, RADIO);
                g2.setColor(Tema.PRIMARIO);
                g2.fillRoundRect(0, 6, 4, getHeight() - 12, 4, 4);
            }
        } else if (getModel().isRollover()) {
            if (!Sprites.marco(g2, "ui/menu_encima", 0, 0, getWidth(), getHeight())) {
                g2.setColor(Tema.MENU_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), RADIO, RADIO);
            }
        }

        Sprites.imagen(g2, nombreIcono(), MARGEN_TEXTO, (getHeight() - TAM_ICONO) / 2, TAM_ICONO, TAM_ICONO);
        FontMetrics fm = g2.getFontMetrics();
        int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g2.setColor(isSelected() ? Tema.TEXTO_SOBRE_COLOR : Tema.MENU_TEXTO);
        g2.drawString(getText(), xTexto(), y);


        g2.dispose();
    }
}
