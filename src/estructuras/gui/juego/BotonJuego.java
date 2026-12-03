package estructuras.gui.juego;

import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JButton;
import javax.swing.Timer;

/**
 * Un botón del juego: grueso, con borde oscuro y una base más oscura que se
 * hunde al presionarlo. Puede latir para llamar la atención (el de seguir,
 * cuando ya se puede). Con pixel art, el de la acción principal usa el marco
 * ui/boton_historia.
 */
class BotonJuego extends JButton {

    private static final int HUNDE = 4;     // lo que sobresale la base, abajo

    private Color color;
    private boolean late;
    private String icono;                   // un ícono a la izquierda del texto (ver Iconos), o null
    private final Timer reloj = new Timer(40, e -> {
        if (isShowing() && late && isEnabled()) {
            repaint();
        }
    });

    /**
     * Crea un botón.
     *
     * @param texto el texto
     * @param color su color, de Tema
     */
    BotonJuego(String texto, Color color) {
        super(texto);
        this.color = color;
        setFont(Tema.JUEGO_BOTON);
        setForeground(Tema.JUEGO_TEXTO);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setFocusable(false); // que el espacio y las flechas no los pulsen sin querer
    }

    /** Cambia el color. */
    void setColor(Color color) {
        this.color = color;
        repaint();
    }

    /** Pone un ícono a la izquierda del texto (ver Iconos), o lo quita con null. */
    void setIcono(String icono) {
        this.icono = icono;
        repaint();
    }

    /** Hace que lata (o que deje de latir). */
    void setLate(boolean late) {
        if (this.late != late) {
            this.late = late;
            if (late) {
                reloj.start();
            } else {
                reloj.stop();
            }
            repaint();
        }
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(getText()) + 36, fm.getHeight() + 18 + HUNDE);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.configurar(g2);
        boolean activo = isEnabled();
        boolean presionado = activo && getModel().isPressed() && getModel().isArmed();
        boolean encima = activo && getModel().isRollover();
        int baja = presionado ? HUNDE : 0;
        int w = getWidth();
        int h = getHeight() - HUNDE;

        Color c = activo ? color : Tema.PUESTO_BLOQUEADO;
        String sprite = c.equals(Tema.ACENTO) ? "ui/boton_historia" : null;
        boolean conSprite = sprite != null && (Sprites.marco(g2, sprite + (presionado ? "_presionado" : encima ? "_encima" : ""),
                0, 0, w, getHeight()) || Sprites.marco(g2, sprite, 0, 0, w, getHeight()));
        if (!conSprite) {
            double pulso = late && activo ? 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 180.0) : 0;
            double arco = Math.min(h, 22);
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, getHeight(), arco, arco));
            g2.setColor(Lapiz.oscurecer(c, 0.3));
            g2.fill(new RoundRectangle2D.Double(2, 2 + baja, w - 4, getHeight() - 4 - baja, arco - 3, arco - 3));
            Color arriba = Lapiz.aclarar(c, (encima ? 0.22 : 0.08) + 0.25 * pulso);
            g2.setColor(arriba);
            g2.fill(new RoundRectangle2D.Double(2, 2 + baja, w - 4, h - 4, arco - 3, arco - 3));
            // El brillo de arriba
            Lapiz.conAlfa(g2, 0.22, () -> {
                g2.setColor(Color.WHITE);
                g2.fill(new RoundRectangle2D.Double(6, 5 + baja, w - 12, (h - 8) * 0.4, arco * 0.5, arco * 0.5));
            });
            if (pulso > 0) {
                Lapiz.conAlfa(g2, 0.35 + 0.5 * pulso, () -> {
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(2f));
                    g2.draw(new RoundRectangle2D.Double(3, 3 + baja, w - 6, h - 6, arco - 4, arco - 4));
                });
            }
        }
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        int lado = icono == null ? 0 : 18;
        String texto = Lapiz.recortar(fm, getText(), w - 12 - lado);
        int y = (h - fm.getHeight()) / 2 + fm.getAscent() + baja;
        int x = (w - fm.stringWidth(texto) + lado) / 2;
        if (icono != null) {
            Iconos.dibujar(g2, icono, x - lado / 2.0 - 2, h / 2.0 + baja, lado - 2, getForeground());
        }
        Lapiz.conAlfa(g2, activo ? 1 : 0.6, () -> {
            if (conSprite || !activo) {
                g2.setColor(getForeground());
                g2.drawString(texto, x, y);
            } else {
                Lapiz.conBorde(g2, texto, x, y, getForeground(), Lapiz.oscurecer(c, 0.55), 1.3);
            }
        });
        g2.dispose();
    }
}
